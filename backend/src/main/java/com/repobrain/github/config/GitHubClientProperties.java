package com.repobrain.github.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "repobrain.github")
public record GitHubClientProperties(
        String token,
        Duration connectTimeout,
        Duration readTimeout) {

    public GitHubClientProperties {
        token = token == null ? "" : token.trim();
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(5) : readTimeout;
    }

    public boolean hasToken() {
        return !token.isBlank();
    }
}
