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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final TokenBlacklistService tokenBlacklistService;

    @Transactional(readOnly = true)
    public List<AccountResponse> getAll(Role role) {
        List<Account> accounts = role == null
                ? accountRepository.findAll()
                : accountRepository.findAllByRole(role);
        return accounts.stream().map(AccountResponse::from).toList();
    }

    @Transactional
    public AccountResponse changeRole(Long id, Role newRole, AuthPrincipal admin) {
        assertNotSelf(id, admin);
        Account account = findAccount(id);
        account.setRole(newRole);
        Account saved = accountRepository.save(account);
        // Rol dəyişəndə köhnə tokenlər ləğv olunur ki, istifadəçi yeni rolla token alsın
        tokenBlacklistService.revokeAll(saved.getId(), RevokeReason.ADMIN_REVOKE);
        return AccountResponse.from(saved);
    }

    @Transactional
    public AccountResponse disable(Long id, AuthPrincipal admin) {
        assertNotSelf(id, admin);
        Account account = findAccount(id);
        account.setEnabled(false);
        Account saved = accountRepository.save(account);
        tokenBlacklistService.revokeAll(saved.getId(), RevokeReason.ACCOUNT_DISABLED);
        return AccountResponse.from(saved);
    }

    @Transactional
    public AccountResponse enable(Long id) {
        Account account = findAccount(id);
        account.setEnabled(true);
        return AccountResponse.from(accountRepository.save(account));
    }

    @Transactional
    public void revokeTokens(Long id) {
        Account account = findAccount(id);
        tokenBlacklistService.revokeAll(account.getId(), RevokeReason.ADMIN_REVOKE);
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND, id));
    }

    private void assertNotSelf(Long targetId, AuthPrincipal admin) {
        if (admin != null && targetId.equals(admin.accountId())) {
            throw new BusinessException(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        }
    }
}
