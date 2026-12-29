package edu.campus.venue.vo;

import java.time.*;
import java.util.*;
import com.fasterxml.jackson.annotation.JsonInclude;

public record AssistantTurn(int revision, String state, String message, Filters filters, List<Candidate> candidates) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Filters(LocalDate date, Integer startHour, Integer endHour, String venueId,
                          String kind, Boolean nearWindow, Boolean hasSocket) {}
    public record Candidate(String slotId, String venueName, String resourceCode,
                            OffsetDateTime startsAt, OffsetDateTime endsAt, String reason) {}
    public record Draft(UUID id, int revision, Candidate selection, String purpose,
                        OffsetDateTime cancelDeadline, OffsetDateTime expiresAt) {}
}
