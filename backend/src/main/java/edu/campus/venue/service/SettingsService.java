package edu.campus.venue.service;

import java.util.*;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;

public interface SettingsService {
    PolicyVO policy();

    PolicyVO publish(SettingsPolicyDTO f, User principal);

    List<NoticeVO> list(long id, User principal);

    NoticeVO add(long id, SettingsNoticeDTO f, User principal);

    NoticeVO edit(long id, SettingsNoticeDTO f, User principal);

    Ack withdraw(long id, User principal);

    List<Map<String, Object>> rules(long id, User principal);

    Ack holiday(long id, LocalDate date, SettingsHolidayDTO f, User principal);
}
