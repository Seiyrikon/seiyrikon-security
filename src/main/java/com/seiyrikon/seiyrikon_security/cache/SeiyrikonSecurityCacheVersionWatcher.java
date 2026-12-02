package com.seiyrikon.seiyrikon_security.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.List;

/**
 * Detects edits made DIRECTLY in the database (psql, pgAdmin, scripts, another service).
 * A trigger on user_role / role bumps a counter in seiyrikon_cache_version on every change;
 * this poller notices the counter moved and clears all role caches.
 *
 * Edits are noticed within one poll interval (default 5 seconds). The same mechanism also
 * keeps several running instances of an app in sync.
 */
@Slf4j
public class SeiyrikonSecurityCacheVersionWatcher {

    private final JdbcTemplate jdbcTemplate;
    private final SeiyrikonSecurityCacheInvalidator invalidator;

    private volatile Long lastSeenVersion;

    public SeiyrikonSecurityCacheVersionWatcher(JdbcTemplate jdbcTemplate,
                                                SeiyrikonSecurityCacheInvalidator invalidator) {
        this.jdbcTemplate = jdbcTemplate;
        this.invalidator = invalidator;
    }

    @Scheduled(fixedDelayString = "${seiyrikon-security.role-cache.poll-interval-ms:5000}")
    public void poll() {
        try {
            List<Long> rows = jdbcTemplate.queryForList(
                    "SELECT version FROM seiyrikon_cache_version WHERE name = 'roles'", Long.class);
            if (rows.isEmpty()) {
                return;
            }
            Long current = rows.get(0);
            if (lastSeenVersion != null && !lastSeenVersion.equals(current)) {
                invalidator.evictAll();
            }
            lastSeenVersion = current;
        } catch (DataAccessException e) {
            // Table/trigger not installed (e.g. non-PostgreSQL database): nothing to watch
            log.debug("Seiyrikon Security: cache version check skipped: {}", e.getMessage());
        }
    }
}