package edu.campus.venue.service.impl;

import java.util.*;
import java.time.*;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.stereotype.Service;
import edu.campus.venue.common.Api;
import static edu.campus.venue.common.Api.*;
import edu.campus.venue.service.*;
import edu.campus.venue.mapper.AuditMapper;

@Service
public class AuditServiceImpl implements AuditService {
    private final AuditMapper mapper;
    private final PermissionService permissions;

    public AuditServiceImpl(AuditMapper mapper, PermissionService permissions) {
        this.mapper = mapper;
        this.permissions = permissions;
    }

    @Override
    public PageResult<AuditVO> logs(User principal, Long venueId, Long actorId, String action, LocalDate from, LocalDate to, int page, int size) {
        User user = principal;
        Api.require(page >= 1 && page <= 1000000 && size >= 1 && size <= 100,400,"分页参数无效");
        Api.require(from == null || to == null || !from.isAfter(to),400,"开始日期不能晚于结束日期");
        if (venueId != null) {
            require(venueId > 0,400,"场馆编号无效");
            permissions.scope(user, venueId);
        }
        require(actorId == null || actorId > 0,400,"操作人编号无效");
        if (action != null) action = text(action,64);
        LocalDateTime start = from == null ? null : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay();
        long total = mapper.count(user.id(), venueId, actorId, action, start, end);
        var rows = mapper.page(user.id(), venueId, actorId, action, start, end, size, (page-1)*size);

        return new PageResult<>(rows, total, page, size);
    }
}
