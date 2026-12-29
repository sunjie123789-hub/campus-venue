package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import edu.campus.venue.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuditMapper {
    Long count(
            @Param("adminId") Long adminId,
            @Param("venueId") Long venueId,
            @Param("actorId") Long actorId,
            @Param("action") String action,
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt);

    List<AuditVO> page(
            @Param("adminId") Long adminId,
            @Param("venueId") Long venueId,
            @Param("actorId") Long actorId,
            @Param("action") String action,
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt,
            @Param("size") Integer size,
            @Param("offset") Integer offset);
}
