package edu.campus.venue.entity;

import java.time.LocalDateTime;

/** 创建预约时的持久化字段，保留提交时的场馆、规则和取消期限快照。 */
public record Reservation(
        long studentId, long slotId, long venueId, LocalDateTime startsAt,
        String venueName, String resourceCode, String purpose, long policyId,
        LocalDateTime deadline, String requestKey, String digest, String moderation
) {}
