package edu.campus.venue.controller;

import java.util.*;
import java.time.*;
import jakarta.servlet.http.*;
import static edu.campus.venue.common.Api.user;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.service.ScheduleService;

@RestController
@RequestMapping("/api")
public class ScheduleController {
    private final ScheduleService service;

    public ScheduleController(ScheduleService service) {
        this.service = service;
    }

    @GetMapping("/admin/venues")
    public List<Map<String, Object>> venues(HttpSession s) {
        return service.venues(user(s));
    }

    @PostMapping("/admin/venues")
    public CreatedVO create(@RequestBody ScheduleVenueDTO f, HttpSession s) {
        return service.create(f, user(s));
    }

    @PutMapping("/admin/venues/{id}")
    public Ack edit(@PathVariable long id, @RequestBody ScheduleVenueDTO f, HttpSession s) {
        return service.edit(id, f, user(s));
    }

    @PutMapping("/admin/venues/{id}/enabled")
    public Ack enable(@PathVariable long id, @RequestBody ScheduleFlagDTO f, HttpSession s) {
        return service.enable(id, f, user(s));
    }

    @PutMapping("/admin/venues/{id}/hours")
    public Ack hours(@PathVariable long id, @RequestBody ScheduleHoursDTO f, HttpSession s) {
        return service.hours(id, f, user(s));
    }

    @GetMapping({"/venues/{id}/slots","/admin/venues/{id}/slots"})
    public List<Map<String, Object>> slots(@PathVariable long id, @RequestParam LocalDate date, HttpSession session) {
        return service.slots(id, date, user(session));
    }

    @PostMapping("/admin/maintenance/slot")
    public Ack lock(@RequestBody ScheduleLockDTO f, HttpSession session) {
        return service.lock(f, user(session));
    }

    @GetMapping("/admin/statistics")
    public List<Map<String, Object>> stats(HttpSession s) {
        return service.stats(user(s));
    }
}
