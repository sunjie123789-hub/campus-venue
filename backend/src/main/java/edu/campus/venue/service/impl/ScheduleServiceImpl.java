package edu.campus.venue.service.impl;

import java.util.*;
import edu.campus.venue.cache.VenueCache;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.*;
import edu.campus.venue.service.*;
import edu.campus.venue.mapper.ScheduleMapper;

@Service
public class ScheduleServiceImpl implements ScheduleService {
    private final ScheduleMapper mapper;
    private final PermissionService permissions;

    private final VenueCache cache;

    public ScheduleServiceImpl(ScheduleMapper mapper, PermissionService permissions, VenueCache cache) {
        this.cache = cache;
        this.mapper = mapper;
        this.permissions = permissions;
    }

    @Override
    public List<Map<String, Object>> venues(User principal) {
        return mapper.venues(principal.id());
    }

    @Override
    @Transactional
    public CreatedVO create(ScheduleVenueDTO f, User principal) {
        require(f.units()>0&&f.units()<=200&&f.capacity()>=f.units(),400,"资源数须在1至200之间且不超过容量");
        require(List.of("STUDY","LIBRARY","EXAM","BADMINTON").contains(text(f.category(),20)),400,"类型错误");
        mapper.create(text(f.name(),100), f.category(), f.capacity(), text(f.location(),160), f.description());
        long id = mapper.lastVenueId();
        mapper.authorize(principal.id(), id);
        for (int i=1;i<=7;i++)mapper.addWeekday(id, i);
        boolean court = f.category().equals("BADMINTON");
        for (int i=1;i<=f.units();i++)mapper.addResource(id, court?i+"号场":"A%02d".formatted(i), court?"COURT":"SEAT");
        cache.invalidateAfterCommit();
        return new CreatedVO(String.valueOf(id));
    }

    @Override
    @Transactional
    public Ack edit(long id, ScheduleVenueDTO f, User principal) {
        permissions.scope(principal, id);
        require(f.capacity()>0,400,"容量必须大于0");
        mapper.edit(text(f.name(),100), f.capacity(), text(f.location(),160), f.description(), id);
        cache.invalidateAfterCommit();
        return new Ack(true);
    }

    @Override
    @Transactional
    public Ack enable(long id, ScheduleFlagDTO f, User principal) {
        permissions.scope(principal, id);
        mapper.enable(f.enabled(), id);
        cache.invalidateAfterCommit();
        return new Ack(true);
    }

    @Override
    @Transactional
    public Ack hours(long id, ScheduleHoursDTO f, User principal) {
        permissions.scope(principal, id);
        require(f.start()>=0&&f.start()<f.end()&&f.end()<=24,400,"请检查开放时间");
        mapper.lockHours(id);
        require(mapper.conflicts(id, f.start(), f.end()).isEmpty(),409,"与有效预约冲突");
        mapper.updateWeek(f.start(), f.end(), id);
        mapper.updateSlots(f.start(), f.end(), id);
        return new Ack(true);
    }
    // 按需生成当天缺失的时段，检修状态独立保存。
    @Override
    @Transactional
    public List<Map<String, Object>> slots(long id, LocalDate date, User principal) {
        User u = principal;
        if (u.admin())permissions.scope(u, id);
        var today = now().toLocalDate();
        int days = mapper.windowDays();
        require(!date.isBefore(today)&&date.isBefore(today.plusDays(days)),400,"超出预约窗口");
        var v = mapper.shareVenue(id);
        require(!v.isEmpty()&&(u.admin()||v.get(0).get("enabled").toString().equals("1")),404,"场馆不可用");
        var rules = mapper.hours(id, date, date.getDayOfWeek().getValue());
        if (rules.isEmpty()||rules.get(0).get("open_hour")==null)return List.of();
        int lo=((Number)rules.get(0).get("open_hour")).intValue(), hi=((Number)rules.get(0).get("close_hour")).intValue();
        if (date.plusDays(1).atStartOfDay().isAfter(now())) {
            mapper.generateSlots(lo, hi, date, id);
        }
        return mapper.slots(u.admin()?1:0, u.id(), id, date, date.plusDays(1), lo, hi);
    }

    @Override
    @Transactional
    public Ack lock(ScheduleLockDTO f, User principal) {
        var ids = mapper.venueForSlot(f.slotId());
        require(!ids.isEmpty(),404,"不存在该时段");
        long v = ids.get(0);permissions.scope(principal, v);
        mapper.lockVenue(v);
        require(mapper.setMaintenance(f.locked()?principal.id():null, f.locked()?now():null, f.locked()?text(f.reason(),200):null, f.slotId(), f.locked())==1,409,"时段不可更改");
        return new Ack(true);
    }

    @Override
    public List<Map<String, Object>> stats(User principal) {
        return mapper.stats(principal.id());
    }

    @Override
    @Transactional
    public void expire() {
        for (var id:mapper.lockExpired()) {
            mapper.expire(id);
            mapper.release(id);
            mapper.notifyExpiry(id);
        }
    }
}
