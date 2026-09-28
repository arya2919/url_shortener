package com.arya.shortener.api.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheServiceTest {
    @SuppressWarnings("unchecked")
    @Test void distinguishesHitMissAndNegativeHit() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        CacheService cache = new CacheService(redis);
        when(values.get("url:hit")).thenReturn("https://example.com");
        when(values.get("url:negative")).thenReturn("!404!");
        assertEquals(CacheService.State.HIT, cache.get("hit").state());
        assertEquals(CacheService.State.MISS, cache.get("miss").state());
        assertEquals(CacheService.State.NEGATIVE, cache.get("negative").state());
    }

    @SuppressWarnings("unchecked")
    @Test void boundsTtlAtOneDayAndExpiration() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        CacheService cache = new CacheService(redis);
        cache.put("long-lived", "https://example.com", null);
        verify(values).set("url:long-lived", "https://example.com", 86400, TimeUnit.SECONDS);
        cache.put("short-lived", "https://example.com", Instant.now().plusSeconds(120));
        verify(values).set(eq("url:short-lived"), eq("https://example.com"), longThat(v -> v > 0 && v <= 120), eq(TimeUnit.SECONDS));
    }

    @Test void reportsRedisFailureAsUnavailable() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.opsForValue()).thenThrow(new IllegalStateException("redis down"));
        assertEquals(CacheService.State.UNAVAILABLE, new CacheService(redis).get("x").state());
    }
}
