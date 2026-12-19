package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String BEARER = "Bearer";

    private final JwtService jwtService;
    private final AuthTokenRepository authTokenRepository;

    @Transactional
    public AuthResponse issuePair(Account account, String sessionId) {
        IssuedToken access = jwtService.generate(account, TokenType.ACCESS, sessionId);
        IssuedToken refresh = jwtService.generate(account, TokenType.REFRESH, sessionId);

        authTokenRepository.save(toEntity(account, sessionId, access));
        authTokenRepository.save(toEntity(account, sessionId, refresh));

        return new AuthResponse(
                BEARER,
                access.value(),
                jwtService.getAccessExpiresInSeconds(),
                refresh.value(),
                jwtService.getRefreshExpiresInSeconds()
        );
    }

    private AuthToken toEntity(Account account, String sessionId, IssuedToken issued) {
        AuthToken entity = new AuthToken();
        entity.setJti(issued.jti());
        entity.setSessionId(sessionId);
        entity.setTokenType(issued.type());
        entity.setAccount(account);
        entity.setIssuedAt(issued.issuedAt());
        entity.setExpiresAt(issued.expiresAt());
        entity.setRevoked(false);
        return entity;
    }
}
