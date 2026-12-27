package com.repobrain.dto;

import com.repobrain.entity.RepositoryVisibility;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryRequestValidationTest {

    private static Validator validator;
    private static ValidatorFactory validatorFactory;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void rejectsInvalidRepositoryIdentityAndUrl() {
        CreateRepositoryRequest request = new CreateRepositoryRequest(
                0L, " ", " ", null, null, "ftp://invalid", null, false);

        assertThat(validator.validate(request)).hasSizeGreaterThanOrEqualTo(5);
    }

    @Test
    void acceptsValidRepositoryRegistration() {
        CreateRepositoryRequest request = new CreateRepositoryRequest(
                42L, "acme", "widget", null, "main", "https://github.com/acme/widget",
                RepositoryVisibility.PRIVATE, false);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void defaultsOmittedArchivedFlagToFalseForRegistration() {
        CreateRepositoryRequest request = new CreateRepositoryRequest(
                42L, "acme", "widget", null, null, "https://github.com/acme/widget",
                RepositoryVisibility.PRIVATE, null);

        assertThat(request.archived()).isFalse();
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void doesNotAcceptInternalOrExternalIdInUpdateDto() {
        UpdateRepositoryRequest request = new UpdateRepositoryRequest(
                "acme", "widget", null, "main", "https://github.com/acme/widget",
                RepositoryVisibility.PUBLIC, false);

        assertThat(validator.validate(request)).isEmpty();
        assertThat(UpdateRepositoryRequest.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("id", "externalRepositoryId", "createdAt", "updatedAt");
    }
}
