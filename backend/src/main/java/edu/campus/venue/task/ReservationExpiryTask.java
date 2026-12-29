package edu.campus.venue.task;

import edu.campus.venue.service.ScheduleService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiryTask {
    private final ScheduleService service;

    public ReservationExpiryTask(ScheduleService service) {
        this.service = service;
    }

    @Scheduled(initialDelay=30000, fixedDelay=60000)
    public void expire() {
        service.expire();
    }
}
