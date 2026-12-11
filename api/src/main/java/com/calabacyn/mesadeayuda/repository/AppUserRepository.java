package com.calabacyn.mesadeayuda.repository;

import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    List<AppUser> findByRoleOrderByNameAsc(Role role);
}
