package edu.campus.venue.controller;

import java.util.*;
import java.time.*;
import jakarta.servlet.http.*;
import static edu.campus.venue.common.Api.user;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.web.bind.annotation.*;
import edu.campus.venue.service.AccountService;

@RestController
@RequestMapping("/api")
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping("/auth/csrf")
    public Map<String, Object> csrf(HttpSession s) {
        if (s.getAttribute("csrf") == null) s.setAttribute("csrf", UUID.randomUUID().toString());
        return Map.of("token", s.getAttribute("csrf"));
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody AccountLoginDTO f, HttpServletRequest req) {
        User principal = service.authenticate(f);
        req.getSession().invalidate();
        req.getSession(true).setAttribute("user", principal);
        return service.me(principal);
    }

    @PostMapping("/auth/logout")
    public Ack logout(HttpSession s) {
        s.invalidate();
        return new Ack(true);
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpSession s) {
        return service.me(user(s));
    }

    @GetMapping("/admin/students")
    public List<Map<String, Object>> students(HttpSession s) {
        return service.students(user(s));
    }

    @PostMapping("/admin/students")
    public AccountStudentDTO add(@RequestBody AccountStudentDTO f, HttpSession s) {
        return service.add(f, user(s));
    }

    @PutMapping("/admin/students/{no}/enabled")
    public Ack enable(@PathVariable String no, @RequestBody AccountFlagDTO f, HttpSession s) {
        return service.enable(no, f, user(s));
    }

    @PostMapping("/admin/students/{no}/activation-code")
    public ActivationCodeVO issue(@PathVariable String no, HttpSession s) {
        return service.issue(no, user(s));
    }

    @PostMapping("/auth/register")
    public Ack register(@RequestBody AccountActivationDTO f) {
        return service.register(f);
    }
}
