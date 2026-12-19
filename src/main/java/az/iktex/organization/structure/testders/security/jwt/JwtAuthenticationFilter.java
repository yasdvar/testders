package az.iktex.organization.structure.testders.security.jwt;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.BaseException;
import az.iktex.organization.structure.testders.exception.ForbiddenException;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.TokenBlacklistService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final AccountRepository accountRepository;
    private final HandlerExceptionResolver resolver;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   TokenBlacklistService blacklistService,
                                   AccountRepository accountRepository,
                                   @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.accountRepository = accountRepository;
        this.resolver = resolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.parse(header.substring(BEARER.length()));
            String username = claims.getSubject();
            String jti = claims.getId();
            if (username == null || jti == null) {
                throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
            }

            String type = claims.get("type", String.class);
            if (!TokenType.ACCESS.name().equals(type)) {
                throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
            }

            if (blacklistService.isBlacklisted(jti)) {
                throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
            }

            Account account = accountRepository.findByUsername(username)
                    .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));
            if (!account.isEnabled()) {
                throw new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED);
            }

            String sessionId = claims.get("sid", String.class);
            // Rol JWT claim-indən yox, bazadakı Account-dan götürülür (stateful yanaşma)
            AuthPrincipal principal = new AuthPrincipal(
                    account.getId(),
                    account.getUsername(),
                    account.getRole(),
                    jti,
                    sessionId
            );
            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()));
            var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            MDC.put("username", account.getUsername());
        } catch (ExpiredJwtException e) {
            // ExpiredJwtException JwtException-dan əvvəl tutulmalıdır ki, ERR-2702 qayıtsın
            fail(request, response, new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED));
            return;
        } catch (JwtException | IllegalArgumentException e) {
            fail(request, response, new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));
            return;
        } catch (BaseException e) {
            fail(request, response, e);
            return;
        }

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("username");
        }
    }

    private void fail(HttpServletRequest req, HttpServletResponse res, Exception ex) {
        SecurityContextHolder.clearContext();
        resolver.resolveException(req, res, null, ex);
    }
}
