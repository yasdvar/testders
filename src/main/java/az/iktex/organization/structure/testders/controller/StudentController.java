package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.StudentRequest;
import az.iktex.organization.structure.testders.response.StudentResponse;
import az.iktex.organization.structure.testders.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Student", description = "Tələbə əməliyyatları")
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {
    private final StudentService studentService;

    @Operation(summary = "Tələbə yarat",
            description = "400 (ERR-1000) validasiya")
    @PostMapping
    public ResponseEntity<StudentResponse> create(@RequestBody @Valid StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.create(request));
    }

    @Operation(summary = "Tələbəni id ilə gətir",
            description = "404 (ERR-2000) Tələbə tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getById(id));
    }

    @Operation(summary = "Bütün tələbələr",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<StudentResponse>> getAll() {
        return ResponseEntity.ok(studentService.getAll());
    }

    @Operation(summary = "Kursu olmayan tələbələr",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping("/without-courses")
    public ResponseEntity<List<StudentResponse>> getWithoutCourses() {
        return ResponseEntity.ok(studentService.getWithoutCourses());
    }

    @Operation(summary = "Tələbəni yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2000) Tələbə tapılmasa")
    @PutMapping("/{id}")
    public ResponseEntity<StudentResponse> update(@PathVariable Long id, @RequestBody @Valid StudentRequest request) {
        return ResponseEntity.ok(studentService.update(id, request));
    }

    @Operation(summary = "Tələbəni sil",
            description = "404 (ERR-2000) Tələbə tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Tələbəni kursa yaz",
            description = "404 (ERR-2000) Tələbə tapılmasa; 404 (ERR-2100) Kurs tapılmasa; 409 (ERR-2001) artıq yazılıb; 409 (ERR-2103) kurs doludur")
    @PostMapping("/{studentId}/courses/{courseId}")
    public ResponseEntity<StudentResponse> enroll(@PathVariable Long studentId, @PathVariable Long courseId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.enroll(studentId, courseId));
    }

    @Operation(summary = "Tələbəni kursdan çıxar",
            description = "404 (ERR-2000) Tələbə tapılmasa; 404 (ERR-2100) Kurs tapılmasa; 409 (ERR-2002) kursa yazılmayıb")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{studentId}/courses/{courseId}")
    public ResponseEntity<Void> unenroll(@PathVariable Long studentId, @PathVariable Long courseId) {
        studentService.unenroll(studentId, courseId);
        return ResponseEntity.noContent().build();
    }
}
