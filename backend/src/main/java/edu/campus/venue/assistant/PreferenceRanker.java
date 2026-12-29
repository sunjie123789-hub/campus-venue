package edu.campus.venue.assistant;

import java.util.*;
import edu.campus.venue.vo.AssistantTurn.Candidate;

/** 只对已过滤的真实空位打分。每个维度按历史出现频次加权。 */
public final class PreferenceRanker {
    public record Visit(String venueId, int hour, boolean nearWindow, boolean hasSocket) {}
    private record Ranked(Candidate item, int score) {}
    private final List<Visit> history;
    private final List<Ranked> ranked = new ArrayList<>();

    public PreferenceRanker(List<Visit> history) {
        this.history = history;
    }

    public void add(Candidate slot, String venueId, boolean window, boolean socket) {
        int venue = 0, hour = 0, features = 0;
        for (Visit v : history) {
            if (venueId.equals(v.venueId())) venue++;
            if (slot.startsAt().getHour() == v.hour()) hour++;
            if (window && v.nearWindow()) features++;
            if (socket && v.hasSocket()) features++;
        }
        String reason = slot.reason();
        if (venue > 0) reason += " · 近30天此馆获批" + venue + "次";
        if (hour > 0) reason += " · 同一小时获批" + hour + "次";
        if (features > 0) reason += " · 符合以往设施偏好";
        var item = new Candidate(slot.slotId(),slot.venueName(),slot.resourceCode(),
                slot.startsAt(),slot.endsAt(),reason);
        ranked.add(new Ranked(item,3*venue + 2*hour + features));
    }

    public List<Candidate> best() {
        return ranked.stream().sorted(Comparator.comparingInt(Ranked::score).reversed()
                .thenComparing(x -> x.item().startsAt()).thenComparing(x -> x.item().resourceCode())
                .thenComparing(x -> x.item().slotId())).limit(3).map(Ranked::item).toList();
    }
}
