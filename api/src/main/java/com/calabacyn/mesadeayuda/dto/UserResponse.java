package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.model.enums.Role;

public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(AppUser user) {
        return user == null ? null : new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
