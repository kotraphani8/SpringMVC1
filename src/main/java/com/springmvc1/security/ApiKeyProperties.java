package com.springmvc1.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * API keys allowed to change orders, bound from {@code app.security.api-keys}.
 * Set them through the {@code ORDER_API_KEYS} environment variable (comma-separated);
 * with no keys configured, every write request is rejected.
 */
@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(List<String> apiKeys) {
    public ApiKeyProperties {
        apiKeys = apiKeys == null
                ? List.of()
                : apiKeys.stream().map(String::trim).filter(key -> !key.isEmpty()).toList();
    }
}
