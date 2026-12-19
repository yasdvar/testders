package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.ForbiddenException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RefreshRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.response.SessionResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final AccountRepository accountRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenService tokenService;
    private final TokenBlacklistService tokenBlacklistService;
    private final TransactionTemplate requiresNewTx;

    public AuthService(AccountRepository accountRepository,
                       AuthTokenRepository authTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       TokenService tokenService,
                       TokenBlacklistService tokenBlacklistService,
                       PlatformTransactionManager transactionManager) {
        this.accountRepository = accountRepository;
        this.authTokenRepository = authTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.tokenService = tokenService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public AccountResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (accountRepository.existsByUsername(username)) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_USERNAME_EXISTS);
        }
        if (accountRepository.existsByEmail(email)) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_EMAIL_EXISTS);
        }

        Account account = new Account();
        account.setUsername(username);
        account.setEmail(email);
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setRole(Role.USER);
        account.setEnabled(true);

        Account saved = accountRepository.save(account);
        return AccountResponse.from(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String login = request.login().trim();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(login, request.password()));
        } catch (BadCredentialsException ex) {
            recordFailedAttemptInNewTx(login);
            throw ex;
        }

        Account account = accountRepository.findByUsernameOrEmail(login, login)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_BAD_CREDENTIALS));

        // Uğurlu login uğursuz cəhd sayğacını və köhnə bloklanma vaxtını sıfırlayır
        if (account.getFailedLoginAttempts() > 0 || account.getLockedUntil() != null) {
            account.setFailedLoginAttempts(0);
            account.setLockedUntil(null);
            accountRepository.save(account);
        }

        String sessionId = UUID.randomUUID().toString();
        return tokenService.issuePair(account, sessionId);
    }

    // Bonus (+5): REQUIRES_NEW ilə yazılır ki, BadCredentialsException atılanda sayğac rollback olmasın.
    private void recordFailedAttemptInNewTx(String login) {
        requiresNewTx.executeWithoutResult(status ->
                accountRepository.findByUsernameOrEmail(login, login).ifPresent(account -> {
                    Instant now = Instant.now();
                    if (account.getLockedUntil() != null && !account.getLockedUntil().isAfter(now)) {
                        account.setFailedLoginAttempts(0);
                        account.setLockedUntil(null);
                    }
                    int attempts = account.getFailedLoginAttempts() + 1;
                    account.setFailedLoginAttempts(attempts);
                    if (attempts >= MAX_FAILED_ATTEMPTS) {
                        account.setLockedUntil(now.plus(LOCK_DURATION));
                        log.warn("Account locked due to {} failed login attempts: username={}",
                                attempts, account.getUsername());
                    }
                    accountRepository.save(account);
                }));
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parse(request.refreshToken());
        } catch (ExpiredJwtException e) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        String type = claims.get("type", String.class);
        if (!TokenType.REFRESH.name().equals(type)) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
        }

        String jti = claims.getId();
        String sessionId = claims.get("sid", String.class);
        String username = claims.getSubject();
        if (jti == null || sessionId == null || username == null) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        Optional<TokenBlacklist> blacklisted = tokenBlacklistService.findBlacklistEntry(jti);
        if (blacklisted.isPresent()) {
            throw revokedRefreshException(blacklisted.get().getAccountId(), blacklisted.get().getReason());
        }

        Optional<AuthToken> stored = authTokenRepository.findByJti(jti);
        if (stored.isPresent() && stored.get().isRevoked()) {
            throw revokedRefreshException(stored.get().getAccount().getId(), stored.get().getRevokeReason());
        }

        Account account = accountRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));
        if (!account.isEnabled()) {
            throw new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        tokenBlacklistService.revokeSession(sessionId, RevokeReason.REFRESH_ROTATION);
        return tokenService.issuePair(account, sessionId);
    }

    // Reuse detection zamanı UnauthorizedException (RuntimeException) atılır.
    // Xarici @Transactional rollback etsin deyə ləğvetməni REQUIRES_NEW ilə ayrı tranzaksiyada edirik
    // ki, hesabın bütün tokenlərinin ləğvi bazada mütləq commit olunsun.
    private UnauthorizedException revokedRefreshException(Long accountId, RevokeReason reason) {
        if (reason == RevokeReason.REFRESH_ROTATION) {
            tokenBlacklistService.revokeAllInNewTransaction(accountId, RevokeReason.REFRESH_REUSE_DETECTED);
            return new UnauthorizedException(ErrorCode.AUTH_REFRESH_REUSED);
        }
        return new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
    }

    @Transactional
    public void logout(AuthPrincipal principal) {
        tokenBlacklistService.revokeSession(principal.sessionId(), RevokeReason.LOGOUT);
    }

    @Transactional
    public void logoutAll(AuthPrincipal principal) {
        tokenBlacklistService.revokeAll(principal.accountId(), RevokeReason.LOGOUT_ALL);
    }

    @Transactional(readOnly = true)
    public AccountResponse me(AuthPrincipal principal) {
        Account account = accountRepository.findById(principal.accountId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND, principal.accountId()));
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> sessions(AuthPrincipal principal) {
        return authTokenRepository
                .findActive(principal.accountId(), TokenType.REFRESH, Instant.now())
                .stream()
                .map(token -> new SessionResponse(
                        token.getSessionId(),
                        token.getIssuedAt(),
                        token.getExpiresAt(),
                        token.getSessionId().equals(principal.sessionId())
                ))
                .toList();
    }

    @Transactional
    public void revokeSession(AuthPrincipal principal, String sessionId) {
        List<AuthToken> tokens = authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId);
        if (tokens.isEmpty() || tokens.stream().anyMatch(t -> !t.getAccount().getId().equals(principal.accountId()))) {
            throw new NotFoundException(ErrorCode.SESSION_NOT_FOUND, sessionId);
        }
        tokens.forEach(token -> tokenBlacklistService.blacklist(token, RevokeReason.SESSION_REVOKED));
    }

    @Transactional
    public void changePassword(AuthPrincipal principal, ChangePasswordRequest request) {
        Account account = accountRepository.findById(principal.accountId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND, principal.accountId()));

        if (!passwordEncoder.matches(request.oldPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.AUTH_OLD_PASSWORD_WRONG);
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.AUTH_PASSWORD_SAME);
        }

        account.setPassword(passwordEncoder.encode(request.newPassword()));
        account.setPasswordChangedAt(Instant.now());
        accountRepository.save(account);
        tokenBlacklistService.revokeAll(account.getId(), RevokeReason.PASSWORD_CHANGED);
    }
}
