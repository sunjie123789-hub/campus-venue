package edu.campus.venue.vo;

public record VenueVO(String id, String name, String category, int capacity,
                      boolean enabled, long revision) {}
