package com.seiyrikon.seiyrikon_security.configuration;

import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityTokenSessionRepository;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityUserRoleRepository;
import com.seiyrikon.seiyrikon_security.service.SeiyrikonSecurityAuthProvider;
import com.seiyrikon.seiyrikon_security.service.SeiyrikonSecurityAuthService;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityJwtUtilComponent;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityTokenCleanupScheduler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

@AutoConfiguration
@AutoConfigurationPackage(basePackages = "com.seiyrikon.seiyrikon_security")
@EnableScheduling
@Import(SeiyrikonSecurityFilterChainConfiguration.class)
@EnableConfigurationProperties({
        SeiyrikonSecurityTokenConfiguration.class,
        SeiyrikonSecurityFilterChainProperties.class
})
public class SeiyrikonSecurityAutoConfiguration {

    @Bean
    public SeiyrikonSecurityStartUpCheck startUpCheck(
            SeiyrikonSecurityTokenConfiguration securityTokenConfiguration) {
        return new  SeiyrikonSecurityStartUpCheck(securityTokenConfiguration);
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
    @ConditionalOnBean(SeiyrikonSecurityAuthProvider.class)
    public SeiyrikonSecurityAuthService seiyrikonSecurityAuthService(
            SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider,
            SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent,
            SeiyrikonSecurityUserRoleRepository seiyrikonSecurityUserRoleRepository,
            SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository
    ) {
        return new SeiyrikonSecurityAuthService(
                seiyrikonSecurityAuthProvider,
                seiyrikonSecurityJwtUtilComponent,
                seiyrikonSecurityUserRoleRepository,
                seiyrikonSecurityTokenSessionRepository);
    }

    @Bean
    public SeiyrikonSecurityJwtAuthenticationFilter seiyrikonSecurityJwtAuthenticationFilter(
            SeiyrikonSecurityJwtConfiguration seiyrikonSecurityJwtConfiguration,
            SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent,
            SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider,
            SeiyrikonSecurityUserRoleRepository seiyrikonSecurityUserRoleRepository,
            SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository
    ) {
        return new SeiyrikonSecurityJwtAuthenticationFilter(
                seiyrikonSecurityJwtConfiguration,
                seiyrikonSecurityJwtUtilComponent,
                seiyrikonSecurityAuthProvider,
                seiyrikonSecurityUserRoleRepository,
                seiyrikonSecurityTokenSessionRepository);
    }

    @Bean
    public SeiyrikonSecurityJwtConfiguration securityJwtConfiguration() {
        return new SeiyrikonSecurityJwtConfiguration();
    }
}
