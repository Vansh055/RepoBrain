package com.repobrain.repository;

import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositoryJpaRepository extends JpaRepository<Repository, UUID> {

    Optional<Repository> findByProviderAndHostAndExternalRepositoryId(
            RepositoryProvider provider, String host, Long externalRepositoryId);

    List<Repository> findAllByFullNameIgnoreCase(String fullName);

    boolean existsByProviderAndHostAndExternalRepositoryId(
            RepositoryProvider provider, String host, Long externalRepositoryId);
}
