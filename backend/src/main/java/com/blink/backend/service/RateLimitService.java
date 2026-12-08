package com.blink.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class RateLimitService
{
    private final Map<String, Window> requests = new HashMap<>();

    private static final int MAX_REQUESTS = 10;
    private static final long WINDOW_SECONDS = 60;

    public synchronized boolean allowRequest(String ip)
    {
        Instant now = Instant.now();

        Window window = requests.get(ip);

        if(window == null || now.isAfter(window.resetAt))
        {
            requests.put(ip, new Window(1, now.plusSeconds(WINDOW_SECONDS)));
            return true;
        }

        if(window.count >= MAX_REQUESTS)
        {
            return false;
        }

        window.count++;

        return true;
    }

    @Scheduled(fixedDelay = 600000)
    public synchronized void cleanup()
    {
        Instant now = Instant.now();

        requests.entrySet().removeIf(
            entry -> now.isAfter(entry.getValue().resetAt)
        );
    }

    private static class Window
    {
        int count;
        Instant resetAt;

        Window(int count, Instant resetAt)
        {
            this.count = count;
            this.resetAt = resetAt;
        }
    }
}