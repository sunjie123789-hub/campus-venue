package edu.campus.venue.dto;

public record SettingsPolicyDTO(String expectedVersion, int windowDays, int dailyHours, int pendingLimit, int cancelMinutes) {}
