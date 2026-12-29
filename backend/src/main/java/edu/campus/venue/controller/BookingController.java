package edu.campus.venue.controller;

import java.util.*;
import java.time.*;
import jakarta.servlet.http.*;
import static edu.campus.venue.common.Api.user;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.service.BookingService;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @GetMapping({"/me/reservations","/admin/reservations"})
    public PageResult<BookingVO> list(HttpSession session, @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(required = false) String status, @RequestParam(required = false) Long venueId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return service.list(user(session), page, size, status, venueId, from, to);
    }

    @PostMapping("/reservations")
    public BookingVO submit(HttpSession session, @RequestBody BookingSubmitDTO f, @RequestHeader("Idempotency-Key") UUID key) {
        return service.submit(user(session), f, key);
    }

    @PostMapping({"/reservations/{id}/cancel","/admin/reservations/{id}/cancel","/admin/reservations/{id}/review"})
    public BookingVO change(HttpSession session, @PathVariable long id, @RequestBody BookingChangeDTO f, HttpServletRequest req) {
        return service.change(user(session), id, f, req.getRequestURI().endsWith("/review"));
    }

    @GetMapping("/me/messages")
    public List<Map<String, Object>> messages(HttpSession session) {
        return service.messages(user(session));
    }

    @PutMapping("/me/messages/{id}/read")
    public Ack read(HttpSession session, @PathVariable long id) {
        return service.read(user(session), id);
    }
}
