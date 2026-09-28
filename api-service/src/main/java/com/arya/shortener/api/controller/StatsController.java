package com.arya.shortener.api.controller;
import com.arya.shortener.api.dto.Responses;
import com.arya.shortener.api.service.UrlService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/urls/{code}/stats")
public class StatsController {
    private final UrlService urls;
    public StatsController(UrlService urls) { this.urls = urls; }
    @GetMapping public Responses.StatsResponse stats(Authentication auth, @PathVariable String code) {
        return urls.stats(((Number) auth.getDetails()).longValue(), code);
    }
}
