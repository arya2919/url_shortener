package com.arya.shortener.api.config;import org.springframework.context.annotation.*;import org.springframework.data.redis.connection.*;import org.springframework.data.redis.core.*;
@Configuration public class RedisConfig {@Bean StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory){return new StringRedisTemplate(factory);}}
