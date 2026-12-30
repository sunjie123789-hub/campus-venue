package edu.campus.venue.vo;

import java.time.LocalDateTime;

public record ExportRow(long id, String username, String venueName, String resourceCode,
                        LocalDateTime startsAt, String status, LocalDateTime createdAt,
                        String rejectReason) {}
