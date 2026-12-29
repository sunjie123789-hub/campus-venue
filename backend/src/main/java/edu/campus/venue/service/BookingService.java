package edu.campus.venue.service;

import java.util.*;
import java.time.*;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;

public interface BookingService {
    PageResult<BookingVO> list(User principal, int page, int size, String status, Long venueId, LocalDate from, LocalDate to);

    BookingVO submit(User principal, BookingSubmitDTO f, UUID key);

    BookingVO submitDraft(User principal, AssistantTurn.Draft draft, String policyVersion);

    BookingVO change(User principal, long id, BookingChangeDTO f, boolean review);

    List<Map<String, Object>> messages(User principal);

    Ack read(User principal, long id);
}
