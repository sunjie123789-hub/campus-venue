package edu.campus.venue.controller;

import java.util.*;
import java.time.*;
import jakarta.servlet.http.*;
import static edu.campus.venue.common.Api.user;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.service.SettingsService;

@RestController
@RequestMapping("/api")
public class SettingsController {
    private final SettingsService service;

    public SettingsController(SettingsService service) {
        this.service = service;
    }

    @GetMapping({"/booking-policy","/admin/policy"})
    public PolicyVO policy() {
        return service.policy();
    }

    @PutMapping("/admin/policy")
    public PolicyVO publish(@RequestBody SettingsPolicyDTO f, HttpSession s) {
        return service.publish(f, user(s));
    }

    @GetMapping({"/admin/venues/{id}/announcements","/venues/{id}/announcements"})
    public List<NoticeVO> list(@PathVariable long id, HttpSession s) {
        return service.list(id, user(s));
    }

    @PostMapping("/admin/venues/{id}/announcements")
    public NoticeVO add(@PathVariable long id, @RequestBody SettingsNoticeDTO f, HttpSession s) {
        return service.add(id, f, user(s));
    }

    @PutMapping("/admin/announcements/{id}")
    public NoticeVO edit(@PathVariable long id, @RequestBody SettingsNoticeDTO f, HttpSession s) {
        return service.edit(id, f, user(s));
    }

    @PostMapping("/admin/announcements/{id}/withdraw")
    public Ack withdraw(@PathVariable long id, HttpSession s) {
        return service.withdraw(id, user(s));
    }

    @GetMapping("/admin/venues/{id}/rules")
    public List<Map<String, Object>> rules(@PathVariable long id, HttpSession s) {
        return service.rules(id, user(s));
    }

    @PutMapping("/admin/venues/{id}/holidays/{date}")
    public Ack holiday(@PathVariable long id, @PathVariable LocalDate date, @RequestBody SettingsHolidayDTO f, HttpSession s) {
        return service.holiday(id, date, f, user(s));
    }
}
