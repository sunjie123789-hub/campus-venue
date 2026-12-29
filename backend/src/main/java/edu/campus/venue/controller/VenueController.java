package edu.campus.venue.controller;

import edu.campus.venue.service.VenueService;
import edu.campus.venue.vo.VenueVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/venues")
public class VenueController {
    private final VenueService service;

    public VenueController(VenueService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public VenueVO detail(@PathVariable("id") Long id) {
        return service.detail(id);
    }

    @GetMapping
    public edu.campus.venue.common.PageResult<VenueVO> list(
            @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(required = false) String keyword, @RequestParam(required = false) String category) {
        return service.list(page, size, keyword, category);
    }
}
