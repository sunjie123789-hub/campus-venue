package edu.campus.venue.vo;

public record AuditVO(String id, String actorId, String venueId, String action, String objectType, String objectId, String outcome, String traceId, String createdAt) {}
