package com.seiyrikon.seiyrikon_security.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.seiyrikon.seiyrikon_security.configuration.SeiyrikonSecurityRoleCacheProperties;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityUserRoleRepository;
import java.util.List;

/**
 * Small in-memory cache of userId -> role names, so the JWT filter does not hit the database
 * on every request. It is private to this library and does not depend on (or interfere with)
 * the consuming app's own CacheManager.
 */
public class SeiyrikonSecurityRoleCache {

    private final SeiyrikonSecurityUserRoleRepository repository;
    private final boolean enabled;
    private final Cache<String, List<String>> cache;

    public SeiyrikonSecurityRoleCache(SeiyrikonSecurityUserRoleRepository repository,
                                      SeiyrikonSecurityRoleCacheProperties properties) {
        this.repository = repository;
        this.enabled = properties.isEnabled();
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(properties.getTtl())
                .maximumSize(properties.getMaxSize())
                .build();
    }

    /** Cached lookup. Used on every authenticated request (the filter). */
    public List<String> getRoles(String userId) {
        if (!enabled) {
            return repository.findRoleNamesByUserId(userId);
        }
        List<String> cached = cache.getIfPresent(userId);
        if (cached != null) {
            return cached;
        }
        return reload(userId);
    }

    /** Always reads the database, then refreshes the cache. Used by login, register and refresh. */
    public List<String> reload(String userId) {
        List<String> roles = List.copyOf(repository.findRoleNamesByUserId(userId));
        if (enabled && !roles.isEmpty()) {
            cache.put(userId, roles);      // empty results are never cached
        } else {
            cache.invalidate(userId);
        }
        return roles;
    }

    /** Call after you change a user's rows in user_role from your own code. */
    public void evict(String userId) {
        cache.invalidate(userId);
    }

    /** Call after you rename or delete rows in the role table. */
    public void evictAll() {
        cache.invalidateAll();
    }
}