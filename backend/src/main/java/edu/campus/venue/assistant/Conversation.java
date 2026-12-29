package edu.campus.venue.assistant;

import edu.campus.venue.vo.*;
import edu.campus.venue.vo.AssistantTurn.Draft;
import edu.campus.venue.dto.*;
import edu.campus.venue.common.Api.User;
import edu.campus.venue.service.*;
import java.time.*;
import java.util.*;
import static edu.campus.venue.common.Api.*;

public class Conversation {
    private AssistantTurn turn;
    private Draft draft;
    private String policyVersion;
    private BookingVO submitted;

    public synchronized AssistantTurn search(AssistantService service, User user, AssistantQuery query) {
        turn=service.search(user,turn,query);
        draft=null;
        submitted=null;
        return turn;
    }

    public synchronized Draft prepare(DraftRequest request, PolicyVO policy) {
        require(turn!=null && Objects.equals(request.revision(),turn.revision()),409,"条件已变化，请重新查询");
        var selection=turn.candidates().stream().filter(x->x.slotId().equals(request.slotId())).findFirst();
        require(selection.isPresent(),400,"请选择本次查询的候选项");
        var slot=selection.orElseThrow();
        var clock=now().atOffset(ZoneOffset.ofHours(8));
        require(slot.startsAt().isAfter(clock),409,"该时段已开始");
        draft=new Draft(UUID.randomUUID(),turn.revision(),slot,text(request.purpose(),200),
                slot.startsAt().minusMinutes(policy.cancelMinutes()),clock.plusMinutes(5));
        policyVersion=policy.version();
        submitted=null;
        return draft;
    }

    public synchronized BookingVO confirm(AssistantService service, User user, UUID id) {
        require(draft!=null && draft.id().equals(id),409,"草稿已失效，请重新选择");
        if(submitted==null) submitted=service.confirm(user,draft,policyVersion);
        return submitted;
    }

    public synchronized void reset() {
        turn=null;
        draft=null;
        submitted=null;
    }
}
