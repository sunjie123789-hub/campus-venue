package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import edu.campus.venue.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SettingsMapper {
    List<NoticeVO> adminNotices(@Param("venueId") Long venueId);

    List<NoticeVO> activeNotices(@Param("venueId") Long venueId);

    List<NoticeVO> notice(@Param("id") Long id);

    PolicyVO policy();

    String lockVersion();

    int addPolicy(
            @Param("windowDays") Integer windowDays,
            @Param("dailyHours") Integer dailyHours,
            @Param("pendingLimit") Integer pendingLimit,
            @Param("cancelMinutes") Integer cancelMinutes);

    int activatePolicy();

    List<Long> owner(@Param("id") Long id);

    int addNotice(
            @Param("venueId") Long venueId,
            @Param("authorId") Long authorId,
            @Param("title") String title,
            @Param("body") String body,
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt);

    Long lastNoticeId();

    int editNotice(
            @Param("title") String title,
            @Param("body") String body,
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt,
            @Param("id") Long id);

    int withdraw(@Param("id") Long id);

    List<Map<String,Object>> rules(@Param("venueId") Long venueId);

    Long lockVenue(@Param("venueId") Long venueId);

    int reset(@Param("venueId") Long venueId, @Param("day") LocalDate day);

    int setDate(
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour);

    List<Map<String,Object>> hours(
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("weekday") Integer weekday);

    List<Map<String,Object>> conflicts(
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour);

    int updateSlots(
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour,
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until);
}
