package edu.campus.venue.interceptor;

import edu.campus.venue.common.Api;
import edu.campus.venue.mapper.AccessMapper;
import jakarta.servlet.http.*;
import java.util.Set;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.stereotype.Component;

@Component
public class AccessInterceptor implements HandlerInterceptor {
    private final AccessMapper mapper;

    public AccessInterceptor(AccessMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler){
        res.setHeader("Cache-Control","no-store");
        String p=req.getRequestURI();
        HttpSession s=req.getSession();
        if(!"GET".equals(req.getMethod())){
            String token=(String)s.getAttribute("csrf");
            Api.require(token!=null&&token.equals(req.getHeader("X-CSRF-TOKEN")),403,"请刷新页面后重试");
        }
        if(Set.of("/api/auth/login","/api/auth/csrf","/api/auth/register","/api/auth/reset").contains(p))return true;
        Api.User u=Api.user(s);
        if(u==null||mapper.validSession(u.id(), u.version(), u.role())!=1){
            s.invalidate();Api.require(false,401,"请重新登录");
        }
        if(p.startsWith("/api/admin/"))Api.require(u.admin(),403,"需要管理员权限");
        else if(!p.equals("/api/booking-policy")&&!p.equals("/api/me")&&!p.equals("/api/auth/logout")&&!p.equals("/api/me/password"))
            Api.require(!u.admin(),403,"请使用学生账号");
        return true;
    }
}
