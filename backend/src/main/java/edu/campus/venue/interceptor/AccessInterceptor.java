package edu.campus.venue.interceptor;

import edu.campus.venue.common.Api;
import edu.campus.venue.mapper.AccessMapper;
import jakarta.servlet.http.*;
import java.util.Set;
import edu.campus.venue.service.RequestLimiter;
import edu.campus.venue.service.RequestLimiter.Group;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.stereotype.Component;

@Component
public class AccessInterceptor implements HandlerInterceptor {
    private final AccessMapper mapper;

    private final RequestLimiter limiter;

    public AccessInterceptor(AccessMapper mapper, RequestLimiter limiter) {
        this.limiter = limiter;
        this.mapper = mapper;
    }

    private void limit(HttpServletResponse response, Group group, String identity) {
        long wait=limiter.retrySeconds(group,identity);
        if(wait>0) {
            response.setHeader("Retry-After",Long.toString(wait));
            Api.require(false,429,"操作过于频繁，请在 "+wait+" 秒后重试");
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler){
        res.setHeader("Cache-Control","no-store");
        String p=String.valueOf(req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        HttpSession s=req.getSession();
        if(!"GET".equals(req.getMethod())){
            String token=(String)s.getAttribute("csrf");
            Api.require(token!=null&&token.equals(req.getHeader("X-CSRF-TOKEN")),403,"请刷新页面后重试");
        }
        if(p.equals("/api/auth/login")) limit(res,Group.LOGIN,req.getRemoteAddr());
        if(Set.of("/api/auth/login","/api/auth/csrf","/api/auth/register","/api/auth/reset").contains(p))return true;
        Api.User u=Api.user(s);
        if(u==null||mapper.validSession(u.id(), u.version(), u.role())!=1){
            s.invalidate();Api.require(false,401,"请重新登录");
        }
        if(p.startsWith("/api/admin/"))Api.require(u.admin(),403,"需要管理员权限");
        else if(!p.equals("/api/booking-policy")&&!p.equals("/api/me")&&!p.equals("/api/auth/logout")&&!p.equals("/api/me/password"))
            Api.require(!u.admin(),403,"请使用学生账号");
        String identity=Long.toString(u.id());
        if(p.equals("/api/admin/export")) limit(res,Group.EXPORT,identity);
        else if(("POST".equals(req.getMethod()) && p.equals("/api/reservations"))
                || p.equals("/api/assistant/drafts/{id}/confirm")) limit(res,Group.BOOKING,identity);
        else if(p.startsWith("/api/assistant/") && !"DELETE".equals(req.getMethod()))
            limit(res,Group.ASSISTANT,identity);
        return true;
    }
}
