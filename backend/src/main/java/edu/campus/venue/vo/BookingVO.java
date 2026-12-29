package edu.campus.venue.vo;

import java.time.LocalDateTime;

public record BookingVO(String id, String slotId, String venueId, String venueName, String resourceCode,
        String startsAt, String endsAt, String purpose, String status, int version,
        LocalDateTime createdAt, LocalDateTime cancelDeadline, int canCancel, String rejectReason,
        String cancelReason, LocalDateTime reviewedAt, LocalDateTime cancelledAt,
        String moderation, String studentNo, String fullName) {}
