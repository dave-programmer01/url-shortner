package com.heraim.urlshortener;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Service
public class UrlShorteningService {

    private static final String ID_COUNTER_KEY = "url:id:counter";
    private static final String URL_PREFIX = "url:";

    private final StringRedisTemplate redisTemplate;
    private final Base62Encoder base62Encoder;
    private final long defaultTtlHours;

    public UrlShorteningService(StringRedisTemplate stringRedisTemplate, Base62Encoder base62Encoder,
                                @Value("${app.default-ttl-hours}") long defaultTtlHours) {
        this.redisTemplate = stringRedisTemplate;
        this.base62Encoder = base62Encoder;
        this.defaultTtlHours = defaultTtlHours;
    }

    public String shorten(String originalUrl) {
        Long id = redisTemplate.opsForValue().increment(ID_COUNTER_KEY);
        String shortCode = base62Encoder.encode(id);
        saveUrlMapping(shortCode, originalUrl);
        return shortCode;
    }
    // Look up the original URL and track the click
    public String resolveUrl(String shortCode) {
        String key = URL_PREFIX + shortCode;
        String originalUrl = (String) redisTemplate.opsForHash().get(key, "originalUrl");
        if (originalUrl != null) {
            // Atomically increment the click counter
            redisTemplate.opsForHash().increment(key, "clicks", 1);
        }
        return originalUrl;
    }

    // Return all stored metadata for a short code
    public Map<Object, Object> getStats(String shortCode) {
        String key = URL_PREFIX + shortCode;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        if (entries.isEmpty()) {
            return null;
        }
        return entries;
    }

    // Persist the URL mapping as a Redis hash with TTL
    private void saveUrlMapping(String shortCode, String originalUrl) {
        String key = URL_PREFIX + shortCode;
        redisTemplate.opsForHash().put(key, "originalUrl", originalUrl);
        redisTemplate.opsForHash().put(key, "shortCode", shortCode);
        redisTemplate.opsForHash().put(key, "createdAt", Instant.now().toString());
        redisTemplate.opsForHash().put(key, "clicks", "0");
        // Auto-expire the key after the configured TTL
        redisTemplate.expire(key, Duration.ofHours(defaultTtlHours));
    }

}
