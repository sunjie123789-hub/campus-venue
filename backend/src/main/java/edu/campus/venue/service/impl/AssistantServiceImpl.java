package edu.campus.venue.service.impl;

import edu.campus.venue.assistant.*;
import edu.campus.venue.common.Api.User;
import edu.campus.venue.dto.*;
import edu.campus.venue.mapper.BookingMapper;
import edu.campus.venue.service.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.vo.AssistantTurn.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.*;

@Service
public class AssistantServiceImpl implements AssistantService {
    private final VenueService venues;
    private final ScheduleService schedule;
    private final SettingsService settings;
    private final BookingService bookings;
    private final BookingMapper mapper;
    private final DeepSeekParser parser;
    private static final Filters EMPTY = new Filters(null,null,null,null,null,null,null);

    public AssistantServiceImpl(VenueService venues, ScheduleService schedule, SettingsService settings,
                                BookingService bookings, BookingMapper mapper, DeepSeekParser parser) {
        this.venues=venues;
        this.schedule=schedule;
        this.settings=settings;
        this.bookings=bookings;
        this.mapper=mapper;
        this.parser=parser;
    }

    @Override
    public AssistantTurn search(User user, AssistantTurn previous, AssistantQuery query) {
        String q=text(query.text(),500);
        int revision=previous==null?0:previous.revision();
        require(Objects.equals(query.revision(),revision),409,"会话已变更，请重新开始");
        LocalDate today=now().toLocalDate();
        var local=SearchConditions.local(q,today);
        var parsed=query.useModel()?parser.extract(q,today):null;
        var delta=parsed==null?local:SearchConditions.merge(local,parsed);
        var all=venues.list(1,100,null,null).items();
        for(var venue:all) {
            if(q.contains(venue.name())) {
                delta=new Filters(delta.date(),delta.startHour(),delta.endHour(),venue.id(),
                        "BADMINTON".equals(venue.category())?"COURT":delta.kind(),delta.nearWindow(),delta.hasSocket());
                break;
            }
        }
        var old=previous==null?EMPTY:previous.filters();
        var f=SearchConditions.merge(old,delta);
        String prefix=query.useModel() && parsed==null?"模型不可用，已使用本地解析。":"";
        String clarify=null;
        if(delta.equals(EMPTY) && !q.equals("刷新余位")) clarify="请告诉我日期、时间或场馆，例如“明天下午三点打羽毛球”。";
        else if(f.date()==null) clarify="你想预约哪一天？可以说今天、明天或具体日期。";
        else if(f.date().isBefore(today) || !f.date().isBefore(today.plusDays(settings.policy().windowDays())))
            clarify="日期超出可预约范围，请换一天。";
        else if(f.startHour()==null) clarify="你想几点使用？可以说上午、下午或晚上七点。";
        if(clarify!=null) return new AssistantTurn(revision+1,"CLARIFY",prefix+clarify,f,List.of());

        var matches = rank(user,f,all);
        String message=matches.isEmpty()?"没有匹配的空位。可以换个时段，或说“不用靠窗”。":"以下时段目前可约，选择后还需确认。";
        return new AssistantTurn(revision+1,matches.isEmpty()?"EMPTY":"RESULTS",prefix+message,f,List.copyOf(matches));
    }

    @Override
    public List<Candidate> recommend(User user, Filters filters) {
        require(filters.date()!=null,400,"请选择日期");
        int start=filters.startHour()==null?0:filters.startHour();
        int end=filters.endHour()==null?24:filters.endHour();
        require(start>=0 && start<end && end<=24,400,"时段无效");
        require(filters.kind()==null || Set.of("SEAT","COURT","ROOM").contains(filters.kind()),400,"资源类型无效");
        var all=filters.venueId()==null ? venues.list(1,100,null,null).items()
                : List.of(venues.detail(Long.valueOf(filters.venueId())));
        return rank(user,new Filters(filters.date(),start,end,filters.venueId(),filters.kind(),
                filters.nearWindow(),filters.hasSocket()),all);
    }

    private List<Candidate> rank(User user, Filters f, List<VenueVO> all) {
        var ranker = new PreferenceRanker(mapper.recentVisits(user.id()));
        for(var venue:all) {
            if(f.venueId()!=null && !venue.id().equals(f.venueId())) continue;
            if("COURT".equals(f.kind()) && !"BADMINTON".equals(venue.category())) continue;

            for(var row:schedule.slots(Long.parseLong(venue.id()),f.date(),user)) {
                int h=((Number)row.get("hourNo")).intValue();
                if(h<f.startHour() || h>=f.endHour() || !"空闲".equals(row.get("state"))) continue;
                if(f.kind()!=null && !f.kind().equals(row.get("kind"))) continue;
                boolean window=yes(row.get("nearWindow")), socket=yes(row.get("hasSocket"));
                if(Boolean.TRUE.equals(f.nearWindow()) && !window || Boolean.TRUE.equals(f.hasSocket()) && !socket) continue;
                var start=f.date().atTime(h,0).atOffset(ZoneOffset.ofHours(8));
                String reason="该时段空闲"+(window?" · 靠窗":"")+(socket?" · 有插座":"");
                ranker.add(new Candidate(row.get("id").toString(),venue.name(),row.get("code").toString(),
                        start,start.plusHours(1),reason),venue.id(),window,socket);

            }

        }
        return ranker.best();
    }

    private static boolean yes(Object v) {
        return Boolean.TRUE.equals(v) || "1".equals(String.valueOf(v));
    }

    @Override
    public BookingVO confirm(User user, Draft draft, String policyVersion) {
        require(now().atOffset(ZoneOffset.ofHours(8)).isBefore(draft.expiresAt()),409,"草稿已过期，请重新选择");
        return bookings.submitDraft(user,draft,policyVersion);
    }
}
