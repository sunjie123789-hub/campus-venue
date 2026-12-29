package edu.campus.venue;

import edu.campus.venue.mapper.BookingMapper;
import edu.campus.venue.service.BookingService;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.flyway.enabled=false")
@AutoConfigureMockMvc
class LayerTest {
    @Autowired MockMvc mvc;
    @Autowired SqlSessionFactory factory;
    @Autowired BookingService booking;

    @Test void protectedEndpointsRequireSessionAndCsrf() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("HTTP_401"));
        mvc.perform(post("/api/reservations")).andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test void everyMapperMethodHasSql() {
        var config = factory.getConfiguration();
        for (var mapper : config.getMapperRegistry().getMappers()) {
            for (var method : mapper.getDeclaredMethods()) {
                if (!java.lang.reflect.Modifier.isAbstract(method.getModifiers())) continue;
                String id = mapper.getName() + "." + method.getName();
                assertTrue(config.hasStatement(id), id);
            }
        }
        assertTrue(AopUtils.isAopProxy(booking));
    }

    @Test void bookingCountAndListUseTheSameScope() {
        for (String operation : new String[]{"count", "page"}) {
            var statement = factory.getConfiguration().getMappedStatement(
                    BookingMapper.class.getName() + "." + operation);
            String student = statement.getBoundSql(Map.of("admin", false)).getSql();
            String admin = statement.getBoundSql(Map.of("admin", true)).getSql();
            assertTrue(student.contains("r.student_id=?"));
            assertFalse(student.contains("admin_venue"));
            assertTrue(admin.contains("admin_venue"));
        }
    }
}
