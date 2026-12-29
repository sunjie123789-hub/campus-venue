package edu.campus.venue.service;

import edu.campus.venue.assistant.*;
import edu.campus.venue.dto.RuleQuestion;
import edu.campus.venue.vo.*;
import edu.campus.venue.vo.AssistantTurn.Candidate;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.*;
import static org.junit.jupiter.api.Assertions.*;

class IntelligenceTest {
    private DeepSeekParser fake(String reply) {
        return new DeepSeekParser(new ObjectMapper(),"","") {
            @Override public JsonNode complete(String system,String input) {
                return reply==null?null:new ObjectMapper().createObjectNode().put("decision",reply);
            }
        };
    }

    @Test void moderationFallbackAndBlock() {
        assertEquals("MANUAL",new PurposeReviewService(fake(null),true).review("自习"));
        assertEquals("MANUAL",new PurposeReviewService(fake("UNKNOWN"),true).review("讨论"));
        assertEquals("MANUAL",new PurposeReviewService(fake("PASS"),false).review("学习"));
        assertEquals("PASS",new PurposeReviewService(fake("PASS"),true).review("复习数学"));
        assertThrows(ResponseStatusException.class,()->new PurposeReviewService(fake("BLOCK"),true).review("测试"));
        assertThrows(ResponseStatusException.class,()->new PurposeReviewService(fake(null),false).review("组织赌博"));
        assertEquals("MANUAL",new PurposeReviewService(fake("BLOCK"),true).review("预防组织赌博宣传"));
    }

    @Test void redactsCommonIdentifiers() {
        String safe=PurposeReviewService.redact("联系人：张三，电话 13812345678，邮箱 first@test.cn");
        for(String item:List.of("张三","13812345678","first@test.cn")) assertFalse(safe.contains(item));
    }

    private Candidate slot(int hour) {
        var start=OffsetDateTime.parse("2027-01-01T00:00:00+08:00").plusHours(hour);
        return new Candidate(""+hour,"自习室","A"+hour,start,start.plusHours(1),"空闲");
    }

    @Test void rankingUsesHistoryAndCapsThree() {
        var ranker=new PreferenceRanker(List.of(new PreferenceRanker.Visit("2",16,true,false)));
        for(int i=12;i<=16;i++)ranker.add(slot(i),i==16?"2":"1",false,false);
        assertEquals(3,ranker.best().size());
        assertEquals("16",ranker.best().get(0).slotId());
        assertTrue(ranker.best().get(0).reason().contains("此馆获批1次"));
    }

    @Test void noHistorySortsByTime() {
        var ranker=new PreferenceRanker(List.of());
        ranker.add(slot(17),"2",true,true);
        ranker.add(slot(9),"1",false,false);
        assertEquals("9",ranker.best().get(0).slotId());
    }

    @Test void rulesUseCurrentConfiguration() throws Exception {
        var service=new RuleAnswerService(null,fake(null));
        var policy=new PolicyVO("25",9,4,2,45);
        var answer=service.answer(new RuleQuestion("如何取消？",true),policy);
        assertTrue(answer.answer().contains("45分钟"));
        assertFalse(answer.generated());
        assertEquals("25",answer.version());
        assertTrue(service.answer(new RuleQuestion("食堂菜单",false),policy).sources().isEmpty());
        assertTrue(service.answer(new RuleQuestion("每天能约几小时",false),policy).answer().contains("4小时"));
    }
}
