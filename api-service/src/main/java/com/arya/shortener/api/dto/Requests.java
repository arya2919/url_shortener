package com.arya.shortener.api.dto;
import jakarta.validation.constraints.*;import java.time.Instant;
public final class Requests {private Requests(){}public record RegisterRequest(@Email @NotBlank String email,@NotBlank @Size(min=12,max=72) String password){}public record LoginRequest(@Email @NotBlank String email,@NotBlank String password){}public record CreateUrlRequest(@NotBlank @Size(max=2048) String longUrl,@Size(min=3,max=32) String customAlias,Instant expiresAt){}}
