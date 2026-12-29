package edu.campus.venue.controller;

import edu.campus.venue.dto.RuleQuestion;
import edu.campus.venue.vo.RuleAnswer;
import edu.campus.venue.service.RuleAnswerService;
import org.springframework.web.bind.annotation.*;

@RestController
public class RuleAnswerController {
    private final RuleAnswerService service;

    public RuleAnswerController(RuleAnswerService service) {
        this.service=service;
    }

    @PostMapping("/api/assistant/rules")
    public RuleAnswer answer(@RequestBody RuleQuestion question) {
        return service.answer(question);
    }
}
