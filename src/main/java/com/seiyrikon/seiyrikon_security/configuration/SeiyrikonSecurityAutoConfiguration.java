package com.seiyrikon.seiyrikon_security.configuration;

import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityCacheInvalidator;
import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityCacheTriggerInstaller;
import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityCacheVersionWatcher;
import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityRoleCache;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityTokenSessionRepository;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityUserRoleRepository;
import com.seiyrikon.seiyrikon_security.service.SeiyrikonSecurityAuthProvider;
import com.seiyrikon.seiyrikon_security.service.SeiyrikonSecurityAuthService;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityJwtUtilComponent;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityTokenCleanupScheduler;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@AutoConfiguration
@AutoConfigurationPackage(basePackages = "com.seiyrikon.seiyrikon_security")
@EnableScheduling
@Import(SeiyrikonSecurityFilterChainConfiguration.class)
@EnableConfigurationProperties({
        SeiyrikonSecurityTokenConfiguration.class,
        SeiyrikonSecurityFilterChainProperties.class,
        SeiyrikonSecurityRoleCacheProperties.class
})
public class SeiyrikonSecurityAutoConfiguration {

    @Bean
    public SeiyrikonSecurityStartUpCheck startUpCheck(
            SeiyrikonSecurityTokenConfiguration securityTokenConfiguration) {
        return new  SeiyrikonSecurityStartUpCheck(securityTokenConfiguration);
    }

    @Bean
    @ConditionalOnMissingBean(UserDetailsService.class)
    public UserDetailsService seiyrikonNoOpUserDetailsService() {
        return username -> { throw new UsernameNotFoundException("JWT authentication only"); };
    }

    @Bean
    public SeiyrikonSecurityTokenCleanupScheduler tokenCleanupScheduler(
            SeiyrikonSecurityTokenSessionRepository tokenSessionRepository) {
        return new SeiyrikonSecurityTokenCleanupScheduler(tokenSessionRepository);
    }

    @Bean
    public SeiyrikonSecurityJwtUtilComponent jwtUtilComponent(
            SeiyrikonSecurityTokenConfiguration securityTokenConfiguration) {
        return new SeiyrikonSecurityJwtUtilComponent(securityTokenConfiguration);
    }

    @Bean
    public SeiyrikonSecurityRoleCache seiyrikonSecurityRoleCache(
            SeiyrikonSecurityUserRoleRepository userRoleRepository,
            SeiyrikonSecurityRoleCacheProperties properties) {
        return new SeiyrikonSecurityRoleCache(userRoleRepository, properties);
    }

    @Bean
    @ConditionalOnBean(SeiyrikonSecurityAuthProvider.class)
    public SeiyrikonSecurityAuthService seiyrikonSecurityAuthService(
            SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider,
            SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent,
            SeiyrikonSecurityUserRoleRepository seiyrikonSecurityUserRoleRepository,
            SeiyrikonSecurityRoleCache seiyrikonSecurityRoleCache,
            SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository
    ) {
        return new SeiyrikonSecurityAuthService(
                seiyrikonSecurityAuthProvider,
                seiyrikonSecurityJwtUtilComponent,
                seiyrikonSecurityUserRoleRepository,
                seiyrikonSecurityRoleCache,
                seiyrikonSecurityTokenSessionRepository);
    }

    @Bean
    public SeiyrikonSecurityJwtAuthenticationFilter seiyrikonSecurityJwtAuthenticationFilter(
            SeiyrikonSecurityJwtConfiguration seiyrikonSecurityJwtConfiguration,
            SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent,
            SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider,
            SeiyrikonSecurityRoleCache seiyrikonSecurityRoleCache,
            SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository
    ) {
        return new SeiyrikonSecurityJwtAuthenticationFilter(
                seiyrikonSecurityJwtConfiguration,
                seiyrikonSecurityJwtUtilComponent,
                seiyrikonSecurityAuthProvider,
                seiyrikonSecurityRoleCache,
                seiyrikonSecurityTokenSessionRepository);
    }

    @Bean
    public SeiyrikonSecurityJwtConfiguration securityJwtConfiguration() {
        return new SeiyrikonSecurityJwtConfiguration();
    }

    @Bean
    public SeiyrikonSecurityCacheInvalidator seiyrikonSecurityCacheInvalidator(
            SeiyrikonSecurityRoleCache roleCache,
            EntityManagerFactory entityManagerFactory) {
        return new SeiyrikonSecurityCacheInvalidator(roleCache, entityManagerFactory);
    }

    @Bean
    public SeiyrikonSecurityCacheVersionWatcher seiyrikonSecurityCacheVersionWatcher(
            JdbcTemplate jdbcTemplate,
            SeiyrikonSecurityCacheInvalidator invalidator) {
        return new SeiyrikonSecurityCacheVersionWatcher(jdbcTemplate, invalidator);
    }

    @Bean
    public SeiyrikonSecurityCacheTriggerInstaller seiyrikonSecurityCacheTriggerInstaller(
            JdbcTemplate jdbcTemplate,
            SeiyrikonSecurityRoleCacheProperties properties) {
        return new SeiyrikonSecurityCacheTriggerInstaller(jdbcTemplate, properties);
    }
}
