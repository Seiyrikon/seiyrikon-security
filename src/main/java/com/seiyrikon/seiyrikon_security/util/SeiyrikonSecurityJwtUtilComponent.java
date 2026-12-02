package com.seiyrikon.seiyrikon_security.util;

import com.seiyrikon.seiyrikon_security.configuration.SeiyrikonSecurityTokenConfiguration;
import com.seiyrikon.seiyrikon_security.constant.AppConstants;
import com.seiyrikon.seiyrikon_security.exception.auth.SeiyrikonSecurityAuthenticationException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

@RequiredArgsConstructor
public class SeiyrikonSecurityJwtUtilComponent {

    private final SeiyrikonSecurityTokenConfiguration securityTokenConfiguration;

    public String generateToken(Map<String, Object> extraClaims, Object userId) {
        Instant now = Instant.now();
        Instant jwtExpiration = now.plus(30, ChronoUnit.MINUTES);

        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setSubject(String.valueOf(userId))
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(Date.from(jwtExpiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(
            Map<String, Object> extraClaims, Object userId) {
        Instant now = Instant.now();
        Instant jwtExpiration = now.plus(1, ChronoUnit.DAYS);

        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setSubject(String.valueOf(userId))
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(Date.from(jwtExpiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String getUserId(String jwt) {
        return extractClaim(jwt, Claims::getSubject);
    }

    public boolean validToken(String jwt) {
        try {
            extractAllClaims(jwt);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String getTokenType(String jwt) {
        return extractClaim(jwt, c -> c.get(AppConstants.TOKEN_TYPE_CLAIM, String.class));
    }

    public String getSessionId(String jwt) {
        return extractClaim(jwt, c -> c.get(AppConstants.SESSION_ID_CLAIM, String.class));
    }

    public Date getJwtIssuedAt(String jwt) {
        return extractClaim(jwt, Claims::getIssuedAt);
    }

    public Date getJwtExpiration(String jwt) {
        return extractClaim(jwt, Claims::getExpiration);
    }

    public String getUsername(String jwt) {
        Claims claims = extractAllClaims(jwt);

        return claims.get("username").toString();
    }

    private <T> T extractClaim(String jwt, Function<Claims, T> claimsResolver) {
        try {
            final Claims claims = extractAllClaims(jwt);
            return claimsResolver.apply(claims);
        } catch (ExpiredJwtException ex) {
            throw SeiyrikonSecurityAuthenticationException.expiredToken();
        }
    }

    private Claims extractAllClaims(String jwt) {
        return Jwts.parser()
                .verifyWith((SecretKey) getSignInKey())
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }

    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(securityTokenConfiguration.getSecretKey());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
