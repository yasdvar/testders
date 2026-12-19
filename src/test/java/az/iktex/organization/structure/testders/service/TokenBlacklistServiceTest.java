package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private AuthTokenRepository authTokenRepository;
    @Mock
    private TokenBlacklistRepository blacklistRepository;
    @Mock
    private PlatformTransactionManager transactionManager;

    private TokenBlacklistService service;

    @BeforeEach
    void setUp() {
        service = new TokenBlacklistService(authTokenRepository, blacklistRepository, transactionManager);
    }

    private AuthToken token(String jti, Instant expiresAt, boolean revoked) {
        Account account = new Account();
        account.setId(1L);
        AuthToken t = new AuthToken();
        t.setJti(jti);
        t.setAccount(account);
        t.setTokenType(TokenType.ACCESS);
        t.setExpiresAt(expiresAt);
        t.setRevoked(revoked);
        return t;
    }

    @Test
    void isBlacklistedCachesResultAndFindBlacklistEntryDelegates() {
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);
        assertFalse(service.isBlacklisted("jti-1"));
        // Cache hit does not call repository again
        assertFalse(service.isBlacklisted("jti-1"));
        verify(blacklistRepository, times(1)).existsByJti("jti-1");

        TokenBlacklist entry = new TokenBlacklist();
        when(blacklistRepository.findByJti("jti-2")).thenReturn(Optional.of(entry));
        assertEquals(Optional.of(entry), service.findBlacklistEntry("jti-2"));
    }

    @Test
    void blacklistHandlesRevokedExpiredExistingAndConcurrentDuplicate() {
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));

        // Already revoked and expired -> does not save AuthToken again, does not insert blacklist
        AuthToken alreadyRevokedExpired = token("jti-rev-exp", Instant.now().minusSeconds(60), true);
        service.blacklist(alreadyRevokedExpired, RevokeReason.LOGOUT);
        verify(authTokenRepository, never()).save(alreadyRevokedExpired);
        verify(blacklistRepository, never()).saveAndFlush(any());

        // Not revoked yet and already in blacklist table -> updates AuthToken, skips insert, caches TRUE
        AuthToken alreadyBlacklisted = token("jti-exists", Instant.now().plusSeconds(300), false);
        when(blacklistRepository.existsByJti("jti-exists")).thenReturn(true);
        service.blacklist(alreadyBlacklisted, RevokeReason.LOGOUT);
        assertTrue(alreadyBlacklisted.isRevoked());
        verify(authTokenRepository).save(alreadyBlacklisted);
        verify(blacklistRepository, never()).saveAndFlush(any());
        assertTrue(service.isBlacklisted("jti-exists"));

        // New active token -> saves AuthToken, inserts TokenBlacklist, caches TRUE
        AuthToken active = token("jti-new", Instant.now().plusSeconds(300), false);
        when(blacklistRepository.existsByJti("jti-new")).thenReturn(false);
        service.blacklist(active, RevokeReason.LOGOUT);
        verify(blacklistRepository).saveAndFlush(any(TokenBlacklist.class));
        assertTrue(service.isBlacklisted("jti-new"));

        // Concurrent DataIntegrityViolationException is swallowed safely
        AuthToken concurrent = token("jti-dup", Instant.now().plusSeconds(300), false);
        when(blacklistRepository.existsByJti("jti-dup")).thenReturn(false);
        when(blacklistRepository.saveAndFlush(any(TokenBlacklist.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));
        service.blacklist(concurrent, RevokeReason.LOGOUT);
        assertTrue(service.isBlacklisted("jti-dup"));
    }

    @Test
    void revokeSessionRevokeAllAndRevokeAllInNewTransaction() {
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        AuthToken t1 = token("jti-s1", Instant.now().plusSeconds(300), false);
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-1")).thenReturn(List.of(t1));
        service.revokeSession("sid-1", RevokeReason.LOGOUT);
        assertTrue(t1.isRevoked());

        AuthToken t2 = token("jti-a1", Instant.now().plusSeconds(300), false);
        when(authTokenRepository.findAllByAccountIdAndRevokedFalse(1L)).thenReturn(List.of(t2));
        service.revokeAll(1L, RevokeReason.LOGOUT_ALL);
        assertTrue(t2.isRevoked());

        AuthToken t3 = token("jti-a2", Instant.now().plusSeconds(300), false);
        when(authTokenRepository.findAllByAccountIdAndRevokedFalse(2L)).thenReturn(List.of(t3));
        service.revokeAllInNewTransaction(2L, RevokeReason.REFRESH_REUSE_DETECTED);
        assertTrue(t3.isRevoked());
    }
}
