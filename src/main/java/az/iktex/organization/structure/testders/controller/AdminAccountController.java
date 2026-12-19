package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.request.ChangeRoleRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin Accounts", description = "Admin hesab idarəetməsi")
@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AccountService accountService;

    @Operation(summary = "Hesabların siyahısı", description = "role parametri verilsə filter tətbiq olunur")
    @GetMapping
    public ResponseEntity<List<AccountResponse>> getAll(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(accountService.getAll(role));
    }

    @Operation(summary = "Hesabın rolunu dəyiş",
            description = "404 (ERR-2710) hesab tapılmadı; 409 (ERR-2715) admin öz rolunu dəyişə bilməz")
    @PatchMapping("/{id}/role")
    public ResponseEntity<AccountResponse> changeRole(@PathVariable Long id,
                                                      @RequestBody @Valid ChangeRoleRequest request,
                                                      @AuthenticationPrincipal AuthPrincipal admin) {
        return ResponseEntity.ok(accountService.changeRole(id, request.role(), admin));
    }

    @Operation(summary = "Hesabı deaktiv et",
            description = "404 (ERR-2710) hesab tapılmadı; 409 (ERR-2715) admin özünü deaktiv edə bilməz")
    @PatchMapping("/{id}/disable")
    public ResponseEntity<AccountResponse> disable(@PathVariable Long id,
                                                   @AuthenticationPrincipal AuthPrincipal admin) {
        return ResponseEntity.ok(accountService.disable(id, admin));
    }

    @Operation(summary = "Hesabı aktiv et",
            description = "404 (ERR-2710) hesab tapılmadı")
    @PatchMapping("/{id}/enable")
    public ResponseEntity<AccountResponse> enable(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.enable(id));
    }

    @Operation(summary = "Hesabın bütün tokenlərini ləğv et",
            description = "404 (ERR-2710) hesab tapılmadı")
    @PostMapping("/{id}/revoke-tokens")
    public ResponseEntity<Void> revokeTokens(@PathVariable Long id) {
        accountService.revokeTokens(id);
        return ResponseEntity.noContent().build();
    }
}
