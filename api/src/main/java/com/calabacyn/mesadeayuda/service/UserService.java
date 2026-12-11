package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.UserResponse;
import com.calabacyn.mesadeayuda.model.enums.Role;
import com.calabacyn.mesadeayuda.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final AppUserRepository users;
    private final CurrentUserService currentUser;

    public UserService(AppUserRepository users, CurrentUserService currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        return UserResponse.from(currentUser.get());
    }

    @Transactional(readOnly = true)
    public List<UserResponse> agents() {
        return users.findByRoleOrderByNameAsc(Role.AGENT).stream().map(UserResponse::from).toList();
    }
}
