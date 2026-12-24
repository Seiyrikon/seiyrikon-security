package com.seiyrikon.seiyrikon_security.tables.composite.token_session;

import com.seiyrikon.seiyrikon_security.tables.composite.token_session.id.SeiyrikonSecurityTokenSessionId;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "token_session",
        indexes = {
                @Index(name = "idx_token_session_session_id", columnList = "session_id")
        })
@NoArgsConstructor
@Getter
@Setter
public class SeiyrikonSecurityTokenSession {

    @EmbeddedId
    private SeiyrikonSecurityTokenSessionId id;

    @Column(name = "token", length = 1024)
    private String token;

    @Column(name = "refreshToken", length = 1024)
    private String refreshToken;

    // The refresh token that was replaced by the last rotation (used for the short grace window)
    @Column(name = "previous_refresh_token", length = 1024)
    private String previousRefreshToken;

    @Column(name = "rotated_at")
    private Instant rotatedAt;

    // When the refresh token expires; rows past this are removed by the cleanup job
    @Column(name = "expires_at")
    private Instant expiresAt;

    // Optional, e.g. "Chrome on Windows"
    @Column(name = "device_name", length = 100)
    private String deviceName;

    @Column(name = "added_by", length = 50)
    private String addedBy;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;

    @Column(name = "added_at")
    private LocalDateTime addedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public SeiyrikonSecurityTokenSession(String userId, String sessionId) {
        this.id = new SeiyrikonSecurityTokenSessionId();
        this.id.setUserId(userId);
        this.id.setSessionId(sessionId);
        this.setAddedAt(LocalDateTime.now());
        this.setAddedBy(userId);
    }
}
