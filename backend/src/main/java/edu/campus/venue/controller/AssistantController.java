package edu.campus.venue.controller;

import java.util.UUID;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.assistant.Conversation;
import edu.campus.venue.service.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import static edu.campus.venue.common.Api.user;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final AssistantService service;
    private final SettingsService settings;

    public AssistantController(AssistantService service, SettingsService settings) {
        this.service=service;
        this.settings=settings;
    }

    private Conversation conversation(HttpSession session) {
        synchronized(session) {
            if(session.getAttribute("assistant")==null) session.setAttribute("assistant",new Conversation());
            return (Conversation) session.getAttribute("assistant");
        }
    }

    @GetMapping("/recommendations")
    public java.util.List<AssistantTurn.Candidate> recommend(HttpSession session,
            @RequestParam java.time.LocalDate date, @RequestParam(required=false) Integer startHour,
            @RequestParam(required=false) Integer endHour, @RequestParam(required=false) Long venueId,
            @RequestParam(required=false) String kind, @RequestParam(required=false) Boolean nearWindow,
            @RequestParam(required=false) Boolean hasSocket) {
        return service.recommend(user(session),new AssistantTurn.Filters(date,startHour,endHour,
                venueId==null?null:venueId.toString(),kind,nearWindow,hasSocket));
    }

    @PostMapping("/turns")
    public AssistantTurn turn(@RequestBody AssistantQuery query,HttpSession session) {
        return conversation(session).search(service,user(session),query);
    }

    @PostMapping("/drafts")
    public AssistantTurn.Draft draft(@RequestBody DraftRequest request,HttpSession session) {
        return conversation(session).prepare(request,settings.policy());
    }

    @PostMapping("/drafts/{id}/confirm")
    public BookingVO confirm(@PathVariable UUID id,HttpSession session) {
        return conversation(session).confirm(service,user(session),id);
    }

    @DeleteMapping("/context")
    public Ack reset(HttpSession session) {
        conversation(session).reset();
        return new Ack(true);
    }
}
