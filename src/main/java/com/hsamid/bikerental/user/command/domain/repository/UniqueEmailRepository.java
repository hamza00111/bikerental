package com.hsamid.bikerental.user.command.domain.repository;

public interface UniqueEmailRepository {

    boolean existsByEmail(String email);

    void save(UserEmail userEmail);

    void deleteAll();
}
