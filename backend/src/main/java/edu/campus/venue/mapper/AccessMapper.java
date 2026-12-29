package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccessMapper {
    List<Map<String,Object>> venuePermission(@Param("adminId") Long adminId, @Param("venueId") Long venueId);

    List<Map<String,Object>> permission(
            @Param("adminId") Long adminId,
            @Param("capability") String capability);

    Integer validSession(
            @Param("userId") Long userId,
            @Param("sessionVersion") Long sessionVersion,
            @Param("role") String role);
}
