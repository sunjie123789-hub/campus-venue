package edu.campus.venue;

import edu.campus.venue.common.Api.User;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:export;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa","spring.datasource.password=",
        "spring.datasource.hikari.connection-init-sql=SELECT 1"})
@AutoConfigureMockMvc
class ExportTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    private final User admin=new User(1,"admin","ADMIN",1);

    @BeforeEach void seed() {
        assertTrue(db.getDataSource() instanceof com.zaxxer.hikari.HikariDataSource ds
                && ds.getJdbcUrl().startsWith("jdbc:h2:mem:export"));
        db.execute("DROP ALL OBJECTS");
        db.execute("CREATE TABLE sys_user(id BIGINT,username VARCHAR,role_code VARCHAR,enabled INT,session_version BIGINT)");
        db.execute("INSERT INTO sys_user VALUES(1,'admin','ADMIN',1,1),(2,'00123','STUDENT',1,1)");
        db.execute("CREATE TABLE admin_venue(admin_id BIGINT,venue_id BIGINT)");
        db.execute("INSERT INTO admin_venue VALUES(1,3)");
        db.execute("CREATE TABLE audit_log(actor_id BIGINT,venue_id BIGINT,action_code VARCHAR,object_type VARCHAR,object_id VARCHAR,outcome VARCHAR,trace_id VARCHAR)");
        db.execute("CREATE TABLE reservation(id BIGINT,student_id BIGINT,venue_id BIGINT,venue_name VARCHAR,resource_code VARCHAR,starts_at TIMESTAMP,status VARCHAR,created_at TIMESTAMP,reject_reason VARCHAR)");
        for(int i=0;i<14;i++){
            db.update("INSERT INTO reservation VALUES(?,2,?,?,'A01',?,?,CURRENT_TIMESTAMP,?)",
                    9007199254740993L+i,i==11?4:3,i==11?"未授权场馆":"自习室",
                    i==12?"2026-12-31 00:00:00":"2026-12-30 23:00:00",
                    i==13?"APPROVED":"REJECTED","=1+2 & <test>");
        }
    }

    @Test void exportAllPages() throws Exception {
        byte[] data=mvc.perform(get("/api/admin/export").sessionAttr("user",admin)
                .param("from","2026-12-30").param("to","2026-12-30").param("status","REJECTED"))
                .andExpect(status().isOk()).andExpect(header().string("Content-Disposition","attachment; filename=reservations.xlsx"))
                .andReturn().getResponse().getContentAsByteArray();
        String sheet=sheet(data);
        assertEquals(12,sheet.split("<row ").length-1);
        assertFalse(sheet.contains("未授权场馆"));
        assertTrue(sheet.contains("00123") && sheet.contains("9007199254740993"));
        assertTrue(sheet.contains("=1+2 &amp; &lt;test&gt;") && !sheet.contains("<f>"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM audit_log WHERE actor_id=1 AND venue_id=3 AND action_code='EXPORT'",Integer.class));
        if (Boolean.getBoolean("export.sample")) java.nio.file.Files.write(java.nio.file.Path.of("target/export-check.xlsx"),data);
    }

    @Test void rejectUnauthorizedRequests() throws Exception {
        mvc.perform(get("/api/admin/export")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/export").sessionAttr("user",new User(2,"00123","STUDENT",1))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/export").sessionAttr("user",admin).param("venueId","4")).andExpect(status().isForbidden());
        db.update("DELETE FROM admin_venue");
        mvc.perform(get("/api/admin/export").sessionAttr("user",admin)).andExpect(status().isForbidden());
    }

    @Test void rejectInvalidFilters() throws Exception {
        mvc.perform(get("/api/admin/export").sessionAttr("user",admin).param("status","UNKNOWN")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/export").sessionAttr("user",admin).param("from","2027-01-01").param("to","2026-01-01")).andExpect(status().isBadRequest());
    }

    @Test void emptyResultsHaveHeaders() throws Exception {
        var result=mvc.perform(get("/api/admin/export").sessionAttr("user",admin).param("venueId","3").param("status","PENDING"))
                .andExpect(status().isOk()).andReturn();
        assertEquals(1,sheet(result.getResponse().getContentAsByteArray()).split("<row ").length-1);
    }

    private String sheet(byte[] data) throws IOException {
        try(var zip=new ZipInputStream(new ByteArrayInputStream(data))){
            for(var entry=zip.getNextEntry();entry!=null;entry=zip.getNextEntry()){
                if(entry.getName().equals("xl/worksheets/sheet1.xml"))
                    return new String(zip.readAllBytes(),StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("缺少工作表");
    }
}
