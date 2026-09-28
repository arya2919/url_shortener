package com.arya.shortener.api.service;

import com.arya.shortener.api.dto.Requests;
import com.arya.shortener.api.entity.Url;
import com.arya.shortener.api.entity.User;
import com.arya.shortener.api.exception.ApiExceptions;
import com.arya.shortener.api.repository.ClickStatsRepository;
import com.arya.shortener.api.repository.UrlRepository;
import com.arya.shortener.api.repository.UserRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UrlServiceTest {
    UrlRepository urls; UserRepository users; CacheService cache; UrlService service; User user;
    @BeforeEach void setup() {
        urls=mock(UrlRepository.class); users=mock(UserRepository.class); cache=mock(CacheService.class);
        user=mock(User.class); when(user.getId()).thenReturn(5L);
        when(users.findById(5L)).thenReturn(Optional.of(user));
        service=new UrlService(urls,users,mock(ClickStatsRepository.class),mock(JdbcTemplate.class),cache,new SimpleMeterRegistry(),"http://localhost:8080");
    }
    @Test void createsCustomAliasAndWarmsCache() {
        when(urls.existsByShortCode("my-link")).thenReturn(false);
        when(urls.saveAndFlush(any(Url.class))).thenAnswer(invocation->invocation.getArgument(0));
        var response=service.create(5L,new Requests.CreateUrlRequest("https://example.com/path","my-link",null));
        assertEquals("my-link",response.shortCode());
        assertEquals("http://localhost:8080/my-link",response.shortUrl());
        verify(cache).put("my-link","https://example.com/path",null);
    }
    @Test void rejectsDuplicateAliasInvalidUrlAndPastExpiration() {
        when(urls.existsByShortCode("my-link")).thenReturn(true);
        assertThrows(ApiExceptions.Conflict.class,()->service.create(5L,new Requests.CreateUrlRequest("https://example.com","my-link",null)));
        assertThrows(IllegalArgumentException.class,()->service.create(5L,new Requests.CreateUrlRequest("javascript:alert(1)",null,null)));
        assertThrows(IllegalArgumentException.class,()->service.create(5L,new Requests.CreateUrlRequest("https://example.com",null,Instant.now().minusSeconds(1))));
    }
    @Test void deleteRequiresOwnershipAndSoftDeactivates() {
        when(urls.findByShortCodeAndUserId("mine",5L)).thenReturn(Optional.empty());
        assertThrows(ApiExceptions.NotFound.class,()->service.delete(5L,"mine"));
        Url row=mock(Url.class); when(urls.findByShortCodeAndUserId("mine",5L)).thenReturn(Optional.of(row));
        assertDoesNotThrow(()->service.delete(5L,"mine"));
        verify(row).deactivate(); verify(cache).evict("mine");
    }
}
