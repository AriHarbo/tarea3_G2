
package com.example.menu.identity.infrastructure.security;

import com.example.menu.identity.application.AuthorizeTokenUseCase;
import com.example.menu.identity.domain.AuthenticatedUser;
import com.example.menu.identity.domain.TokenClaims;
import com.example.menu.identity.domain.TokenValidationException;
import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.ProblemWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Authenticates requests using encrypted access tokens. */
public final class TokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JweTokenService tokenService;
    private final AuthorizeTokenUseCase authorizeToken;

    public TokenAuthenticationFilter(
            JweTokenService tokenService,
            AuthorizeTokenUseCase authorizeToken
    ) {
        this.tokenService = tokenService;
        this.authorizeToken = authorizeToken;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorization =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorization == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!authorization.regionMatches(
                true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {

            ProblemWriter.write(
                    request,
                    response,
                    ErrorCode.UNAUTHORIZED,
                    "Invalid authorization header"
            );
            return;
        }

        String token = authorization.substring(BEARER_PREFIX.length());

        try {
            TokenClaims claims = tokenService.validateToken(token);

            AuthenticatedUser user = authorizeToken.execute(claims);

            var authorities = user.permissions().stream()
                    .filter(user::hasPermission)
                    .map(SimpleGrantedAuthority::new)
                    .toList();

            var authentication =
                    UsernamePasswordAuthenticationToken.authenticated(
                            user,
                            null,
                            authorities
                    );

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

        } catch (TokenValidationException e) {

            SecurityContextHolder.clearContext();

            ProblemWriter.write(
                    request,
                    response,
                    e.errorCode(),
                    e.getMessage()
            );
            return;

        } catch (DataAccessException e) {

            SecurityContextHolder.clearContext();

            ProblemWriter.write(
                    request,
                    response,
                    ErrorCode.INTERNAL_ERROR,
                    "Unable to verify access permissions"
            );
            return;
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
