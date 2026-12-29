package edu.campus.venue.service;

import java.util.*;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;

public interface AccountService {

    User authenticate(AccountLoginDTO f);

    Map<String, Object> me(User principal);

    List<Map<String, Object>> students(User principal);

    AccountStudentDTO add(AccountStudentDTO f, User principal);

    Ack enable(String no, AccountFlagDTO f, User principal);

    ActivationCodeVO issue(String no, User principal);

    Ack register(AccountActivationDTO f);
}
