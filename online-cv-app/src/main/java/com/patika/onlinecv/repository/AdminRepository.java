package com.patika.onlinecv.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.patika.onlinecv.domain.Admin;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByUsernameIgnoreCase(String username);

    Optional<Admin> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Admin> findFirstByOrderByIdAsc();
}
