package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import edu.campus.venue.entity.Reservation;
import edu.campus.venue.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BookingMapper {
    List<edu.campus.venue.assistant.PreferenceRanker.Visit> recentVisits(@Param("studentId") long studentId);

    Long count(
            @Param("admin") boolean admin,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until);

    List<BookingVO> page(
            @Param("admin") boolean admin,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("venueId") Long venueId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until,
            @Param("size") Integer size,
            @Param("offset") Integer offset);

    BookingVO detail(@Param("id") Long id);

    Map<String,Object> currentPolicy();

    List<Long> venueForSlot(@Param("slotId") Long slotId);

    Map<String,Object> shareVenue(@Param("venueId") Long venueId);

    Long lockGuard(@Param("studentId") Long studentId);

    List<Map<String,Object>> previous(
            @Param("studentId") Long studentId,
            @Param("requestKey") String requestKey);

    Map<String,Object> lockSlot(@Param("slotId") Long slotId);

    Integer dailyCount(
            @Param("studentId") Long studentId,
            @Param("day") LocalDate day,
            @Param("until") LocalDate until);

    Integer pendingCount(@Param("studentId") Long studentId);

    List<Map<String,Object>> occupied(
            @Param("slotId") Long slotId,
            @Param("studentId") Long studentId,
            @Param("startsAt") LocalDateTime startsAt);

    int insertBooking(Reservation reservation);

    Long lastBookingId();

    int occupy(
            @Param("slotId") Long slotId,
            @Param("reservationId") Long reservationId,
            @Param("studentId") Long studentId,
            @Param("startsAt") LocalDateTime startsAt);

    List<Map<String,Object>> locator(@Param("id") Long id);

    Long shareVenueId(@Param("venueId") Long venueId);

    Long lockStudent(@Param("studentId") Long studentId);

    Long lockSlotId(@Param("slotId") Long slotId);

    Map<String,Object> lockReservation(@Param("id") Long id);

    int approve(@Param("actorId") Long actorId, @Param("id") Long id);

    int reject(@Param("reason") String reason, @Param("actorId") Long actorId, @Param("id") Long id);

    int cancel(@Param("reason") String reason, @Param("actorId") Long actorId, @Param("id") Long id);

    int release(@Param("id") Long id, @Param("slotId") Long slotId);

    int notifyStudent(
            @Param("id") Long id,
            @Param("version") Integer version,
            @Param("kind") String kind,
            @Param("body") String body);

    int recordAudit(
            @Param("actorId") Long actorId,
            @Param("venueId") Long venueId,
            @Param("action") String action,
            @Param("id") Long id,
            @Param("traceId") String traceId);

    List<Map<String,Object>> messages(@Param("studentId") Long studentId);

    int markRead(@Param("id") Long id, @Param("studentId") Long studentId);
}
