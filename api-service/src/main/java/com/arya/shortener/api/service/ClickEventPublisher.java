package com.arya.shortener.api.service;

/** Transport boundary for click events; Redis Streams can be replaced without changing redirect logic. */
public interface ClickEventPublisher {
    void publish(String code, String referrer, String userAgent);
}
