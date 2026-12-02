package com.seiyrikon.seiyrikon_security.repository;

import com.seiyrikon.seiyrikon_security.tables.composite.token_session.SeiyrikonSecurityTokenSession;
import com.seiyrikon.seiyrikon_security.tables.composite.token_session.id.SeiyrikonSecurityTokenSessionId;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface SeiyrikonSecurityTokenSessionRepository extends JpaRepository<SeiyrikonSecurityTokenSession, SeiyrikonSecurityTokenSessionId> {
    // "Log out everywhere": removes every session of a user
    @Modifying
    @Transactional
    @Query("delete from SeiyrikonSecurityTokenSession s where s.id.userId = :userId")
    int deleteAllByUserId(@Param("userId") String userId);

    // Cleanup of sessions whose refresh token has expired
    @Modifying
    @Transactional
    @Query("delete from SeiyrikonSecurityTokenSession s where s.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);

}
