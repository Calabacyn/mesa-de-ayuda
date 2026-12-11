package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.LoginRequest;
import com.calabacyn.mesadeayuda.dto.LoginResponse;
import com.calabacyn.mesadeayuda.dto.UserResponse;
import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.repository.AppUserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciales inválidas"));
        return new LoginResponse(tokenService.issue(user), UserResponse.from(user));
    }
}
