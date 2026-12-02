package com.seiyrikon.seiyrikon_security.tables.composite.user_role;

import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityCacheInvalidator;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Clears the cached roles of a user as soon as a user_role row is inserted, updated or deleted
 * through JPA. Eviction happens AFTER the transaction commits, so another request cannot
 * re-cache the old data in between.
 *
 * JPA listeners are created by Hibernate, not Spring, so the invalidator is handed over statically.
 */
public class SeiyrikonSecurityUserRoleListener {

    private static volatile SeiyrikonSecurityCacheInvalidator invalidator;

    public static void register(SeiyrikonSecurityCacheInvalidator cacheInvalidator) {
        invalidator = cacheInvalidator;
    }

    @PostPersist
    @PostUpdate
    @PostRemove
    public void onChange(SeiyrikonSecurityUserRole userRole) {
        SeiyrikonSecurityCacheInvalidator current = invalidator;
        if (current == null || userRole.getId() == null) {
            return;
        }
        String userId = userRole.getId().getUserId();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    current.evictUser(userId);
                }
            });
        } else {
            current.evictUser(userId);
        }
    }
}