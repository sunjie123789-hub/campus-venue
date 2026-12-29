package edu.campus.venue.dto;

public record ScheduleLockDTO(long slotId, String reason, boolean locked) {}
