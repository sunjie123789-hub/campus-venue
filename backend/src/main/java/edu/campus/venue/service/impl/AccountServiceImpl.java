package edu.campus.venue.service.impl;

import java.util.*;
import java.time.*;
import edu.campus.venue.dto.*;
import edu.campus.venue.vo.*;
import edu.campus.venue.common.Api.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.venue.common.Api.*;
import edu.campus.venue.service.*;
import edu.campus.venue.mapper.AccountMapper;

@Service
public class AccountServiceImpl implements AccountService {
    private final AccountMapper mapper;
    private final PermissionService permissions;

    public AccountServiceImpl(AccountMapper mapper, PermissionService permissions) {
        this.mapper = mapper;
        this.permissions = permissions;
    }
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public User authenticate(AccountLoginDTO f) {
        var rows = mapper.findLogin(text(f.username(),32));
        require(!rows.isEmpty()&&f.password()!=null&&encoder.matches(f.password(), rows.get(0).passwordHash()),401,"账号或密码错误，或账号已停用");
        var r = rows.get(0);
        return new User(r.id(), r.username(), r.roleCode(), r.sessionVersion());
    }

    @Override
    public Map<String, Object> me(User principal) {
        var u = principal;
        var p = mapper.profile(u.id());
        p.put("grants", mapper.capabilities(u.id()));
        p.put("venueIds", mapper.venueIds(u.id()));
        return p;
    }

    @Override
    public List<Map<String, Object>> students(User principal) {
        permissions.grant(principal,"STUDENT_MANAGE");
        return mapper.students();
    }

    @Override
    public AccountStudentDTO add(AccountStudentDTO f, User principal) {
        permissions.grant(principal,"STUDENT_MANAGE");
        mapper.addStudent(text(f.studentNo(),32), text(f.fullName(),60), text(f.college(),100), text(f.className(),100));
        return f;
    }

    @Override
    public Ack enable(String no, AccountFlagDTO f, User principal) {
        permissions.grant(principal,"STUDENT_MANAGE");
        require(mapper.setEnabled(f.enabled(), no)>0,404,"未找到账号");
        return new Ack(true);
    }

    @Override
    @Transactional
    public ActivationCodeVO issue(String no, User principal) {
        permissions.grant(principal,"STUDENT_MANAGE");
        require(!mapper.lockStudent(no).isEmpty(),409,"学生未录入或已激活");
        String code = UUID.randomUUID().toString();
        mapper.issueCode(no, code, principal.id());
        return new ActivationCodeVO(code, now().plusDays(1));
    }

    @Override
    @Transactional
    public Ack register(AccountActivationDTO f) {
        require(f.username()!=null&&f.username().matches("[a-zA-Z0-9_]{4,32}")&&f.password()!=null&&f.password().length()>=8&&f.password().length()<=64&&f.password().getBytes(StandardCharsets.UTF_8).length<=72,400,"账号限4–32位字母数字下划线，密码8–64位且不超过72字节");
        require(!mapper.lockUnlinkedStudent(f.studentNo()).isEmpty(),409,"无法激活");
        require(mapper.consumeCode(f.studentNo(), f.code())==1,400,"激活码无效或已过期");
        mapper.addUser(f.username(), encoder.encode(f.password()));
        long id = mapper.lastUserId();
        mapper.linkStudent(id, f.studentNo());
        mapper.addGuard(id);
        return new Ack(true);
    }
}
