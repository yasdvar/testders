package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.TransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Employee", description = "İşçi əməliyyatları")
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService employeeService;

    @Operation(summary = "İşçi yarat",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2200) Şöbə tapılmasa; 409 (ERR-2301) işçi artıq var")
    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@RequestBody @Valid EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    @Operation(summary = "İşçini id ilə gətir",
            description = "404 (ERR-2300) İşçi tapılmasa")
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getById(id));
    }

    @Operation(summary = "Şöbənin işçiləri",
            description = "404 (ERR-2200) Şöbə tapılmasa")
    @GetMapping("/department/{departmentId}")
    public ResponseEntity<List<EmployeeResponse>> getByDepartment(@PathVariable Long departmentId) {
        return ResponseEntity.ok(employeeService.getByDepartment(departmentId));
    }

    @Operation(summary = "Maaş aralığına görə işçilər",
            description = "400 (ERR-2302) minimum maaş maksimumdan böyükdür")
    @GetMapping("/salary-range")
    public ResponseEntity<List<EmployeeResponse>> getBySalaryRange(@RequestParam BigDecimal min,
                                                                   @RequestParam BigDecimal max) {
        return ResponseEntity.ok(employeeService.getBySalaryRange(min, max));
    }

    @Operation(summary = "Şöbənin orta maaşı",
            description = "404 (ERR-2200) Şöbə tapılmasa")
    @GetMapping("/department/{id}/average-salary")
    public ResponseEntity<Double> getAverageSalary(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getAverageSalary(id));
    }

    @Operation(summary = "İşçini yenilə",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2300) İşçi tapılmasa; 404 (ERR-2200) Şöbə tapılmasa")
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> update(@PathVariable Long id, @RequestBody @Valid EmployeeRequest request) {
        return ResponseEntity.ok(employeeService.update(id, request));
    }

    @Operation(summary = "İşçini sil",
            description = "404 (ERR-2300) İşçi tapılmasa")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
    @Operation(summary = "İşçini başqa şöbəyə köçür",
            description = "400 (ERR-1000) validasiya; 404 (ERR-2300) İşçi tapılmasa; 404 (ERR-2200) Şöbə tapılmasa; 400 (ERR-2303) faiz müsbət deyil; 409 (ERR-2305) maaş limiti aşılır")
    @PostMapping("/{id}/transfer")
    public ResponseEntity<EmployeeResponse> transfer(@PathVariable Long id,
                                                     @RequestBody @Valid TransferRequest request){
        return ResponseEntity.ok(employeeService.transfer(id,request));

    }
}
