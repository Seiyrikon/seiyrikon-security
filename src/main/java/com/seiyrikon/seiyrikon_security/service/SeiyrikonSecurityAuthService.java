package com.seiyrikon.seiyrikon_security.service;

import com.seiyrikon.seiyrikon_security.cache.SeiyrikonSecurityRoleCache;
import com.seiyrikon.seiyrikon_security.constant.AppConstants;
import com.seiyrikon.seiyrikon_security.exception.auth.SeiyrikonSecurityAuthenticationException;
import com.seiyrikon.seiyrikon_security.model.SeiyrikonSecurityAuthResponse;
import com.seiyrikon.seiyrikon_security.model.SeiyrikonSecurityUser;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityTokenSessionRepository;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityUserRoleRepository;
import com.seiyrikon.seiyrikon_security.tables.composite.token_session.SeiyrikonSecurityTokenSession;
import com.seiyrikon.seiyrikon_security.tables.composite.token_session.id.SeiyrikonSecurityTokenSessionId;
import com.seiyrikon.seiyrikon_security.tables.composite.user_role.SeiyrikonSecurityUserRole;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityJwtUtilComponent;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
public class SeiyrikonSecurityAuthService {

    // After a refresh token is rotated, the previous one is still accepted for this long.
    // This covers two tabs refreshing at the same moment.
    private static final long REFRESH_GRACE_SECONDS = 30;

    private final SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider;
    private final SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent;
    private final SeiyrikonSecurityUserRoleRepository seiyrikonSecurityUserRoleRepository;
    private final SeiyrikonSecurityRoleCache seiyrikonSecurityRoleCache;
    private final SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository;

    /**
     * Every login creates a NEW session, so a user can be logged in on several devices at once.
     * deviceName is optional (e.g. "Chrome on Windows").
     */
    @Transactional
    public SeiyrikonSecurityAuthResponse authenticate(String identifier, String rawPassword, String deviceName) {

        SeiyrikonSecurityUser user = seiyrikonSecurityAuthProvider.findUser(identifier);
        if (user == null) {
            throw SeiyrikonSecurityAuthenticationException.userNotFound();
        }

        if (!seiyrikonSecurityAuthProvider.verifyPassword(rawPassword, user.getHashedPassword())) {
            throw SeiyrikonSecurityAuthenticationException.invalidCredentials();
        }

        List<String> roles = seiyrikonSecurityRoleCache.reload(user.getUserId());
        if (roles.isEmpty()) {
            throw SeiyrikonSecurityAuthenticationException.userLacksRoles();
        }

        return issueTokens(user, roles, UUID.randomUUID().toString(), deviceName);
    }

    @Transactional
    public SeiyrikonSecurityAuthResponse register(String identifier, String deviceName) {

        SeiyrikonSecurityUser user = seiyrikonSecurityAuthProvider.findUser(identifier);
        if (user == null) {
            throw SeiyrikonSecurityAuthenticationException.userNotFound();
        }

        seiyrikonSecurityUserRoleRepository.save(
                new SeiyrikonSecurityUserRole(user.getUserId(), AppConstants.USER_ROLE));

        List<String> roles = seiyrikonSecurityRoleCache.reload(user.getUserId());
        if (roles.isEmpty()) {
            throw SeiyrikonSecurityAuthenticationException.userLacksRoles();
        }

        return issueTokens(user, roles, UUID.randomUUID().toString(), deviceName);
    }

    /**
     * Exchanges a valid refresh token for a new access token + a new refresh token.
     * Only the session the refresh token belongs to is touched; other devices are unaffected.
     */
    @Transactional
    public SeiyrikonSecurityAuthResponse refresh(String refreshToken, String deviceName) {

        // 1. Must be a valid (signature + not expired) token of type "refresh"
        if (refreshToken == null
                || !seiyrikonSecurityJwtUtilComponent.validToken(refreshToken)
                || !AppConstants.TOKEN_TYPE_REFRESH.equals(
                seiyrikonSecurityJwtUtilComponent.getTokenType(refreshToken))) {
            throw SeiyrikonSecurityAuthenticationException.reAuthenticate();
        }

        String userId = seiyrikonSecurityJwtUtilComponent.getUserId(refreshToken);
        String sessionId = seiyrikonSecurityJwtUtilComponent.getSessionId(refreshToken);
        if (sessionId == null) {
            throw SeiyrikonSecurityAuthenticationException.reAuthenticate();
        }

        // 2. The session must still exist (logout deletes it)
        SeiyrikonSecurityTokenSession session = seiyrikonSecurityTokenSessionRepository
                .findById(new SeiyrikonSecurityTokenSession(userId, sessionId).getId())
                .orElseThrow(SeiyrikonSecurityAuthenticationException::reAuthenticate);

        boolean isCurrent = refreshToken.equals(session.getRefreshToken());

        boolean justRotated = refreshToken.equals(session.getPreviousRefreshToken())
                && session.getRotatedAt() != null
                && session.getRotatedAt().plusSeconds(REFRESH_GRACE_SECONDS).isAfter(Instant.now());

        // 3a. Another tab already refreshed a moment ago: hand back the same new pair
        if (justRotated) {
            return SeiyrikonSecurityAuthResponse.builder()
                    .accessToken(session.getToken())
                    .refreshToken(session.getRefreshToken())
                    .build();
        }

        // 3b. An old refresh token outside the grace window: possible theft.
        //     Remove this session only; other devices stay logged in.
        if (!isCurrent) {
            seiyrikonSecurityTokenSessionRepository.delete(session);
            throw SeiyrikonSecurityAuthenticationException.reAuthenticate();
        }

        // 4. The user must still exist and still have roles (reloaded, so role changes apply here)
        SeiyrikonSecurityUser user = seiyrikonSecurityAuthProvider
                .findUser(seiyrikonSecurityJwtUtilComponent.getUsername(refreshToken));
        if (user == null) {
            throw SeiyrikonSecurityAuthenticationException.userNotFound();
        }

        List<String> roles = seiyrikonSecurityRoleCache.reload(user.getUserId());
        if (roles.isEmpty()) {
            throw SeiyrikonSecurityAuthenticationException.userLacksRoles();
        }

        // Reuse the SAME session id: this is a rotation, not a new login
        return issueTokens(user, roles, sessionId, deviceName);
    }

    /** Logs out the current device/browser only. */
    @Transactional
    public boolean logout() {
        SeiyrikonSecurityPrincipal principal = SeiyrikonSecurityPrincipal.getCurrent();

        SeiyrikonSecurityTokenSessionId id = new SeiyrikonSecurityTokenSession(
                principal.getUserId().toString(), principal.getSessionId().toString()).getId();

        seiyrikonSecurityTokenSessionRepository.deleteById(id);

        return !seiyrikonSecurityTokenSessionRepository.existsById(id);
    }

    /** Logs a specific user out of every device (e.g. an admin deactivating that user). */
    @Transactional
    public void logoutAll(String userId) {
        seiyrikonSecurityTokenSessionRepository.deleteAllByUserId(userId);
    }

    /** Logs the user out of every device. Call this after a password change. */
    @Transactional
    public void logoutAll() {
        seiyrikonSecurityTokenSessionRepository
                .deleteAllByUserId(SeiyrikonSecurityPrincipal.getCurrentUserId().toString());
    }

    // Shared by authenticate(), register() and refresh()
    private SeiyrikonSecurityAuthResponse issueTokens(SeiyrikonSecurityUser user,
                                                      List<String> roles,
                                                      String sessionId,
                                                      String deviceName) {

        Map<String, Object> accessClaims = new HashMap<>();
        accessClaims.put("username", user.getUsername());
        accessClaims.put("roles", roles);
        accessClaims.put(AppConstants.TOKEN_TYPE_CLAIM, AppConstants.TOKEN_TYPE_ACCESS);
        accessClaims.put(AppConstants.SESSION_ID_CLAIM, sessionId);

        // The refresh token carries no roles; they are reloaded from the database on refresh
        Map<String, Object> refreshClaims = new HashMap<>();
        refreshClaims.put("username", user.getUsername());
        refreshClaims.put(AppConstants.TOKEN_TYPE_CLAIM, AppConstants.TOKEN_TYPE_REFRESH);
        refreshClaims.put(AppConstants.SESSION_ID_CLAIM, sessionId);

        String accessToken = seiyrikonSecurityJwtUtilComponent.generateToken(accessClaims, user.getUserId());
        String refreshToken = seiyrikonSecurityJwtUtilComponent.generateRefreshToken(refreshClaims, user.getUserId());

        SeiyrikonSecurityTokenSession session = seiyrikonSecurityTokenSessionRepository
                .findById(new SeiyrikonSecurityTokenSession(user.getUserId(), sessionId).getId())
                .orElseGet(() -> new SeiyrikonSecurityTokenSession(user.getUserId(), sessionId));

        // Rotation: remember the token being replaced for the grace window
        if (session.getRefreshToken() != null) {
            session.setPreviousRefreshToken(session.getRefreshToken());
            session.setRotatedAt(Instant.now());
        }

        session.setToken(accessToken);
        session.setRefreshToken(refreshToken);
        session.setExpiresAt(seiyrikonSecurityJwtUtilComponent.getJwtExpiration(refreshToken).toInstant());
        session.setDeviceName(deviceName);
        seiyrikonSecurityTokenSessionRepository.save(session);

        return SeiyrikonSecurityAuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }
}