package edu.campus.venue.catalog;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/venues")
public class VenueController {
    private final VenueService service;

    public VenueController(VenueService service) {
        this.service = service;
    }

    // TODO 6：在方法上补充 @GetMapping，使完整路径为 GET /api/venues/{id}。
    @GetMapping("/{id}")
    public VenueVO detail(@PathVariable("id") Long id) {
        // TODO 7：把路径中的 id 交给 service.detail，按 OpenAPI 直接返回 VenueVO。
        return service.detail(id);
    }
    @GetMapping
    public List<VenueVO> list(@RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "10") int size,
                              @RequestParam(defaultValue = "自习") String keyword,
                              @RequestParam(defaultValue = "STUDy") String category
    ){
        return service.list(page,size,keyword,category);
    }
}
