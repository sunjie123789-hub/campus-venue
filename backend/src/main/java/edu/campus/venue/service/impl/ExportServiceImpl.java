package edu.campus.venue.service.impl;

import edu.campus.venue.common.Api.User;
import edu.campus.venue.mapper.ExportMapper;
import edu.campus.venue.service.ExportService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.require;

@Service
public class ExportServiceImpl implements ExportService {
    private final ExportMapper mapper;

    public ExportServiceImpl(ExportMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public byte[] reservations(User user, Long venueId, LocalDate from, LocalDate to, String status) {
        require(user.admin(),403,"仅管理员可导出");
        require(venueId == null || venueId > 0,400,"场馆编号无效");
        require(from == null || to == null || !from.isAfter(to),400,"开始日期不能晚于结束日期");
        require(to == null || to.getYear() < 10000,400,"结束日期超出范围");
        if (status != null && status.isBlank()) status = null;
        require(status == null || ReservationWorkbook.STATUS.containsKey(status),400,"预约状态无效");
        var scope = mapper.authorizedVenues(user.id(),venueId);
        require(!scope.isEmpty(),403,"无对应场馆导出权限");

        // 权限、筛选结果和审计范围使用同一快照。关闭游标后再写日志。
        byte[] file;
        try (var rows = mapper.orders(user.id(),venueId,from,to == null ? null : to.plusDays(1),status)) {
            file = ReservationWorkbook.write(rows);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String trace = UUID.randomUUID().toString();
        for (long id : scope) mapper.record(user.id(),id,trace);
        return file;
    }
}
