package com.seiyrikon.seiyrikon_security.cache;

import com.seiyrikon.seiyrikon_security.tables.composite.user_role.SeiyrikonSecurityUserRoleListener;
import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.SessionFactory;

/**
 * Single place that clears every role-related cache:
 *  - the library's Caffeine role cache
 *  - Hibernate's second-level cache and query cache (if the consuming app enabled them)
 */
@Slf4j
public class SeiyrikonSecurityCacheInvalidator {

    private final SeiyrikonSecurityRoleCache roleCache;
    private final EntityManagerFactory entityManagerFactory;

    public SeiyrikonSecurityCacheInvalidator(SeiyrikonSecurityRoleCache roleCache,
                                             EntityManagerFactory entityManagerFactory) {
        this.roleCache = roleCache;
        this.entityManagerFactory = entityManagerFactory;
        SeiyrikonSecurityUserRoleListener.register(this);   // lets the entity listener reach this bean
    }

    /** One user's roles changed (edit made through this application). */
    public void evictUser(String userId) {
        roleCache.evict(userId);
    }

    /** Something changed and we don't know what (edit made directly in the database). */
    public void evictAll() {
        roleCache.evictAll();
        try {
            entityManagerFactory.unwrap(SessionFactory.class).getCache().evictAllRegions();
        } catch (RuntimeException e) {
            log.debug("Seiyrikon Security: could not clear Hibernate caches: {}", e.getMessage());
        }
        log.info("Seiyrikon Security: role caches cleared.");
    }
}