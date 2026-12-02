package com.seiyrikon.seiyrikon_security.cache;

import com.seiyrikon.seiyrikon_security.configuration.SeiyrikonSecurityRoleCacheProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Installs the version table, trigger function and triggers used by the version watcher.
 * PostgreSQL only. Needs a database user allowed to CREATE FUNCTION / TRIGGER.
 * In production you can run the same SQL from a migration and set
 * seiyrikon-security.role-cache.install-db-trigger=false
 *
 * Runs after startup, so the user_role and role tables already exist (created by Hibernate).
 * Table names are unqualified: they resolve through the schema set on your JDBC URL (currentSchema).
 */
@Slf4j
public class SeiyrikonSecurityCacheTriggerInstaller implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final SeiyrikonSecurityRoleCacheProperties properties;

    public SeiyrikonSecurityCacheTriggerInstaller(JdbcTemplate jdbcTemplate,
                                                  SeiyrikonSecurityRoleCacheProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled() || !properties.isInstallDbTrigger()) {
            return;
        }

        String product = jdbcTemplate.execute(
                (ConnectionCallback<String>) connection -> connection.getMetaData().getDatabaseProductName());
        if (product == null || !product.toLowerCase().contains("postgres")) {
            log.warn("Seiyrikon Security: direct-edit detection is only available on PostgreSQL ({}). "
                    + "Role caches will refresh when they expire.", product);
            return;
        }

        try {
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS seiyrikon_cache_version (
                        name    VARCHAR(50) PRIMARY KEY,
                        version BIGINT NOT NULL
                    )""");

            jdbcTemplate.execute("""
                    INSERT INTO seiyrikon_cache_version (name, version) VALUES ('roles', 0)
                    ON CONFLICT (name) DO NOTHING""");

            jdbcTemplate.execute("""
                    CREATE OR REPLACE FUNCTION seiyrikon_bump_roles_version() RETURNS trigger
                    SET search_path FROM CURRENT AS $$
                    BEGIN
                        UPDATE seiyrikon_cache_version SET version = version + 1 WHERE name = 'roles';
                        RETURN NULL;
                    END;
                    $$ LANGUAGE plpgsql""");

            for (String table : new String[]{"user_role", "role"}) {
                jdbcTemplate.execute("DROP TRIGGER IF EXISTS trg_seiyrikon_" + table + "_version ON " + table);
                jdbcTemplate.execute("CREATE TRIGGER trg_seiyrikon_" + table + "_version "
                        + "AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON " + table + " "
                        + "FOR EACH STATEMENT EXECUTE FUNCTION seiyrikon_bump_roles_version()");
            }
            log.info("Seiyrikon Security: role cache change-detection triggers installed.");
        } catch (DataAccessException e) {
            log.warn("Seiyrikon Security: could not install change-detection triggers ({}). "
                    + "Run the SQL from the README manually.", e.getMostSpecificCause().getMessage());
        }
    }
}