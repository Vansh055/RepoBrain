package com.repobrain.controller;

import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.repository.RepositoryJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "DB_URL=jdbc:postgresql://localhost:5432/test_db",
        "DB_USERNAME=test-user",
        "DB_PASSWORD=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
})
class RepositoryApiIntegrationTest {

    @Autowired
    private WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryJpaRepository repository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    void applicationRoutesAndAdviceReturnValidationErrors() throws Exception {
        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":-1,"owner":"","name":"",
                                "repositoryUrl":"ftp://invalid","visibility":null,"archived":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.owner").exists());
    }

    @Test
    void applicationServicePreventsDuplicateExternalRepository() throws Exception {
        when(repository.existsByProviderAndHostAndExternalRepositoryId(
                RepositoryProvider.GITHUB, Repository.GITHUB_HOST, 42L)).thenReturn(true);

        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":42,"owner":"acme","name":"widget",
                                "repositoryUrl":"https://github.com/acme/widget","visibility":"PRIVATE",
                                "archived":false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void applicationMapsUnknownRepositoryToNotFound() throws Exception {
        when(repository.findById(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/repositories/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }
}
