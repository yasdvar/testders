package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class TokenBlacklistService {

    private final AuthTokenRepository authTokenRepository;
    private final TokenBlacklistRepository blacklistRepository;
    private final TransactionTemplate requiresNewTx;

    // Bonus (+5): isBlacklisted(jti) nəticəsini 1 dəqiqəlik Caffeine cache-də saxlayırıq.
    // Token blacklist-ə düşən kimi cache-də dərhal TRUE yazılır.
    private final Cache<String, Boolean> blacklistCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(1))
            .maximumSize(100_000)
            .build();

    public TokenBlacklistService(AuthTokenRepository authTokenRepository,
                                 TokenBlacklistRepository blacklistRepository,
                                 PlatformTransactionManager transactionManager) {
        this.authTokenRepository = authTokenRepository;
        this.blacklistRepository = blacklistRepository;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(blacklistCache.get(jti, blacklistRepository::existsByJti));
    }

    public Optional<TokenBlacklist> findBlacklistEntry(String jti) {
        return blacklistRepository.findByJti(jti);
    }

    @Transactional
    public void blacklist(AuthToken token, RevokeReason reason) {
        Instant now = Instant.now();

        if (!token.isRevoked()) {
            token.setRevoked(true);
            token.setRevokedAt(now);
            token.setRevokeReason(reason);
            authTokenRepository.save(token);
        }

        // Müddəti artıq bitmiş tokeni blacklist cədvəlinə yazmağa ehtiyac yoxdur
        if (!token.getExpiresAt().isAfter(now)) {
            return;
        }

        String jti = token.getJti();
        if (blacklistRepository.existsByJti(jti)) {
            blacklistCache.put(jti, Boolean.TRUE);
            return;
        }

        Long accountId = token.getAccount().getId();
        insertBlacklistEntrySafely(jti, accountId, token, reason);
        blacklistCache.put(jti, Boolean.TRUE);
    }

    // Paralel iki logout eyni jti-ni yazmağa çalışsa DataIntegrityViolationException xarici
    // tranzaksiyanı zədələməsin deyə REQUIRES_NEW daxilində icra edib uduruq (idempotent).
    private void insertBlacklistEntrySafely(String jti,
                                            Long accountId,
                                            AuthToken token,
                                            RevokeReason reason) {
        try {
            requiresNewTx.executeWithoutResult(status -> {
                TokenBlacklist entry = new TokenBlacklist();
                entry.setJti(jti);
                entry.setAccountId(accountId);
                entry.setTokenType(token.getTokenType());
                entry.setReason(reason);
                entry.setExpiresAt(token.getExpiresAt());
                blacklistRepository.saveAndFlush(entry);
            });
        } catch (DataIntegrityViolationException ex) {
            log.debug("Token jti={} is already blacklisted (concurrent revoke)", jti);
        }
    }

    @Transactional
    public void revokeSession(String sessionId, RevokeReason reason) {
        List<AuthToken> tokens = authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId);
        tokens.forEach(token -> blacklist(token, reason));
    }

    @Transactional
    public void revokeAll(Long accountId, RevokeReason reason) {
        revokeAllInternal(accountId, reason);
    }

    // Reuse detection zamanı exception atılanda rollback olmaması üçün müstəqil tranzaksiya
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllInNewTransaction(Long accountId, RevokeReason reason) {
        revokeAllInternal(accountId, reason);
    }

    private void revokeAllInternal(Long accountId, RevokeReason reason) {
        List<AuthToken> tokens = authTokenRepository.findAllByAccountIdAndRevokedFalse(accountId);
        tokens.forEach(token -> blacklist(token, reason));
    }
}
