package edu.campus.venue.service;

import edu.campus.venue.common.Api.User;
import edu.campus.venue.dto.AssistantQuery;
import edu.campus.venue.vo.*;
import edu.campus.venue.vo.AssistantTurn.Draft;

public interface AssistantService {
    AssistantTurn search(User user, AssistantTurn previous, AssistantQuery query);
    java.util.List<AssistantTurn.Candidate> recommend(User user, AssistantTurn.Filters filters);
    BookingVO confirm(User user, Draft draft, String policyVersion);
}
