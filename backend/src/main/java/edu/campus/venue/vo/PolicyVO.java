package edu.campus.venue.vo;

public record PolicyVO(String version, int windowDays, int dailyHours, int pendingLimit, int cancelMinutes) {}
