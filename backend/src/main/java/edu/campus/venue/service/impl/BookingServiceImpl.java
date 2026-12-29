package edu.campus.venue.service.impl;

import java.util.*;
import edu.campus.venue.entity.Reservation;
import java.time.*;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.*;
import edu.campus.venue.service.*;
import edu.campus.venue.mapper.BookingMapper;

@Service
public class BookingServiceImpl implements BookingService {
    private final BookingMapper mapper;
    private final PermissionService permissions;

    private final PurposeReviewService reviews;
    private final TransactionTemplate transactions;

    public BookingServiceImpl(BookingMapper mapper, PermissionService permissions,
                              PurposeReviewService reviews, TransactionTemplate transactions) {
        this.reviews = reviews;
        this.transactions = transactions;
        this.mapper = mapper;
        this.permissions = permissions;
    }

    private BookingVO detail(long id) {
        return mapper.detail(id);
    }

    @Override
    public PageResult<BookingVO> list(User principal, int page, int size, String status, Long venueId, LocalDate from, LocalDate to) {
        require(page>=1&&page<=1000000&&size>=1&&size<=100,400,"分页参数错误");
        User u = principal;
        if (status != null && status.isBlank()) status = null;
        LocalDate until = to == null ? null : to.plusDays(1);
        long total = mapper.count(u.admin(), u.id(), status, venueId, from, until);
        var items = mapper.page(u.admin(), u.id(), status, venueId, from, until, size, (page-1)*size);
        return new PageResult<>(items, total, page, size);
    }

    @Override
    public BookingVO submit(User principal, BookingSubmitDTO f, UUID key) {
        return prepare(principal,f,key,null,null);
    }

    @Override
    public BookingVO submitDraft(User principal, AssistantTurn.Draft draft, String policyVersion) {
        return prepare(principal,new BookingSubmitDTO(Long.parseLong(draft.selection().slotId()),draft.purpose()),
                draft.id(),policyVersion,draft.expiresAt());
    }

    private BookingVO prepare(User principal, BookingSubmitDTO f, UUID key, String version, OffsetDateTime expiry) {
        String purpose=text(f.purpose(),200);
        // 先检查重试请求，再在事务外调用模型，避免等待网络时占用数据库锁。
        var existing=mapper.previous(principal.id(),key.toString());
        if(!existing.isEmpty()) return replay(existing.get(0),f,purpose);
        String moderation=reviews.review(purpose);
        return transactions.execute(tx -> create(principal.id(),f,key,purpose,moderation,version,expiry));
    }

    private BookingVO replay(Map<String,Object> p, BookingSubmitDTO f, String purpose) {
        require((long)p.get("slot_id")==f.slotId() && purpose.equals(p.get("purpose")),409,"请勿更改重复提交的内容");
        return detail((long)p.get("id"));
    }

    private BookingVO create(long uid, BookingSubmitDTO f, UUID key, String purpose, String moderation,
                             String version, OffsetDateTime expiry) {
        // 先锁定规则快照和场馆，再按学生、时段顺序加锁。
        var policy = mapper.currentPolicy();
        var ids = mapper.venueForSlot(f.slotId());
        require(!ids.isEmpty(),404,"时段不存在");
        var venue = mapper.shareVenue(ids.get(0));
        mapper.lockGuard(uid);
        var previous = mapper.previous(uid, key.toString());
        if (!previous.isEmpty()) return replay(previous.get(0),f,purpose);
        require(expiry==null || now().atOffset(ZoneOffset.ofHours(8)).isBefore(expiry),409,"草稿已过期，请重新选择");
        require(version==null || version.equals(policy.get("version_id").toString()),409,"规则已变更，请重新核对");
        var slot = mapper.lockSlot(f.slotId());
        var time=((LocalDateTime)slot.get("starts_at"));
        var day = time.toLocalDate();
        require(((Number)venue.get("flag")).intValue()==1&&"1".equals(slot.get("available").toString()),409,"场馆或时段已关闭");
        require(time.isAfter(now())&&day.isBefore(now().toLocalDate().plusDays((int)policy.get("window_days"))),409,"已超出预约时间");
        int used = mapper.dailyCount(uid, day, day.plusDays(1));
        int pending = mapper.pendingCount(uid);
        require(used<(int)policy.get("daily_hours"),409,"当日预约额度已满");
        require(pending<(int)policy.get("pending_limit"),409,"待审核数量已达上限");
        require(mapper.occupied(f.slotId(), uid, time).isEmpty(),409,"位置已占用或你在该时段已有预约");
        var reservation = new Reservation(
                uid, f.slotId(), ids.get(0), time, (String) venue.get("name"),
                (String) slot.get("code"), purpose, (Long) policy.get("version_id"),
                time.minusMinutes((int) policy.get("cancel_minutes")), key.toString(),
                f.slotId() + ":" + purpose, moderation);
        mapper.insertBooking(reservation);
        long id = mapper.lastBookingId();
        mapper.occupy(f.slotId(), id, uid, time);
        return detail(id);
    }

    @Override
    @Transactional
    public BookingVO change(User principal, long id, BookingChangeDTO f, boolean review) {
        User u = principal;

        var rows = mapper.locator(id);
        require(!rows.isEmpty(),404,"预约不存在");
        var locator = rows.get(0);
        long vid=(long)locator.get("venue_id"), uid=(long)locator.get("student_id");
        if (u.admin())permissions.scope(u, vid);else require(!review&&u.id()==uid,404,"预约不存在");
        mapper.shareVenueId(vid);
        mapper.lockStudent(uid);
        mapper.lockSlotId((Long)locator.get("slot_id"));
        var r = mapper.lockReservation(id);
        boolean pending="PENDING".equals(r.get("status"));
        require(Objects.equals(f.version(), r.get("version_no"))&&(pending||"APPROVED".equals(r.get("status")))&&((LocalDateTime)r.get("starts_at")).isAfter(now()),409,"状态或时间已改变，请刷新");
        String kind, body;
        if (review) {
            require(pending&&u.admin(),409,"订单已处理");
            if ("APPROVE".equals(f.decision())) {
                require(!"MANUAL".equals(r.get("moderation"))||f.contentVerified(),400,"请先核对用途");
                kind="APPROVED";body="审核通过";
                mapper.approve(u.id(), id);
            } else{
                require("REJECT".equals(f.decision()),400,"不支持的审核操作");
                String reason = text(f.reason(),200);
                kind="REJECTED";body="审核驳回："+reason;
                mapper.reject(reason, u.id(), id);
            }
        } else{
            if (u.admin())require(f.confirmed(),400,"请确认紧急取消");
            else require(pending||!now().isAfter(((LocalDateTime)r.get("cancel_deadline"))),409,"已超过取消期限");
            String reason = u.admin()?text(f.reason(),200):"本人取消";
            kind="ADMIN_CANCEL";body="已取消："+reason;
            mapper.cancel(reason, u.id(), id);
        }
        if (!"APPROVED".equals(kind))require(mapper.release(id, (Long)locator.get("slot_id"))==1,409,"占位异常");
        if (u.admin())mapper.notifyStudent(id, f.version()+1, kind, body);
        mapper.recordAudit(u.id(), vid, u.admin()?kind:"CANCEL", id, UUID.randomUUID().toString());
        return detail(id);
    }

    @Override
    public List<Map<String, Object>> messages(User principal) {
        return mapper.messages(principal.id());
    }

    @Override
    public Ack read(User principal, long id) {
        require(mapper.markRead(id, principal.id())==1,404,"消息不存在");
        return new Ack(true);
    }
}
