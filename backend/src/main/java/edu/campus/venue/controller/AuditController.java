package edu.campus.venue.controller;

import java.util.*;
import java.time.*;
import jakarta.servlet.http.*;
import static edu.campus.venue.common.Api.user;
import edu.campus.venue.common.PageResult;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.service.AuditService;

@RestController
public class AuditController {
    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/audit-logs")
    public PageResult<AuditVO> logs(HttpSession session,
            @RequestParam(required = false) Long venueId, @RequestParam(required = false) Long actorId,
            @RequestParam(required = false) String action, @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to, @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="10") int size) {
        return service.logs(user(session), venueId, actorId, action, from, to, page, size);
    }
}
