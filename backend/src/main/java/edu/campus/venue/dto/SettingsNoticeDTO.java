package edu.campus.venue.dto;

import java.time.OffsetDateTime;

public record SettingsNoticeDTO(String title, String body, OffsetDateTime startsAt, OffsetDateTime endsAt) {}
