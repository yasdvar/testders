package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import az.iktex.organization.structure.testders.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Course", description = "Kurs əməliyyatları")
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @Operation(summary = "Kurs yarat",
            description = "400 (ERR-1000) validasiya; 409 (ERR-2101) kurs artıq var")
    @PostMapping
    public ResponseEntity<CourseResponse> create(@RequestBody @Valid CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.create(request));
    }

    @Operation(summary = "Bütün kurslar",
            description = "Xüsusi biznes xətası yoxdur")
    @GetMapping
    public ResponseEntity<List<CourseResponse>> getAll() {
        return ResponseEntity.ok(courseService.getAll());
    }

    @Operation(summary = "Kursu id ilə gətir",
            description = "404 (ERR-2100) Kurs tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<CourseResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getById(id));
    }

    @Operation(summary = "Tələbənin kursları",
            description = "404 (ERR-2000) Tələbə tapılmasa")
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<CourseResponse>> getByStudent(@PathVariable Long studentId) {
        return ResponseEntity.ok(courseService.getByStudent(studentId));
    }

    @Operation(summary = "Kursun tələbələri",
            description = "404 (ERR-2100) Kurs tapılmasa")
    @GetMapping("/{id}/students")
    public ResponseEntity<List<StudentResponse>> getStudents(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getStudents(id));
    }

    @Operation(summary = "Kursdakı tələbə sayı",
            description = "404 (ERR-2100) Kurs tapılmasa")
    @GetMapping("/{id}/students/count")
    public ResponseEntity<Long> countStudents(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.countStudents(id));
    }

    @Operation(summary = "Kursu yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2100) Kurs tapılmasa; 409 (ERR-2102) ad istifadə olunub")
    @PutMapping("/{id}")
    public ResponseEntity<CourseResponse> update(@PathVariable Long id, @RequestBody @Valid CourseRequest request) {
        return ResponseEntity.ok(courseService.update(id, request));
    }

    @Operation(summary = "Kursu sil",
            description = "404 (ERR-2100) Kurs tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Kursu tələbələri ilə gətir",
            description = "404 (ERR-2100) Kurs tapılmasa")
    @GetMapping("/{id}/with-students")
    public ResponseEntity<CourseResponse> getByIdWithStudents(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getByIdWithStudents(id));
    }

    @Operation(summary = "Bütün kursların tutumunu artır",
            description = "Xüsusi biznes xətası yoxdur")
    @PutMapping("/capacity/increase")
    public ResponseEntity<Integer> increaseAllCapacity(@RequestParam Integer delta) {
        return ResponseEntity.ok(courseService.increaseAllCapacity(delta));
    }
}
