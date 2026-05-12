package com.heraim.urlshortener;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

@RestController
public class UrlController {
    private final UrlShorteningService urlShorteningService;
    private final String baseUrl;

    public UrlController(UrlShorteningService urlShorteningService, @Value("${app.base-url}") String baseUrl) {
        this.urlShorteningService = urlShorteningService;
        this.baseUrl = baseUrl;
    }

    @PostMapping("/shorten")
    public ResponseEntity<?> shortenUrl(@RequestBody ShortenRequest request) {
        if(request.url() == null || request.url().isBlank())
        {
            return ResponseEntity.badRequest().body("URL is required");
        }
        String shortCode = urlShorteningService.shorten(request.url());
        String shortenedUrl = baseUrl + "/" + shortCode;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("shortCode", shortCode, "shortenedUrl", shortenedUrl, "originalUrl", request.url(), "message", "URL shortened successfully"));
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        String originalUrl = urlShorteningService.resolveUrl(shortCode);
        if (originalUrl == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(originalUrl))
                .build();
    }

    @GetMapping("/api/stats/{shortCode}")
    public ResponseEntity<?> getStats(@PathVariable String shortCode) {
        // Fetch all fields from the Redis hash for this short code
        Map<Object, Object> stats = urlShorteningService.getStats(shortCode);
        if (stats == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(stats);
    }
}
