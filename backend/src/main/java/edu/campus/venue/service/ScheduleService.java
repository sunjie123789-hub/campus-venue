package edu.campus.venue.service;

import java.util.*;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;

public interface ScheduleService {
    List<Map<String, Object>> venues(User principal);

    CreatedVO create(ScheduleVenueDTO f, User principal);

    Ack edit(long id, ScheduleVenueDTO f, User principal);

    Ack enable(long id, ScheduleFlagDTO f, User principal);

    Ack hours(long id, ScheduleHoursDTO f, User principal);

    List<Map<String, Object>> slots(long id, LocalDate date, User principal);

    Ack lock(ScheduleLockDTO f, User principal);

    List<Map<String, Object>> stats(User principal);

    void expire();
}
