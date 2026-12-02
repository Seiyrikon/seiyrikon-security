package com.seiyrikon.seiyrikon_security.util;

import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityTokenSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;

@RequiredArgsConstructor
public class SeiyrikonSecurityTokenCleanupScheduler {

    private final SeiyrikonSecurityTokenSessionRepository sessionRepository;

    @Scheduled(cron = "${seiyrikon-security.blacklist-cleanup-cron:0 0 * * * *}")
    public void cleanExpiredSessions() {
        sessionRepository.deleteExpired(Instant.now());
    }
}
