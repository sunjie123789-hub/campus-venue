package edu.campus.venue.service.impl;

import java.util.*;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.*;
import edu.campus.venue.service.*;
import edu.campus.venue.mapper.SettingsMapper;

@Service
public class SettingsServiceImpl implements SettingsService {
    private final SettingsMapper mapper;
    private final PermissionService permissions;

    public SettingsServiceImpl(SettingsMapper mapper, PermissionService permissions) {
        this.mapper = mapper;
        this.permissions = permissions;
    }

    @Override
    public PolicyVO policy() {
        return mapper.policy();
    }

    @Override
    @Transactional
    public PolicyVO publish(SettingsPolicyDTO f, User principal) {
        permissions.grant(principal,"POLICY_EDIT");
        require(f.windowDays()>=1 && f.windowDays()<=30 && f.dailyHours()>=1 && f.dailyHours()<=24
            && f.pendingLimit()>=1 && f.pendingLimit()<=30 && f.cancelMinutes()>=1 && f.cancelMinutes()<=1440,400,"规则数值超出范围");
        String current = mapper.lockVersion();
        require(current.equals(f.expectedVersion()),409,"规则已变更，请刷新后重试");
        mapper.addPolicy(f.windowDays(), f.dailyHours(), f.pendingLimit(), f.cancelMinutes());
        mapper.activatePolicy();
        return policy();
    }

    @Override
    public List<NoticeVO> list(long id, User principal) {
        if (principal.admin()) {
            permissions.scope(principal, id);
            return mapper.adminNotices(id);
        }
        return mapper.activeNotices(id);
    }

    private long owner(long id, User principal) {
        var ids = mapper.owner(id);
        require(!ids.isEmpty(),404,"公告不存在");
        permissions.scope(principal, ids.get(0));
        return ids.get(0);
    }

    @Override
    @Transactional
    public NoticeVO add(long id, SettingsNoticeDTO f, User principal) {
        permissions.scope(principal, id);
        return save(id, null, f, principal);
    }

    @Override
    @Transactional
    public NoticeVO edit(long id, SettingsNoticeDTO f, User principal) {
        return save(owner(id, principal), id, f, principal);
    }
    private NoticeVO save(long venue, Long id, SettingsNoticeDTO f, User principal) {
        require(f.startsAt()!=null && f.endsAt()!=null && f.endsAt().isAfter(f.startsAt()),400,"结束时间必须晚于开始时间");
        var zone = ZoneOffset.ofHours(8);
        var start = f.startsAt().withOffsetSameInstant(zone).toLocalDateTime();
        var end = f.endsAt().withOffsetSameInstant(zone).toLocalDateTime();
        String title = text(f.title(),120), body = text(f.body(),5000);
        if (id==null) {
            mapper.addNotice(venue, principal.id(), title, body, start, end);
            id = mapper.lastNoticeId();
        } else require(mapper.editNotice(title, body, start, end, id)==1,409,"公告已撤回");
        return mapper.notice(id).get(0);
    }

    @Override
    @Transactional
    public Ack withdraw(long id, User principal) {
        owner(id, principal);
        mapper.withdraw(id);
        return new Ack(true);
    }

    @Override
    public List<Map<String, Object>> rules(long id, User principal) {
        permissions.scope(principal, id);
        return mapper.rules(id).stream().map(row -> {
                row.put("closed", row.get("openHour")==null);
                row.values().removeIf(Objects::isNull);
                return row;
            }).toList();
    }

    @Override
    @Transactional
    public Ack holiday(long id, LocalDate date, SettingsHolidayDTO f, User principal) {
        permissions.scope(principal, id);
        require(!date.isBefore(now().toLocalDate()),400,"不能修改过去的日期");
        mapper.lockVenue(id);
        if (f.reset()) {
            mapper.reset(id, date);
        } else{
            Integer lo = f.closed()?null:f.openHour(), hi = f.closed()?null:f.closeHour();
            require(f.closed() || (lo!=null && hi!=null && lo>=0 && hi<=24 && lo<hi),400,"开放时间无效");
            mapper.setDate(id, date, lo, hi);
        }
        var hours = mapper.hours(id, date, date.getDayOfWeek().getValue());
        int lo=0, hi=0;
        if (!hours.isEmpty() && hours.get(0).get("open_hour")!=null) {
            lo=((Number)hours.get(0).get("open_hour")).intValue();
            hi=((Number)hours.get(0).get("close_hour")).intValue();
        }
        require(mapper.conflicts(id, date, date.plusDays(1), lo, hi).isEmpty(),409,"有有效预约，请先处理冲突订单");
        mapper.updateSlots(lo, hi, id, date, date.plusDays(1));
        return new Ack(true);
    }
}
