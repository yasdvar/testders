package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import az.iktex.organization.structure.testders.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "User", description = "İstifadəçi və pasport əməliyyatları")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;



    @Operation(summary = "İstifadəçi yarat",
            description = "400 (ERR-1000) validasiya; 409 (ERR-2601) istifadəçi artıq var")
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@RequestBody @Valid UserRequest userRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(userRequest));

    }
    @Operation(summary = "İstifadəçini id ilə gətir",
            description = "404 (ERR-2600) İstifadəçi tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getById(@PathVariable Long id){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getById(id));

    }

    @Operation(summary = "İstifadəçini email ilə gətir",
            description = "404 (ERR-2600) İstifadəçi tapılmasa")
    @GetMapping("/by-email")
    public ResponseEntity<UserResponse> getByEmail(@RequestParam String email){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getByEmail(email));
    }

    @Operation(summary = "Bütün istifadəçilər",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAll (@RequestParam(required = false) Gender gender){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getAll(gender));
    }

    @Operation(summary = "Pasportu olmayan istifadəçilər",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping("/without-passport")
    public ResponseEntity<List<UserResponse>> getWithoutPassport(){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getWithoutPassport());
    }
    @Operation(summary = "İstifadəçini yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2600) İstifadəçi tapılmasa; 409 (ERR-2602) email istifadə olunub")
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id,@RequestBody @Valid UserRequest userRequest){
        return ResponseEntity.status(HttpStatus.OK).body(userService.update(id, userRequest));
    }

    @Operation(summary = "İstifadəçini sil",
            description = "404 (ERR-2600) İstifadəçi tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void>deleteUser(@PathVariable Long id){
        userService.delete(id);
        return ResponseEntity.noContent().build();

    }

    @Operation(summary = "Pasport əlavə et",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2600) İstifadəçi tapılmasa; 409 (ERR-2603) pasport artıq var; 409 (ERR-2605) seriya istifadə olunub")
    @PostMapping("/{id}/passport")
    public ResponseEntity<PassportResponse>  addPassport(@PathVariable Long id, @RequestBody @Valid PassportRequest passportRequest){
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.addPassport(id,passportRequest));
    }


    @Operation(summary = "Pasportu gətir",
            description = "404 (ERR-2600) İstifadəçi tapılmasa; 404 (ERR-2604) pasport tapılmasa")
    @GetMapping("/{id}/passport")
    public ResponseEntity<PassportResponse> getPassport(@PathVariable Long id){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getPassport(id));
    }

    @Operation(summary = "Pasportu sil",
            description = "404 (ERR-2600) İstifadəçi tapılmasa; 404 (ERR-2604) pasport tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/passport")
    public ResponseEntity<Void>deletePassport(@PathVariable Long id){
        userService.deletePassport(id);
        return ResponseEntity.noContent().build();
    }
}