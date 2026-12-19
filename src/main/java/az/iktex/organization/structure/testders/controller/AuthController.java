package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RefreshRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.response.SessionResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Auth", description = "Autentifikasiya və sessiya əməliyyatları")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Yeni hesab qeydiyyatı",
            description = "Həmişə USER rolu ilə yaradır. 400 (ERR-1000) validasiya; 409 (ERR-2711/2712) username/email artıq mövcuddur")
    @SecurityRequirements()
    @PostMapping("/register")
    public ResponseEntity<AccountResponse> register(@RequestBody @Valid RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Operation(summary = "Sistemə giriş (login)",
            description = "401 (ERR-2701) yanlış login/şifrə; 403 (ERR-2708) deaktiv hesab; 423 (ERR-2709) hesab bloklanıb")
    @SecurityRequirements()
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Token yeniləmə (refresh + rotation)",
            description = "401 (ERR-2702/2703/2704/2705/2706) token xətası və ya reuse detection")
    @SecurityRequirements()
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestBody @Valid RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @Operation(summary = "Cari sessiyadan çıxış (logout)")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthPrincipal principal) {
        authService.logout(principal);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Bütün cihazlardan çıxış (logout-all)")
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(@AuthenticationPrincipal AuthPrincipal principal) {
        authService.logoutAll(principal);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cari hesab məlumatları")
    @GetMapping("/me")
    public ResponseEntity<AccountResponse> me(@AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(authService.me(principal));
    }

    @Operation(summary = "Aktiv sessiyaların siyahısı")
    @GetMapping("/sessions")
    public ResponseEntity<List<SessionResponse>> sessions(@AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(authService.sessions(principal));
    }

    @Operation(summary = "Konkret sessiyanı ləğv et",
            description = "404 (ERR-2716) sessiya tapılmadı və ya başqa istifadəçiyə məxsusdur")
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> revokeSession(@AuthenticationPrincipal AuthPrincipal principal,
                                              @PathVariable String sessionId) {
        authService.revokeSession(principal, sessionId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Şifrəni dəyiş",
            description = "400 (ERR-2713) köhnə şifrə yanlışdır; 400 (ERR-2714) yeni şifrə köhnə ilə eynidir")
    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthPrincipal principal,
                                               @RequestBody @Valid ChangePasswordRequest request) {
        authService.changePassword(principal, request);
        return ResponseEntity.noContent().build();
    }
}
