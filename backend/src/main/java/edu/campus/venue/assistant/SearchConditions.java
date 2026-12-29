package edu.campus.venue.assistant;

import java.time.*;
import java.util.regex.*;
import edu.campus.venue.vo.AssistantTurn.Filters;
import static edu.campus.venue.common.Api.require;

public final class SearchConditions {
    private SearchConditions() {}
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern HOUR = Pattern.compile("(\\d{1,2}|[一二两三四五六七八九十]{1,3})(?:点|时|[:：]00|(?=到|至|[-~]))");
    private static int hour(String s) {
        if (Character.isDigit(s.charAt(0))) return Integer.parseInt(s);
        String digits="零一二三四五六七八九";
        s=s.replace('两','二');
        int i=s.indexOf('十');
        if(i<0) return digits.indexOf(s);
        return (i==0?1:digits.indexOf(s.charAt(0)))*10+(i==s.length()-1?0:digits.indexOf(s.charAt(i+1)));
    }

    public static Filters local(String q, LocalDate today) {
        LocalDate date=null;
        Matcher dm=DATE.matcher(q);
        if(dm.find()) {
            try {date=LocalDate.parse(dm.group());}
            catch(DateTimeException e){require(false,400,"日期无效");}
            q=dm.replaceAll("");
        } else if(q.contains("后天")) date=today.plusDays(2);
        else if(q.contains("明天")) date=today.plusDays(1);
        else if(q.contains("今天")) date=today;
        Integer start=null,end=null;
        if(q.matches(".*(早上|上午).*")) {start=0;end=12;}
        if(q.contains("中午")) {start=11;end=14;}
        if(q.contains("下午")) {start=13;end=18;}
        if(q.contains("晚上")||q.contains("傍晚")) {start=18;end=24;}
        boolean pm=start!=null && start>=11;
        Matcher hm=HOUR.matcher(q);
        if(hm.find()) {
            start=hour(hm.group(1));
            if(pm && start<12) start+=12;
            end=start+1;
            if(hm.find()){
                end=hour(hm.group(1));
                if(pm && end<12) end+=12;
            }
            require(start>=0 && start<end && end<=24,400,"请提供同一天内的有效时段");
        }
        String kind=q.contains("羽毛球")?"COURT":q.contains("会议室")?"ROOM":
                q.matches(".*(自习|座位|位置|图书馆).*")?"SEAT":null;
        Boolean window=q.contains("窗")?!q.matches(".*(不靠窗|不要靠窗|不用靠窗|窗边不限).*"):null;
        Boolean socket=q.contains("插座")?!q.matches(".*(不要插座|不用插座|不需要插座|插座不限).*"):null;
        return new Filters(date,start,end,null,kind,window,socket);
    }

    private static <T> T pick(T next,T old) {return next==null?old:next;}
    public static Filters merge(Filters old,Filters next) {
        boolean change=next.kind()!=null && !next.kind().equals(old.kind());
        boolean court="COURT".equals(pick(next.kind(),old.kind()));
        return new Filters(pick(next.date(),old.date()),pick(next.startHour(),old.startHour()),
                pick(next.endHour(),old.endHour()),pick(next.venueId(),change?null:old.venueId()),
                pick(next.kind(),old.kind()),court?null:pick(next.nearWindow(),old.nearWindow()),
                court?null:pick(next.hasSocket(),old.hasSocket()));
    }
}
