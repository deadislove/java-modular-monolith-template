package com.davidskyspace.modularmonolith.modules.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Direct Spring Data JPA interface — no domain port/adapter abstraction,
 * the deliberate simplification of this template.
 */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);
}
