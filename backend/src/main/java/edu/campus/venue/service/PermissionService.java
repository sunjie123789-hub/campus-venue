package edu.campus.venue.service;

import edu.campus.venue.common.Api.User;
import edu.campus.venue.mapper.AccessMapper;
import static edu.campus.venue.common.Api.require;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {
    private final AccessMapper mapper;
    public PermissionService(AccessMapper mapper) {
        this.mapper = mapper;
    }
    public void scope(User u, long venue) {
        require(u.admin()&&!mapper.venuePermission(u.id(), venue).isEmpty(),403,"无此场馆权限");
    }
    public void grant(User u, String capability) {
        require(u.admin()&&!mapper.permission(u.id(), capability).isEmpty(),403,"无此权限");
    }
}
