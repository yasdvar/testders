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
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtProperties;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AuthTokenRepository authTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private TokenService tokenService;
    @Mock
    private TokenBlacklistService tokenBlacklistService;
    @Mock
    private PlatformTransactionManager transactionManager;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                accountRepository,
                authTokenRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                tokenService,
                tokenBlacklistService,
                transactionManager
        );
    }

    private Account account(Long id, boolean enabled) {
        Account acc = new Account();
        acc.setId(id);
        acc.setUsername("yashar");
        acc.setEmail("yashar@school.az");
        acc.setPassword("encoded");
        acc.setRole(Role.USER);
        acc.setEnabled(enabled);
        acc.setCreatedAt(Instant.now());
        return acc;
    }

    private AuthPrincipal principal(Long accountId, String sessionId) {
        return new AuthPrincipal(accountId, "yashar", Role.USER, "jti-1", sessionId);
    }

    private AuthResponse authResponse() {
        return new AuthResponse("Bearer", "acc-tok", 900, "ref-tok", 604800);
    }

    private Claims mockClaims(String type, String jti, String sid, String subject) {
        Claims claims = mock(Claims.class);
        when(claims.get("type", String.class)).thenReturn(type);
        if (TokenType.REFRESH.name().equals(type)) {
            when(claims.getId()).thenReturn(jti);
            when(claims.get("sid", String.class)).thenReturn(sid);
            when(claims.getSubject()).thenReturn(subject);
        }
        return claims;
    }

    @Test
    void registerCreatesUserAccount() {
        RegisterRequest req = new RegisterRequest(" yashar ", " yashar@school.az ", "Pass1234");
        when(accountRepository.existsByUsername("yashar")).thenReturn(false);
        when(accountRepository.existsByEmail("yashar@school.az")).thenReturn(false);
        when(passwordEncoder.encode("Pass1234")).thenReturn("hashed");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        AccountResponse res = authService.register(req);
        assertEquals(10L, res.id());
        assertEquals("yashar", res.username());
        assertEquals(Role.USER, res.role());
        assertTrue(res.enabled());
    }

    @Test
    void registerThrowsOnDuplicateUsernameOrEmail() {
        RegisterRequest req = new RegisterRequest("yashar", "yashar@school.az", "Pass1234");
        when(accountRepository.existsByUsername("yashar")).thenReturn(true);
        assertEquals(ErrorCode.ACCOUNT_USERNAME_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> authService.register(req)).getErrorCode());

        when(accountRepository.existsByUsername("yashar")).thenReturn(false);
        when(accountRepository.existsByEmail("yashar@school.az")).thenReturn(true);
        assertEquals(ErrorCode.ACCOUNT_EMAIL_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> authService.register(req)).getErrorCode());
    }

    @Test
    void loginSuccessWithCleanAccountAndWithResettingLockState() {
        Account clean = account(1L, true);
        when(accountRepository.findByUsernameOrEmail("yashar", "yashar")).thenReturn(Optional.of(clean));
        when(tokenService.issuePair(eq(clean), anyString())).thenReturn(authResponse());

        assertEquals(authResponse(), authService.login(new LoginRequest(" yashar ", "Pass1234")));
        verify(accountRepository, never()).save(clean);

        Account attemptsOnly = account(1L, true);
        attemptsOnly.setFailedLoginAttempts(3);
        when(accountRepository.findByUsernameOrEmail("yashar", "yashar")).thenReturn(Optional.of(attemptsOnly));
        when(tokenService.issuePair(eq(attemptsOnly), anyString())).thenReturn(authResponse());
        authService.login(new LoginRequest("yashar", "Pass1234"));
        assertEquals(0, attemptsOnly.getFailedLoginAttempts());
        verify(accountRepository).save(attemptsOnly);

        Account lockedOnly = account(1L, true);
        lockedOnly.setFailedLoginAttempts(0);
        lockedOnly.setLockedUntil(Instant.now().minusSeconds(5));
        when(accountRepository.findByUsernameOrEmail("yashar", "yashar")).thenReturn(Optional.of(lockedOnly));
        when(tokenService.issuePair(eq(lockedOnly), anyString())).thenReturn(authResponse());
        authService.login(new LoginRequest("yashar", "Pass1234"));
        assertNull(lockedOnly.getLockedUntil());
        verify(accountRepository).save(lockedOnly);
    }

    @Test
    void loginThrowsBadCredentialsWhenAccountDisappearsAfterAuth() {
        when(accountRepository.findByUsernameOrEmail("yashar", "yashar")).thenReturn(Optional.empty());
        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("yashar", "Pass1234")));
        assertEquals(ErrorCode.AUTH_BAD_CREDENTIALS, ex.getErrorCode());
    }

    @Test
    void loginBadCredentialsRecordsFailedAttemptsAndLocksAtFive() {
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        // Account missing
        when(accountRepository.findByUsernameOrEmail("ghost", "ghost")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("ghost", "wrong")));

        // Under threshold with null lock
        Account acc = account(1L, true);
        acc.setFailedLoginAttempts(2);
        when(accountRepository.findByUsernameOrEmail("yashar", "yashar")).thenReturn(Optional.of(acc));
        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("yashar", "wrong")));
        assertEquals(3, acc.getFailedLoginAttempts());
        assertNull(acc.getLockedUntil());

        // Expired prior lock resets to 0 then increments to 1
        acc.setFailedLoginAttempts(5);
        acc.setLockedUntil(Instant.now().minusSeconds(10));
        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("yashar", "wrong")));
        assertEquals(1, acc.getFailedLoginAttempts());
        assertNull(acc.getLockedUntil());

        // Active lock still present does not reset before incrementing
        acc.setFailedLoginAttempts(3);
        acc.setLockedUntil(Instant.now().plusSeconds(300));
        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("yashar", "wrong")));
        assertEquals(4, acc.getFailedLoginAttempts());

        // Reaching 5 sets lockedUntil
        acc.setFailedLoginAttempts(4);
        acc.setLockedUntil(null);
        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("yashar", "wrong")));
        assertEquals(5, acc.getFailedLoginAttempts());
        assertNotNull(acc.getLockedUntil());
    }

    @Test
    void refreshHandlesParseExceptions() {
        JwtService realJwt = new JwtService(new JwtProperties(
                SECRET, "school-api", Duration.ofSeconds(-5), Duration.ofSeconds(-5)));
        IssuedToken expired = realJwt.generate(account(1L, true), TokenType.REFRESH, "sid-1");
        when(jwtService.parse("exp")).thenThrow(new ExpiredJwtException(null, null, "expired"));
        assertEquals(ErrorCode.AUTH_TOKEN_EXPIRED,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("exp"))).getErrorCode());

        when(jwtService.parse("bad")).thenThrow(new JwtException("invalid"));
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("bad"))).getErrorCode());

        when(jwtService.parse("empty")).thenThrow(new IllegalArgumentException("blank"));
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("empty"))).getErrorCode());
        assertNotNull(expired.value());
    }

    @Test
    void refreshRejectsWrongTypeAndMissingClaims() {
        Claims accessClaims = mockClaims("ACCESS", "jti", "sid", "yashar");
        Claims noJti = mockClaims("REFRESH", null, "sid", "yashar");
        Claims noSid = mockClaims("REFRESH", "jti", null, "yashar");
        Claims noSub = mockClaims("REFRESH", "jti", "sid", null);

        when(jwtService.parse("tok-acc")).thenReturn(accessClaims);
        assertEquals(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("tok-acc"))).getErrorCode());

        when(jwtService.parse("no-jti")).thenReturn(noJti);
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("no-jti"))).getErrorCode());

        when(jwtService.parse("no-sid")).thenReturn(noSid);
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("no-sid"))).getErrorCode());

        when(jwtService.parse("no-sub")).thenReturn(noSub);
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("no-sub"))).getErrorCode());
    }

    @Test
    void refreshHandlesBlacklistedAndStoredRevokedTokens() {
        Claims claims = mockClaims("REFRESH", "jti-1", "sid-1", "yashar");
        when(jwtService.parse("tok")).thenReturn(claims);

        // Blacklisted with REFRESH_ROTATION -> reuse detected
        TokenBlacklist rotatedEntry = new TokenBlacklist();
        rotatedEntry.setAccountId(1L);
        rotatedEntry.setReason(RevokeReason.REFRESH_ROTATION);
        when(tokenBlacklistService.findBlacklistEntry("jti-1")).thenReturn(Optional.of(rotatedEntry));
        assertEquals(ErrorCode.AUTH_REFRESH_REUSED,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("tok"))).getErrorCode());
        verify(tokenBlacklistService).revokeAllInNewTransaction(1L, RevokeReason.REFRESH_REUSE_DETECTED);

        // Blacklisted with LOGOUT -> token revoked
        TokenBlacklist logoutEntry = new TokenBlacklist();
        logoutEntry.setAccountId(1L);
        logoutEntry.setReason(RevokeReason.LOGOUT);
        when(tokenBlacklistService.findBlacklistEntry("jti-1")).thenReturn(Optional.of(logoutEntry));
        assertEquals(ErrorCode.AUTH_TOKEN_REVOKED,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("tok"))).getErrorCode());

        // Not blacklisted, but stored AuthToken is revoked
        when(tokenBlacklistService.findBlacklistEntry("jti-1")).thenReturn(Optional.empty());
        AuthToken revoked = new AuthToken();
        revoked.setAccount(account(1L, true));
        revoked.setRevoked(true);
        revoked.setRevokeReason(RevokeReason.LOGOUT);
        when(authTokenRepository.findByJti("jti-1")).thenReturn(Optional.of(revoked));
        assertEquals(ErrorCode.AUTH_TOKEN_REVOKED,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("tok"))).getErrorCode());
    }

    @Test
    void refreshHandlesMissingAccountDisabledAccountAndSuccess() {
        Claims claims = mockClaims("REFRESH", "jti-1", "sid-1", "yashar");
        when(jwtService.parse("tok")).thenReturn(claims);
        when(tokenBlacklistService.findBlacklistEntry("jti-1")).thenReturn(Optional.empty());

        // Stored present but NOT revoked -> proceeds
        AuthToken active = new AuthToken();
        active.setRevoked(false);
        when(authTokenRepository.findByJti("jti-1")).thenReturn(Optional.of(active));
        when(accountRepository.findByUsername("yashar")).thenReturn(Optional.empty());
        assertEquals(ErrorCode.AUTH_TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> authService.refresh(new RefreshRequest("tok"))).getErrorCode());

        // Stored empty, account disabled -> 403
        when(authTokenRepository.findByJti("jti-1")).thenReturn(Optional.empty());
        when(accountRepository.findByUsername("yashar")).thenReturn(Optional.of(account(1L, false)));
        assertEquals(ErrorCode.AUTH_ACCOUNT_DISABLED,
                assertThrows(ForbiddenException.class, () -> authService.refresh(new RefreshRequest("tok"))).getErrorCode());

        // Success
        Account enabled = account(1L, true);
        when(accountRepository.findByUsername("yashar")).thenReturn(Optional.of(enabled));
        when(tokenService.issuePair(enabled, "sid-1")).thenReturn(authResponse());
        assertEquals(authResponse(), authService.refresh(new RefreshRequest("tok")));
        verify(tokenBlacklistService).revokeSession("sid-1", RevokeReason.REFRESH_ROTATION);
    }

    @Test
    void logoutAndLogoutAllDelegateToBlacklistService() {
        AuthPrincipal p = principal(1L, "sid-1");
        authService.logout(p);
        authService.logoutAll(p);
        verify(tokenBlacklistService).revokeSession("sid-1", RevokeReason.LOGOUT);
        verify(tokenBlacklistService).revokeAll(1L, RevokeReason.LOGOUT_ALL);
    }

    @Test
    void meReturnsAccountOrThrowsNotFound() {
        Account acc = account(1L, true);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(acc));
        assertEquals("yashar", authService.me(principal(1L, "sid-1")).username());

        when(accountRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authService.me(principal(99L, "sid-1")));
    }

    @Test
    void sessionsMarksCurrentSession() {
        AuthToken current = new AuthToken();
        current.setSessionId("sid-1");
        current.setIssuedAt(Instant.now());
        current.setExpiresAt(Instant.now().plusSeconds(100));

        AuthToken other = new AuthToken();
        other.setSessionId("sid-2");
        other.setIssuedAt(Instant.now());
        other.setExpiresAt(Instant.now().plusSeconds(200));

        when(authTokenRepository.findActive(eq(1L), eq(TokenType.REFRESH), any(Instant.class)))
                .thenReturn(List.of(current, other));

        List<SessionResponse> sessions = authService.sessions(principal(1L, "sid-1"));
        assertEquals(2, sessions.size());
        assertTrue(sessions.get(0).current());
        assertFalse(sessions.get(1).current());
    }

    @Test
    void revokeSessionValidatesOwnershipAndRevokes() {
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("missing")).thenReturn(List.of());
        assertEquals(ErrorCode.SESSION_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> authService.revokeSession(principal(1L, "sid-1"), "missing")).getErrorCode());

        AuthToken otherUsersToken = new AuthToken();
        otherUsersToken.setAccount(account(2L, true));
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-other"))
                .thenReturn(List.of(otherUsersToken));
        assertEquals(ErrorCode.SESSION_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> authService.revokeSession(principal(1L, "sid-1"), "sid-other")).getErrorCode());

        AuthToken ownToken = new AuthToken();
        ownToken.setAccount(account(1L, true));
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-2"))
                .thenReturn(List.of(ownToken));
        authService.revokeSession(principal(1L, "sid-1"), "sid-2");
        verify(tokenBlacklistService).blacklist(ownToken, RevokeReason.SESSION_REVOKED);
    }

    @Test
    void changePasswordCoversAllBranches() {
        AuthPrincipal p = principal(1L, "sid-1");
        ChangePasswordRequest req = new ChangePasswordRequest("OldPass1", "NewPass2");

        when(accountRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authService.changePassword(p, req));

        Account acc = account(1L, true);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(acc));
        when(passwordEncoder.matches("OldPass1", "encoded")).thenReturn(false);
        assertEquals(ErrorCode.AUTH_OLD_PASSWORD_WRONG,
                assertThrows(BusinessException.class, () -> authService.changePassword(p, req)).getErrorCode());

        when(passwordEncoder.matches("OldPass1", "encoded")).thenReturn(true);
        when(passwordEncoder.matches("NewPass2", "encoded")).thenReturn(true);
        assertEquals(ErrorCode.AUTH_PASSWORD_SAME,
                assertThrows(BusinessException.class, () -> authService.changePassword(p, req)).getErrorCode());

        when(passwordEncoder.matches("NewPass2", "encoded")).thenReturn(false);
        when(passwordEncoder.encode("NewPass2")).thenReturn("new-hash");
        authService.changePassword(p, req);
        assertEquals("new-hash", acc.getPassword());
        assertNotNull(acc.getPasswordChangedAt());
        verify(accountRepository).save(acc);
        verify(tokenBlacklistService).revokeAll(1L, RevokeReason.PASSWORD_CHANGED);
    }
}
