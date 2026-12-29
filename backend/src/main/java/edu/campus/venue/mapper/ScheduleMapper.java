package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ScheduleMapper {
    List<Map<String,Object>> venues(@Param("adminId") Long adminId);

    int create(
            @Param("name") String name,
            @Param("category") String category,
            @Param("capacity") Integer capacity,
            @Param("location") String location,
            @Param("description") String description);

    Long lastVenueId();

    int authorize(@Param("adminId") Long adminId, @Param("venueId") Long venueId);

    int addWeekday(@Param("venueId") Long venueId, @Param("weekday") Integer weekday);

    int addResource(@Param("venueId") Long venueId, @Param("code") String code, @Param("kind") String kind);

    int edit(
            @Param("name") String name,
            @Param("capacity") Integer capacity,
            @Param("location") String location,
            @Param("description") String description,
            @Param("venueId") Long venueId);

    int enable(@Param("enabled") boolean enabled, @Param("venueId") Long venueId);

    Long lockHours(@Param("venueId") Long venueId);

    List<Map<String,Object>> conflicts(
            @Param("venueId") Long venueId,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour);

    int updateWeek(
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour,
            @Param("venueId") Long venueId);

    int updateSlots(
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour,
            @Param("venueId") Long venueId);

    Integer windowDays();

    List<Map<String,Object>> shareVenue(@Param("venueId") Long venueId);

    List<Map<String,Object>> hours(
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("weekday") Integer weekday);

    int generateSlots(
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour,
            @Param("day") LocalDate day,
            @Param("venueId") Long venueId);

    List<Map<String,Object>> slots(
            @Param("adminFlag") Integer adminFlag,
            @Param("userId") Long userId,
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour);

    List<Long> venueForSlot(@Param("slotId") Long slotId);

    Long lockVenue(@Param("venueId") Long venueId);

    int setMaintenance(
            @Param("actorId") Long actorId,
            @Param("lockedAt") LocalDateTime lockedAt,
            @Param("reason") String reason,
            @Param("slotId") Long slotId,
            @Param("locked") boolean locked);

    List<Map<String,Object>> stats(@Param("adminId") Long adminId);

    List<Long> lockExpired();

    int expire(@Param("id") Long id);

    int release(@Param("id") Long id);

    int notifyExpiry(@Param("id") Long id);
}
