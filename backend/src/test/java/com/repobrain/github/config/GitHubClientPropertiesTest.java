package com.repobrain.github.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GitHubClientPropertiesTest {

    @Test
    void tokenIsOptionalAndTimeoutsHaveSafeDefaults() {
        GitHubClientProperties properties = new GitHubClientProperties(null, null, null);

        assertThat(properties.hasToken()).isFalse();
        assertThat(properties.token()).isEmpty();
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(3));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void configuredTokenIsTrimmedAndRecognized() {
        GitHubClientProperties properties = new GitHubClientProperties(" token-value ", null, null);

        assertThat(properties.hasToken()).isTrue();
        assertThat(properties.token()).isEqualTo("token-value");
    }
}
