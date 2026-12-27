package com.repobrain.service;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.UpdateRepositoryRequest;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.exception.DuplicateRepositoryException;
import com.repobrain.exception.RepositoryNotFoundException;
import com.repobrain.repository.RepositoryJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RepositoryServiceTest {

    private RepositoryJpaRepository repository;
    private RepositoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(RepositoryJpaRepository.class);
        service = new RepositoryService(repository);
    }

    @Test
    void registersRepositoryAndReturnsDto() {
        CreateRepositoryRequest request = createRequest(1234L);
        when(repository.existsByProviderAndHostAndExternalRepositoryId(
                RepositoryProvider.GITHUB, Repository.GITHUB_HOST, 1234L)).thenReturn(false);
        when(repository.saveAndFlush(any(Repository.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.register(request);

        assertThat(result.provider()).isEqualTo(RepositoryProvider.GITHUB);
        assertThat(result.externalRepositoryId()).isEqualTo(1234L);
        assertThat(result.fullName()).isEqualTo("acme/widget");
        verify(repository).saveAndFlush(any(Repository.class));
    }

    @Test
    void rejectsDuplicateExternalRepositoryIdentity() {
        when(repository.existsByProviderAndHostAndExternalRepositoryId(
                RepositoryProvider.GITHUB, Repository.GITHUB_HOST, 1234L)).thenReturn(true);

        assertThatThrownBy(() -> service.register(createRequest(1234L)))
                .isInstanceOf(DuplicateRepositoryException.class);
        verify(repository, never()).saveAndFlush(any(Repository.class));
    }

    @Test
    void retrievesRepositoryByInternalUuid() throws Exception {
        UUID id = UUID.randomUUID();
        Repository stored = storedRepository(id);
        when(repository.findById(id)).thenReturn(Optional.of(stored));

        var result = service.get(id);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.fullName()).isEqualTo("acme/widget");
    }

    @Test
    void reportsMissingRepository() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(RepositoryNotFoundException.class);
    }

    @Test
    void listsRepositoriesAsResponseDtos() throws Exception {
        Repository stored = storedRepository(UUID.randomUUID());
        when(repository.findAll(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(stored), PageRequest.of(0, 20), 1));

        var result = service.list(PageRequest.of(0, 20));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).singleElement().satisfies(dto -> {
            assertThat(dto.fullName()).isEqualTo("acme/widget");
            assertThat(dto.id()).isNotNull();
        });
    }

    @Test
    void updatesMetadataWithoutChangingExternalIdentity() throws Exception {
        UUID id = UUID.randomUUID();
        Repository stored = storedRepository(id);
        when(repository.findById(id)).thenReturn(Optional.of(stored));
        when(repository.save(stored)).thenReturn(stored);
        UpdateRepositoryRequest request = new UpdateRepositoryRequest(
                "acme", "new-widget", "updated", "trunk",
                "https://github.com/acme/new-widget", RepositoryVisibility.PUBLIC, true);

        var result = service.update(id, request);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.externalRepositoryId()).isEqualTo(1234L);
        assertThat(result.fullName()).isEqualTo("acme/new-widget");
        assertThat(result.archived()).isTrue();
    }

    @Test
    void deletesExistingRepository() throws Exception {
        UUID id = UUID.randomUUID();
        Repository stored = storedRepository(id);
        when(repository.findById(id)).thenReturn(Optional.of(stored));

        service.delete(id);

        verify(repository).delete(stored);
    }

    @Test
    void rejectsPageSizesAboveTheConfiguredLimit() {
        assertThatThrownBy(() -> service.list(PageRequest.of(0, 101)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("100");
    }

    private static CreateRepositoryRequest createRequest(long externalId) {
        return new CreateRepositoryRequest(externalId, "acme", "widget", "description", "main",
                "https://github.com/acme/widget", RepositoryVisibility.PRIVATE, false);
    }

    private static Repository storedRepository(UUID id) throws Exception {
        Repository repository = Repository.create(1234L, "acme", "widget", "description", "main",
                "https://github.com/acme/widget", RepositoryVisibility.PRIVATE, false);
        setField(repository, "id", id);
        setField(repository, "createdAt", Instant.parse("2026-01-01T00:00:00Z"));
        setField(repository, "updatedAt", Instant.parse("2026-01-01T00:00:00Z"));
        return repository;
    }

    private static void setField(Repository repository, String name, Object value) throws Exception {
        Field field = Repository.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(repository, value);
    }
}
