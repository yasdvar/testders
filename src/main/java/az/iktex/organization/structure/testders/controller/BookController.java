package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.BookRequest;
import az.iktex.organization.structure.testders.response.BookResponse;
import az.iktex.organization.structure.testders.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Book", description = "Kitab əməliyyatları")
@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    @Operation(summary = "Kitab yarat",
            description = "400 (ERR-1000) validasiya; 409 (ERR-2501) kitab artıq var")
    @PostMapping
    public ResponseEntity<BookResponse> create(@RequestBody @Valid BookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.create(request));
    }

    @Operation(summary = "Kitabı id ilə gətir",
            description = "404 (ERR-2500) Kitab tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.getById(id));
    }

    @Operation(summary = "Bütün kitablar",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<BookResponse>> getAll(@RequestParam(required = false) String title) {
        return ResponseEntity.ok(bookService.getAll(title));
    }

    @Operation(summary = "Verilən qiymətdən ucuz kitablar",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping("/cheaper-than")
    public ResponseEntity<List<BookResponse>> getCheaperThan(@RequestParam BigDecimal price) {
        return ResponseEntity.ok(bookService.getCheaperThan(price));
    }

    @Operation(summary = "Kitabı yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2500) Kitab tapılmasa; 409 (ERR-2501) kitab artıq var")
    @PutMapping("/{id}")
    public ResponseEntity<BookResponse> update(@PathVariable Long id, @RequestBody @Valid BookRequest request) {
        return ResponseEntity.ok(bookService.update(id, request));
    }

    @Operation(summary = "Kitabı sil",
            description = "404 (ERR-2500) Kitab tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Kitaba müəllif əlavə et",
            description = "404 (ERR-2500) Kitab tapılmasa; 404 (ERR-2400) Müəllif tapılmasa; 409 (ERR-2502) müəllif artıq əlavə edilib")
    @PostMapping("/{bookId}/authors/{authorId}")
    public ResponseEntity<BookResponse> addAuthor(@PathVariable Long bookId, @PathVariable Long authorId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.addAuthor(bookId, authorId));
    }

    @Operation(summary = "Müəllifi kitabdan çıxar",
            description = "404 (ERR-2503) müəllif bu kitaba bağlı deyil")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{bookId}/authors/{authorId}")
    public ResponseEntity<Void> removeAuthor(@PathVariable Long bookId, @PathVariable Long authorId) {
        bookService.removeAuthor(bookId, authorId);
        return ResponseEntity.noContent().build();
    }
}
