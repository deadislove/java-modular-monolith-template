package com.davidskyspace.modularmonolith.modules.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Plain Spring Data JPA repository — no port/adapter interface in front of it.
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);
}
