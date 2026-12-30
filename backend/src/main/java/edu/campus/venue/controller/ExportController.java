package edu.campus.venue.controller;

import edu.campus.venue.service.ExportService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import static edu.campus.venue.common.Api.user;

@RestController
public class ExportController {
    private final ExportService service;

    public ExportController(ExportService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/export")
    public ResponseEntity<byte[]> download(HttpSession session, @RequestParam(required=false) Long venueId,
            @RequestParam(required=false) LocalDate from, @RequestParam(required=false) LocalDate to,
            @RequestParam(required=false) String status) {
        byte[] file = service.reservations(user(session),venueId,from,to,status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=reservations.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }
}
