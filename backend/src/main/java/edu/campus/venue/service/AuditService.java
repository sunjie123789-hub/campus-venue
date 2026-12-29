package edu.campus.venue.service;

import java.util.*;
import java.time.*;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;

public interface AuditService {
    PageResult<AuditVO> logs(User principal, Long venueId, Long actorId, String action, LocalDate from, LocalDate to, int page, int size);
}
