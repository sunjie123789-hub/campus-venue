package edu.campus.venue.common;

import jakarta.servlet.http.HttpSession;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Api {
    private Api() {}
    public record User(long id,String username,String role,long version) {
        public boolean admin(){return "ADMIN".equals(role);}
    }
    public static User user(HttpSession s){return (User)s.getAttribute("user");}
    public static void require(boolean ok,int status,String reason){
        if(!ok)throw new ResponseStatusException(HttpStatus.valueOf(status),reason);
    }
    public static String text(String s,int max){
        require(s!=null&&!s.isBlank()&&s.strip().length()<=max,400,"请检查必填内容和长度");
        return s.strip();
    }
    public static LocalDateTime now(){return LocalDateTime.now(ZoneId.of("Asia/Shanghai"));}
}
