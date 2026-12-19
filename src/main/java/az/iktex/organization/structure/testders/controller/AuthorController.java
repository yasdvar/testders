package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.AuthorRequest;
import az.iktex.organization.structure.testders.response.AuthorResponse;
import az.iktex.organization.structure.testders.response.BookResponse;
import az.iktex.organization.structure.testders.service.AuthorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Author", description = "Müəllif əməliyyatları")
@RestController
@RequestMapping("/api/authors")
@RequiredArgsConstructor
public class AuthorController {
    private final AuthorService authorService;

    @Operation(summary = "Müəllif yarat",
            description = "400 (ERR-1000) validasiya; 409 (ERR-2401) müəllif artıq var")
    @PostMapping
    public ResponseEntity<AuthorResponse> create(@RequestBody @Valid AuthorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authorService.create(request));
    }

    @Operation(summary = "Müəllifi id ilə gətir",
            description = "404 (ERR-2400) Müəllif tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<AuthorResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(authorService.getById(id));
    }

    @Operation(summary = "Bütün müəlliflər",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<AuthorResponse>> getAll(@RequestParam(required = false) String country) {
        return ResponseEntity.ok(authorService.getAll(country));
    }

    @Operation(summary = "Kitabı olmayan müəlliflər",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping("/without-books")
    public ResponseEntity<List<AuthorResponse>> getWithoutBooks() {
        return ResponseEntity.ok(authorService.getWithoutBooks());
    }

    @Operation(summary = "Müəllifin kitabları",
            description = "404 (ERR-2400) Müəllif tapılmasa")
    @GetMapping("/{id}/books")
    public ResponseEntity<List<BookResponse>> getBooks(@PathVariable Long id) {
        return ResponseEntity.ok(authorService.getBooks(id));
    }

    @Operation(summary = "Müəllifi yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2400) Müəllif tapılmasa; 409 (ERR-2401) müəllif artıq var")
    @PutMapping("/{id}")
    public ResponseEntity<AuthorResponse> update(@PathVariable Long id, @RequestBody @Valid AuthorRequest request) {
        return ResponseEntity.ok(authorService.update(id, request));
    }

    @Operation(summary = "Müəllifi sil",
            description = "404 (ERR-2400) Müəllif tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
