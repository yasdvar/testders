package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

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
}
