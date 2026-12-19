package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private AuthTokenRepository authTokenRepository;

    @InjectMocks
    private TokenService tokenService;

    @Test
    void issuePairSavesTwoTokensWithJtiOnlyAndReturnsAuthResponse() {
        Account account = new Account();
        account.setId(1L);
        Instant now = Instant.now();
        IssuedToken access = new IssuedToken("acc-val", "jti-acc", TokenType.ACCESS, now, now.plusSeconds(900));
        IssuedToken refresh = new IssuedToken("ref-val", "jti-ref", TokenType.REFRESH, now, now.plusSeconds(604800));

        when(jwtService.generate(account, TokenType.ACCESS, "sid-1")).thenReturn(access);
        when(jwtService.generate(account, TokenType.REFRESH, "sid-1")).thenReturn(refresh);
        when(jwtService.getAccessExpiresInSeconds()).thenReturn(900L);
        when(jwtService.getRefreshExpiresInSeconds()).thenReturn(604800L);

        AuthResponse response = tokenService.issuePair(account, "sid-1");
        assertEquals("Bearer", response.tokenType());
        assertEquals("acc-val", response.accessToken());
        assertEquals(900L, response.accessExpiresIn());
        assertEquals("ref-val", response.refreshToken());
        assertEquals(604800L, response.refreshExpiresIn());

        ArgumentCaptor<AuthToken> captor = ArgumentCaptor.forClass(AuthToken.class);
        verify(authTokenRepository, times(2)).save(captor.capture());
        List<AuthToken> saved = captor.getAllValues();
        assertEquals("jti-acc", saved.get(0).getJti());
        assertEquals(TokenType.ACCESS, saved.get(0).getTokenType());
        assertFalse(saved.get(0).isRevoked());
        assertEquals("jti-ref", saved.get(1).getJti());
        assertEquals(TokenType.REFRESH, saved.get(1).getTokenType());
        assertFalse(saved.get(1).isRevoked());
    }
}
