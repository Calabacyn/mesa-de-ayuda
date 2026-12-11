package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.exception.NotFoundException;
import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.repository.AppUserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/** Resuelve el usuario autenticado a partir del JWT de la petición. */
@Service
public class CurrentUserService {

    private final AppUserRepository users;

    public CurrentUserService(AppUserRepository users) {
        this.users = users;
    }

    public AppUser get() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long id = Long.valueOf(jwt.getSubject());
        return users.findById(id).orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }
}
