package com.calabacyn.mesadeayuda.controller;

import com.calabacyn.mesadeayuda.dto.UserResponse;
import com.calabacyn.mesadeayuda.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse me() {
        return userService.me();
    }

    @GetMapping("/agents")
    @PreAuthorize("hasRole('AGENT')")
    public List<UserResponse> agents() {
        return userService.agents();
    }
}
