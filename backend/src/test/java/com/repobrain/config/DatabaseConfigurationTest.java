package com.repobrain.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.flyway.autoconfigure.FlywayProperties;
import org.springframework.core.env.Environment;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.repobrain.repository.RepositoryJpaRepository;
import com.repobrain.repository.PullRequestJpaRepository;
import com.repobrain.repository.PullRequestChangedFileJpaRepository;
import com.repobrain.repository.PullRequestCommitJpaRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "DB_URL=jdbc:postgresql://localhost:5432/test_db",
        "DB_USERNAME=test-user",
        "DB_PASSWORD=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
})
class DatabaseConfigurationTest {

    @MockitoBean
    private RepositoryJpaRepository repositoryJpaRepository;

    @MockitoBean
    private PullRequestJpaRepository pullRequestJpaRepository;

    @MockitoBean
    private PullRequestChangedFileJpaRepository pullRequestChangedFileJpaRepository;

    @MockitoBean
    private PullRequestCommitJpaRepository pullRequestCommitJpaRepository;

    @Autowired
    private Environment environment;

    @Test
    void datasourcePropertiesResolveFromDatabaseEnvironmentVariables() {
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://localhost:5432/test_db");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("test-user");
        assertThat(environment.getProperty("spring.datasource.password")).isEmpty();
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(environment.getProperty("spring.flyway.locations")).isEqualTo("classpath:db/migration");
        FlywayProperties flywayProperties = Binder.get(environment)
                .bind("spring.flyway", Bindable.of(FlywayProperties.class))
                .orElseThrow(() -> new AssertionError("Flyway properties should bind from application configuration"));
        assertThat(flywayProperties.isEnabled()).isTrue();
        assertThat(flywayProperties.getLocations()).containsExactly("classpath:db/migration");
        assertThat(environment.getProperty("server.port")).isEqualTo("8081");
        assertThat(environment.getProperty("management.server.port")).isEqualTo("8082");
        assertThat(environment.getProperty("management.server.address")).isEqualTo("127.0.0.1");
        assertThat(environment.getProperty("management.endpoint.health.show-components")).isEqualTo("always");
        assertThat(environment.getProperty("management.endpoint.health.show-details")).isEqualTo("always");
        assertThat(environment.getProperty("spring.ai.openai.base-url"))
                .isEqualTo("https://api.groq.com/openai/v1");
        assertThat(environment.getProperty("spring.ai.openai.chat.model"))
                .isEqualTo("llama-3.3-70b-versatile");
        assertThat(environment.getProperty("spring.ai.openai.api-key")).isEmpty();
    }
}
