package com.hsamid.bikerental.user.command.infrastructure.repository;

import com.hsamid.bikerental.user.command.domain.repository.UniqueEmailRepository;
import com.hsamid.bikerental.user.command.domain.repository.UserEmail;
import org.springframework.stereotype.Repository;

@Repository
public class UniqueEmailJpaRepositoryAdapter implements UniqueEmailRepository {

    private final UniqueEmailJpaRepository uniqueEmailJpaRepository;

    public UniqueEmailJpaRepositoryAdapter(UniqueEmailJpaRepository uniqueEmailJpaRepository) {
        this.uniqueEmailJpaRepository = uniqueEmailJpaRepository;
    }

    @Override
    public boolean existsByEmail(String email) {
        return uniqueEmailJpaRepository.existsByEmail(email);
    }

    @Override
    public void save(UserEmail userEmail) {
        uniqueEmailJpaRepository.save(UserEmailEntity.toEntity(userEmail));
    }

    @Override
    public void deleteAll() {
        this.uniqueEmailJpaRepository.deleteAll();
    }
}
