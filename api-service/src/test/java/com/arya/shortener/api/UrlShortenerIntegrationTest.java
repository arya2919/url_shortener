package com.arya.shortener.api;

import com.arya.shortener.worker.ClickConsumer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class UrlShortenerIntegrationTest {
    @Container static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("shortener").withUsername("app").withPassword("app");
    @Container static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("shortener.jwt.secret", () -> "integration-test-secret-at-least-32-bytes-long");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StringRedisTemplate redisTemplate;
    @Autowired JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;

    @Test void registerCreateRedirectStreamWorkerAndStats() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType("application/json")
                .content("{\"email\":\"integration@example.com\",\"password\":\"StrongPassword123!\"}"))
                .andExpect(status().isCreated());
        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("{\"email\":\"integration@example.com\",\"password\":\"StrongPassword123!\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode auth = json.readTree(login.getResponse().getContentAsString());
        String token = auth.get("token").asText();

        MvcResult created = mvc.perform(post("/api/v1/urls").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("{\"longUrl\":\"https://example.com/integration\",\"customAlias\":\"integration-link\"}"))
                .andExpect(status().isCreated()).andReturn();
        assertEquals("integration-link", json.readTree(created.getResponse().getContentAsString()).get("shortCode").asText());

        mvc.perform(get("/integration-link").header("User-Agent", "integration-test"))
                .andExpect(status().isFound()).andExpect(header().string("Location", "https://example.com/integration"));

        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (redisTemplate.opsForStream().size("clicks") == null || redisTemplate.opsForStream().size("clicks") == 0) {
            if (System.nanoTime() > deadline) throw new AssertionError("Click event was not published");
            Thread.sleep(25);
        }
        new ClickConsumer(redisTemplate, jdbc, transactionManager).consume();
        MvcResult stats = mvc.perform(get("/api/v1/urls/integration-link/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        assertEquals(1, json.readTree(stats.getResponse().getContentAsString()).get("totalClicks").asLong());
        assertEquals(1, jdbc.queryForObject("select count from click_stats where short_code = ?", Long.class, "integration-link"));
    }
}
