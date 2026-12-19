package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.DepartmentRequest;
import az.iktex.organization.structure.testders.response.DepartmentResponse;
import az.iktex.organization.structure.testders.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Department", description = "Şöbə əməliyyatları")
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {
    private final DepartmentService departmentService;

    @Operation(summary = "Şöbə yarat",
            description = "400 (ERR-1000) validasiya; 409 (ERR-2201) şöbə artıq var")
    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@RequestBody  @Valid DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentService.create(request));
    }

    @Operation(summary = "Şöbəni id ilə gətir",
            description = "404 (ERR-2200) Şöbə tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getById(id));
    }

    @Operation(summary = "Bütün şöbələr",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAll() {
        return ResponseEntity.ok(departmentService.getAll());
    }

    @Operation(summary = "İşçisi olmayan şöbələr",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping("/without-employees")
    public ResponseEntity<List<DepartmentResponse>> getWithoutEmployees() {
        return ResponseEntity.ok(departmentService.getWithoutEmployees());
    }

    @Operation(summary = "Şöbəni yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2200) Şöbə tapılmasa; 409 (ERR-2201) bu adda şöbə var")
    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponse> update(@PathVariable Long id, @RequestBody @Valid DepartmentRequest request) {
        return ResponseEntity.ok(departmentService.update(id, request));
    }

    @Operation(summary = "Şöbəni sil",
            description = "404 (ERR-2200) Şöbə tapılmasa; 409 (ERR-2203) şöbədə işçi var")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
