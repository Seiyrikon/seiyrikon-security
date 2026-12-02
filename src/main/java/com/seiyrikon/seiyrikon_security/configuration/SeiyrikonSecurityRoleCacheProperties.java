package com.seiyrikon.seiyrikon_security.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "seiyrikon-security.role-cache")
@Data
public class SeiyrikonSecurityRoleCacheProperties {

    // Set to false to always read roles from the database
    private boolean enabled = true;

    // How long a user's roles stay cached after they were loaded (e.g. 5m, 30s)
    private Duration ttl = Duration.ofMinutes(5);

    private long maxSize = 10_000;

    // PostgreSQL only: install triggers on user_role / role so edits made directly in the
    // database are detected (poll interval: seiyrikon-security.role-cache.poll-interval-ms, default 5000)
    private boolean installDbTrigger = true;
}