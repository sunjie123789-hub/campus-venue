package edu.campus.venue.dto;

public record BookingChangeDTO(Integer version, String decision, String reason, boolean confirmed, boolean contentVerified) {}
