package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.entity.converter.RoleConverter;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import az.iktex.organization.structure.testders.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RefreshRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtProperties;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import az.iktex.organization.structure.testders.service.AuthService;
import az.iktex.organization.structure.testders.service.TokenBlacklistService;
import az.iktex.organization.structure.testders.service.TokenService;
import az.iktex.organization.structure.testders.validation.StrongPasswordValidator;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityUnitTests {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    private Account sampleAccount(Role role) {
        Account account = new Account();
        account.setId(42L);
        account.setUsername("yashar");
        account.setEmail("yashar@school.az");
        account.setPassword("$2a$12$hashedpassword");
        account.setRole(role);
        account.setEnabled(true);
        return account;
    }

    @Test
    void jwtServiceGeneratesExpectedClaimsWithoutSensitiveData() {
        JwtProperties props = new JwtProperties(TEST_SECRET, "school-api",
                Duration.ofMinutes(15), Duration.ofDays(7));
        JwtService jwtService = new JwtService(props);
        Account account = sampleAccount(Role.MANAGER);

        IssuedToken access = jwtService.generate(account, TokenType.ACCESS, "sid-1");
        Claims accessClaims = jwtService.parse(access.value());
        assertEquals("yashar", accessClaims.getSubject());
        assertEquals("sid-1", accessClaims.get("sid", String.class));
        assertEquals("ACCESS", accessClaims.get("type", String.class));
        assertEquals("MANAGER", accessClaims.get("role", String.class));
        assertEquals("school-api", accessClaims.getIssuer());
        assertNotNull(accessClaims.getId());
        assertNull(accessClaims.get("email"));
        assertNull(accessClaims.get("password"));

        IssuedToken refresh = jwtService.generate(account, TokenType.REFRESH, "sid-1");
        Claims refreshClaims = jwtService.parse(refresh.value());
        assertEquals("REFRESH", refreshClaims.get("type", String.class));
        assertNull(refreshClaims.get("role"));
        assertNull(refreshClaims.get("email"));
    }

    @Test
    void jwtServiceRejectsExpiredAndWrongIssuerTokens() {
        JwtService expiredService = new JwtService(new JwtProperties(
                TEST_SECRET, "school-api", Duration.ofSeconds(-5), Duration.ofDays(1)));
        IssuedToken expired = expiredService.generate(sampleAccount(Role.USER), TokenType.ACCESS, "sid-exp");
        assertThrows(ExpiredJwtException.class, () -> expiredService.parse(expired.value()));

        JwtService otherIssuerService = new JwtService(new JwtProperties(
                TEST_SECRET, "other-api", Duration.ofMinutes(15), Duration.ofDays(7)));
        JwtService validService = new JwtService(new JwtProperties(
                TEST_SECRET, "school-api", Duration.ofMinutes(15), Duration.ofDays(7)));
        IssuedToken wrongIssuerToken = otherIssuerService.generate(sampleAccount(Role.USER), TokenType.ACCESS, "sid-2");
        assertThrows(JwtException.class, () -> validService.parse(wrongIssuerToken.value()));
    }

    @Test
    void strongPasswordValidatorChecksComplexity() {
        StrongPasswordValidator validator = new StrongPasswordValidator();
        assertTrue(validator.isValid(null, null));
        assertTrue(validator.isValid("Test1234", null));
        assertFalse(validator.isValid("short1A", null));
        assertFalse(validator.isValid("alllowercase1", null));
        assertFalse(validator.isValid("ALLUPPERCASE1", null));
        assertFalse(validator.isValid("NoDigitsHere", null));
    }

    @Test
    void roleConverterMapsBothDirections() {
        RoleConverter converter = new RoleConverter();
        assertEquals(1, converter.convertToDatabaseColumn(Role.ADMIN));
        assertEquals(2, converter.convertToDatabaseColumn(Role.MANAGER));
        assertEquals(3, converter.convertToDatabaseColumn(Role.USER));
        assertEquals(Role.ADMIN, converter.convertToEntityAttribute(1));
        assertEquals(Role.MANAGER, converter.convertToEntityAttribute(2));
        assertEquals(Role.USER, converter.convertToEntityAttribute(3));
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
    }

    @Test
    void sensitiveDtosMaskSecretsInToString() {
        RegisterRequest register = new RegisterRequest("user1", "u@school.az", "SecretPass1");
        LoginRequest login = new LoginRequest("user1", "SecretPass1");
        RefreshRequest refresh = new RefreshRequest("eyJhbGciOiJIUzI1NiJ9.refresh");
        ChangePasswordRequest change = new ChangePasswordRequest("OldPass1", "NewPass2");
        AuthResponse auth = new AuthResponse("Bearer", "eyJaccess", 900, "eyJrefresh", 604800);
        IssuedToken issued = new IssuedToken("eyJraw", "jti-1", TokenType.ACCESS,
                Instant.now(), Instant.now().plusSeconds(900));

        assertFalse(register.toString().contains("SecretPass1"));
        assertFalse(login.toString().contains("SecretPass1"));
        assertFalse(refresh.toString().contains("eyJ"));
        assertFalse(change.toString().contains("OldPass1"));
        assertFalse(change.toString().contains("NewPass2"));
        assertFalse(auth.toString().contains("eyJ"));
        assertFalse(issued.toString().contains("eyJraw"));
    }

    @Test
    void blacklistServiceSkipsExpiredAndUpdatesCacheImmediately() {
        AuthTokenRepository authTokenRepo = mock(AuthTokenRepository.class);
        TokenBlacklistRepository blacklistRepo = mock(TokenBlacklistRepository.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));

        TokenBlacklistService service = new TokenBlacklistService(authTokenRepo, blacklistRepo, txManager);

        Account account = sampleAccount(Role.USER);
        AuthToken expired = new AuthToken();
        expired.setJti("jti-expired");
        expired.setAccount(account);
        expired.setTokenType(TokenType.ACCESS);
        expired.setExpiresAt(Instant.now().minusSeconds(10));
        service.blacklist(expired, RevokeReason.LOGOUT);
        assertTrue(expired.isRevoked());
        verify(blacklistRepo, never()).saveAndFlush(any());

        AuthToken active = new AuthToken();
        active.setJti("jti-active");
        active.setAccount(account);
        active.setTokenType(TokenType.ACCESS);
        active.setExpiresAt(Instant.now().plusSeconds(300));
        when(blacklistRepo.existsByJti("jti-active")).thenReturn(false);

        // Cache-ə false kimi yazılır
        assertFalse(service.isBlacklisted("jti-active"));
        // Blacklist-ə düşən kimi cache dərhal true olur (DB-ə təkrar getmir)
        service.blacklist(active, RevokeReason.LOGOUT);
        assertTrue(service.isBlacklisted("jti-active"));
        verify(blacklistRepo, times(1)).saveAndFlush(any(TokenBlacklist.class));
        verify(blacklistRepo, times(2)).existsByJti("jti-active");
    }

    @Test
    void refreshReuseDetectionRevokesAllInNewTransactionAndThrows2706() {
        AccountRepository accountRepo = mock(AccountRepository.class);
        AuthTokenRepository authTokenRepo = mock(AuthTokenRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuthenticationManager authManager = mock(AuthenticationManager.class);
        JwtService jwtService = new JwtService(new JwtProperties(
                TEST_SECRET, "school-api", Duration.ofMinutes(15), Duration.ofDays(7)));
        TokenService tokenService = mock(TokenService.class);
        TokenBlacklistService blacklistService = mock(TokenBlacklistService.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);

        AuthService authService = new AuthService(accountRepo, authTokenRepo, encoder,
                authManager, jwtService, tokenService, blacklistService, txManager);

        Account account = sampleAccount(Role.USER);
        IssuedToken refreshToken = jwtService.generate(account, TokenType.REFRESH, "sid-reuse");

        TokenBlacklist entry = new TokenBlacklist();
        entry.setJti(refreshToken.jti());
        entry.setAccountId(account.getId());
        entry.setReason(RevokeReason.REFRESH_ROTATION);
        when(blacklistService.findBlacklistEntry(refreshToken.jti())).thenReturn(Optional.of(entry));

        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> authService.refresh(new RefreshRequest(refreshToken.value())));
        assertEquals(ErrorCode.AUTH_REFRESH_REUSED, ex.getErrorCode());
        verify(blacklistService).revokeAllInNewTransaction(account.getId(), RevokeReason.REFRESH_REUSE_DETECTED);
    }
}
