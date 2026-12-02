package com.seiyrikon.seiyrikon_security.configuration;

import com.seiyrikon.seiyrikon_security.constant.AppConstants;
import com.seiyrikon.seiyrikon_security.model.SeiyrikonSecurityUser;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityTokenSessionRepository;
import com.seiyrikon.seiyrikon_security.repository.SeiyrikonSecurityUserRoleRepository;
import com.seiyrikon.seiyrikon_security.service.SeiyrikonSecurityAuthProvider;
import com.seiyrikon.seiyrikon_security.tables.composite.token_session.SeiyrikonSecurityTokenSession;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityJwtUtilComponent;
import com.seiyrikon.seiyrikon_security.util.SeiyrikonSecurityPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SeiyrikonSecurityJwtAuthenticationFilter extends OncePerRequestFilter {

    private final SeiyrikonSecurityJwtConfiguration seiyrikonSecurityJwtConfiguration;
    private final SeiyrikonSecurityJwtUtilComponent seiyrikonSecurityJwtUtilComponent;
    private final SeiyrikonSecurityAuthProvider seiyrikonSecurityAuthProvider;
    private final SeiyrikonSecurityUserRoleRepository seiyrikonSecurityUserRoleRepository;
    private final SeiyrikonSecurityTokenSessionRepository seiyrikonSecurityTokenSessionRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(seiyrikonSecurityJwtConfiguration.getHeader());

        if (header == null ||
                !header.startsWith(seiyrikonSecurityJwtConfiguration.getPrefix())) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = header.substring(
                seiyrikonSecurityJwtConfiguration.getPrefix().length());

        // Expired, tampered, or a refresh token used as an access token: not authenticated.
        // Protected endpoints then answer 401; whitelisted ones (login, refresh) still work.
        if (!seiyrikonSecurityJwtUtilComponent.validToken(jwt)
                || !AppConstants.TOKEN_TYPE_ACCESS.equals(
                        seiyrikonSecurityJwtUtilComponent.getTokenType(jwt))) {
            filterChain.doFilter(request, response);
            return;
        }

        String username = seiyrikonSecurityJwtUtilComponent.getUsername(jwt);

        SeiyrikonSecurityUser user = seiyrikonSecurityAuthProvider.findUser(username);
        if (user == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // The session row decides whether the token is still allowed.
        // Logout (or "log out everywhere") deletes it, which revokes every token with this sid at once.
        String sessionId = seiyrikonSecurityJwtUtilComponent.getSessionId(jwt);
        if (sessionId == null
                || !seiyrikonSecurityTokenSessionRepository.existsById(
                new SeiyrikonSecurityTokenSession(user.getUserId(), sessionId).getId())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            List<String> roles = seiyrikonSecurityUserRoleRepository
                    .findRoleNamesByUserId(user.getUserId());

            List<GrantedAuthority> authorities = roles.stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            SeiyrikonSecurityPrincipal principal = SeiyrikonSecurityPrincipal.builder()
                    .userId(user.getUserId())
                    .sessionId(sessionId)
                    .authorities(authorities)
                    .build();

            UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(
                            principal, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }

        filterChain.doFilter(request, response);
    }
}