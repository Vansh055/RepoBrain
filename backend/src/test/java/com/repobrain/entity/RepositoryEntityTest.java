package com.repobrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryEntityTest {

    @Test
    void createsGithubRepositoryWithDerivedFullNameAndExternalIdentity() {
        Repository repository = Repository.create(
                987654321L,
                "ExampleOrg",
                "sample-repo",
                "A sample repository",
                "main",
                "https://github.com/ExampleOrg/sample-repo",
                RepositoryVisibility.PRIVATE,
                false);

        assertThat(repository.getId()).isNull();
        assertThat(repository.getProvider()).isEqualTo(RepositoryProvider.GITHUB);
        assertThat(repository.getHost()).isEqualTo("github.com");
        assertThat(repository.getExternalRepositoryId()).isEqualTo(987654321L);
        assertThat(repository.getFullName()).isEqualTo("ExampleOrg/sample-repo");
        assertThat(repository.getVisibility()).isEqualTo(RepositoryVisibility.PRIVATE);
        assertThat(repository.isArchived()).isFalse();
    }

    @Test
    void updatesMetadataWithoutChangingExternalIdentity() {
        Repository repository = Repository.create(
                987654321L, "ExampleOrg", "sample-repo", null, "main",
                "https://github.com/ExampleOrg/sample-repo", RepositoryVisibility.PRIVATE, false);

        repository.updateMetadata(
                "ExampleOrg", "renamed-repo", "Updated description", "trunk",
                "https://github.com/ExampleOrg/renamed-repo", RepositoryVisibility.PUBLIC, true);

        assertThat(repository.getExternalRepositoryId()).isEqualTo(987654321L);
        assertThat(repository.getFullName()).isEqualTo("ExampleOrg/renamed-repo");
        assertThat(repository.getDescription()).isEqualTo("Updated description");
        assertThat(repository.getDefaultBranch()).isEqualTo("trunk");
        assertThat(repository.getVisibility()).isEqualTo(RepositoryVisibility.PUBLIC);
        assertThat(repository.isArchived()).isTrue();
    }

    @Test
    void usesHibernateSupportedUuidGenerationAndNativeUuidColumn() throws Exception {
        Field id = Repository.class.getDeclaredField("id");
        assertThat(id.getAnnotation(Id.class)).isNotNull();
        assertThat(id.getAnnotation(GeneratedValue.class).strategy()).isEqualTo(GenerationType.UUID);
        assertThat(id.getAnnotation(Column.class).columnDefinition()).isEqualTo("uuid");
    }
}
