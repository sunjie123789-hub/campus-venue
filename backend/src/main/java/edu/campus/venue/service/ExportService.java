package edu.campus.venue.service;

import edu.campus.venue.common.Api.User;
import java.time.LocalDate;

public interface ExportService {
    byte[] reservations(User user, Long venueId, LocalDate from, LocalDate to, String status);
}
