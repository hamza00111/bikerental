package com.hsamid.bikerental.user.command.infrastructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UniqueEmailJpaRepository extends JpaRepository<UserEmailEntity, String> {

    boolean existsByEmail(String email);
}
