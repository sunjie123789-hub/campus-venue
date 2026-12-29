package edu.campus.venue.vo;

public record NoticeVO(String id, String venueId, String title, String body, boolean withdrawn, String startsAt, String endsAt) {}
