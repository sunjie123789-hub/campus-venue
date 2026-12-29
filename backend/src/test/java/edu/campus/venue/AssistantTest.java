package edu.campus.venue;

import edu.campus.venue.assistant.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.vo.AssistantTurn.*;
import edu.campus.venue.common.Api.User;
import edu.campus.venue.service.AssistantService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AssistantTest {
    LocalDate today=LocalDate.of(2026,12,29);
    User student=new User(2,"demo","STUDENT",1);
    Conversation chat=new Conversation();
    PolicyVO policy=new PolicyVO("1",7,3,3,30);
    int calls;
    AssistantService fake=new AssistantService(){
        public List<Candidate> recommend(User u,Filters filters){return List.of();}
        public AssistantTurn search(User u,AssistantTurn old,AssistantQuery q){
            var time=OffsetDateTime.now().plusDays(1);
            var c=new Candidate("7","自习室","A01",time,time.plusHours(1),"空闲");
            return new AssistantTurn(q.revision()+1,"RESULTS","",SearchConditions.local(q.text(),today),List.of(c));
        }
        public BookingVO confirm(User u,Draft draft,String version){
            calls++;
            return new BookingVO("1","7","2","自习室","A01","","","自习","PENDING",0,
                    null,null,1,null,null,null,null,null,null,null);
        }
    };
    Draft prepare(){
        chat.search(fake,student,new AssistantQuery("明天下午",0,false));
        return chat.prepare(new DraftRequest("7",1,"自习"),policy);
    }
    @Test void multiTurn(){
        var f=SearchConditions.local("明天下午三点靠窗",today);
        f=SearchConditions.merge(f,SearchConditions.local("还要带插座",today));
        assertEquals(today.plusDays(1),f.date());
        assertEquals(15,f.startHour());
        assertTrue(f.nearWindow() && f.hasSocket());
        f=SearchConditions.merge(f,SearchConditions.local("改成后天晚上七点打羽毛球",today));
        assertEquals(19,f.startHour());
        assertEquals("COURT",f.kind());
        assertNull(f.nearWindow());
    }
    @Test void explicitRange(){
        var f=SearchConditions.local("2027-01-01 14:00到16:00",today);
        assertEquals(14,f.startHour());
        assertEquals(16,f.endHour());
        assertThrows(ResponseStatusException.class,()->SearchConditions.local("25点",today));
    }
    @Test void repeatConfirm(){
        var draft=prepare();
        assertEquals(0,calls);
        assertSame(chat.confirm(fake,student,draft.id()),chat.confirm(fake,student,draft.id()));
        assertEquals(1,calls);
    }
    @Test void staleDraft(){
        var draft=prepare();
        chat.search(fake,student,new AssistantQuery("改成上午",1,false));
        assertThrows(ResponseStatusException.class,()->chat.confirm(fake,student,draft.id()));
        assertThrows(ResponseStatusException.class,()->chat.prepare(new DraftRequest("999",2,"自习"),policy));
        chat.reset();
        assertThrows(ResponseStatusException.class,()->chat.prepare(new DraftRequest("7",2,"自习"),policy));
        assertEquals(0,calls);
    }
}
