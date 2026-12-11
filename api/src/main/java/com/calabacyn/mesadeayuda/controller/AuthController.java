package com.calabacyn.mesadeayuda.controller;

import com.calabacyn.mesadeayuda.dto.LoginRequest;
import com.calabacyn.mesadeayuda.dto.LoginResponse;
import com.calabacyn.mesadeayuda.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
