package edu.campus.venue.catalog;

// 保持与 OpenAPI Venue 必填字段一致，长整型 ID 对外使用字符串。
public record VenueVO(String id, String name, String category, int capacity,
                      boolean enabled, long revision) {}
