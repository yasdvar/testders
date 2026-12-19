package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @InjectMocks
    private AccountService accountService;

    private Account account(Long id, Role role, boolean enabled) {
        Account acc = new Account();
        acc.setId(id);
        acc.setUsername("user" + id);
        acc.setEmail("user" + id + "@school.az");
        acc.setRole(role);
        acc.setEnabled(enabled);
        acc.setCreatedAt(Instant.now());
        return acc;
    }

    private AuthPrincipal adminPrincipal(Long id) {
        return new AuthPrincipal(id, "admin", Role.ADMIN, "jti-1", "sid-1");
    }

    @Test
    void getAllReturnsAllWhenRoleIsNullAndFilteredWhenRoleProvided() {
        Account a1 = account(1L, Role.ADMIN, true);
        Account a2 = account(2L, Role.USER, true);
        when(accountRepository.findAll()).thenReturn(List.of(a1, a2));
        when(accountRepository.findAllByRole(Role.USER)).thenReturn(List.of(a2));

        List<AccountResponse> all = accountService.getAll(null);
        assertEquals(2, all.size());

        List<AccountResponse> users = accountService.getAll(Role.USER);
        assertEquals(1, users.size());
        assertEquals(Role.USER, users.getFirst().role());
    }

    @Test
    void changeRoleUpdatesRoleAndRevokesTokens() {
        Account target = account(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(target));
        when(accountRepository.save(target)).thenReturn(target);

        AccountResponse response = accountService.changeRole(2L, Role.MANAGER, adminPrincipal(1L));
        assertEquals(Role.MANAGER, response.role());
        verify(tokenBlacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    @Test
    void changeRoleAllowsNullAdminPrincipal() {
        Account target = account(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(target));
        when(accountRepository.save(target)).thenReturn(target);

        AccountResponse response = accountService.changeRole(2L, Role.MANAGER, null);
        assertEquals(Role.MANAGER, response.role());
        verify(tokenBlacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    @Test
    void changeRoleThrowsOnSelfModification() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> accountService.changeRole(1L, Role.USER, adminPrincipal(1L)));
        assertEquals(ErrorCode.ACCOUNT_SELF_MODIFICATION, ex.getErrorCode());
    }

    @Test
    void changeRoleThrowsWhenNotFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());
        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> accountService.changeRole(99L, Role.MANAGER, adminPrincipal(1L)));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void disableSetsEnabledFalseAndRevokesTokens() {
        Account target = account(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(target));
        when(accountRepository.save(target)).thenReturn(target);

        AccountResponse response = accountService.disable(2L, adminPrincipal(1L));
        assertFalse(response.enabled());
        verify(tokenBlacklistService).revokeAll(2L, RevokeReason.ACCOUNT_DISABLED);
    }

    @Test
    void disableThrowsOnSelfModification() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> accountService.disable(1L, adminPrincipal(1L)));
        assertEquals(ErrorCode.ACCOUNT_SELF_MODIFICATION, ex.getErrorCode());
    }

    @Test
    void enableSetsEnabledTrue() {
        Account target = account(2L, Role.USER, false);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(target));
        when(accountRepository.save(target)).thenReturn(target);

        AccountResponse response = accountService.enable(2L);
        assertTrue(response.enabled());
    }

    @Test
    void enableThrowsWhenNotFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> accountService.enable(99L));
    }

    @Test
    void revokeTokensRevokesAllWhenAccountExists() {
        Account target = account(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(target));

        accountService.revokeTokens(2L);
        verify(tokenBlacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    @Test
    void revokeTokensThrowsWhenNotFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> accountService.revokeTokens(99L));
    }
}
