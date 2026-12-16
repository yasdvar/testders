package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Hidden;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.SalaryReportResponse;
import az.iktex.organization.structure.testders.service.IsolationDemoService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Hidden
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/isolation")
public class IsolationDemoController {
    private final IsolationDemoService isolationDemoService;

    // D1: non-repeatable read
    @GetMapping("/departments/{id}/salary-report")
    public SalaryReportResponse salaryReport(@PathVariable Long id,
                                             @RequestParam Isolation isolation,
                                             @RequestParam(defaultValue = "0") long delayMs) {
        validateDelay(delayMs);
        // switch burada olmalıdır (servisin içində yox), yoxsa self-invocation olar
        return switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.salaryReportReadCommitted(id, delayMs);
            case REPEATABLE_READ -> isolationDemoService.salaryReportRepeatableRead(id, delayMs);
            case SERIALIZABLE -> isolationDemoService.salaryReportSerializable(id, delayMs);
            case READ_UNCOMMITTED -> isolationDemoService.salaryReportReadUncommitted(id, delayMs);
            default -> throw new InvalidRequestException(ErrorCode.INVALID_PARAMETER_VALUE, "isolation", isolation);
        };
    }

    // D2: lost update
    @PostMapping("/employees/{id}/raise")
    public EmployeeResponse raise(@PathVariable Long id,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam Isolation isolation,
                                  @RequestParam(defaultValue = "0") long delayMs) {
        if (amount.signum() <= 0) {
            throw new InvalidRequestException(ErrorCode.INVALID_PARAMETER_VALUE, "amount", amount);
        }
        validateDelay(delayMs);
        return switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.raiseReadCommitted(id, amount, delayMs);
            case REPEATABLE_READ -> isolationDemoService.raiseRepeatableRead(id, amount, delayMs);
            default -> throw new InvalidRequestException(ErrorCode.INVALID_PARAMETER_VALUE, "isolation", isolation);
        };
    }

    // D3: write skew
    @PostMapping("/courses/{courseId}/enroll/{studentId}")
    public Map<String, Object> enroll(@PathVariable Long courseId,
                                      @PathVariable Long studentId,
                                      @RequestParam Isolation isolation,
                                      @RequestParam(defaultValue = "0") long delayMs) {
        validateDelay(delayMs);
        return switch (isolation) {
            case REPEATABLE_READ -> isolationDemoService.enrollRepeatableRead(courseId, studentId, delayMs);
            case SERIALIZABLE -> isolationDemoService.enrollSerializable(courseId, studentId, delayMs);
            default -> throw new InvalidRequestException(ErrorCode.INVALID_PARAMETER_VALUE, "isolation", isolation);
        };
    }

    private void validateDelay(long delayMs) {
        if (delayMs < 0 || delayMs > 60_000) {
            throw new InvalidRequestException(ErrorCode.INVALID_PARAMETER_VALUE, "delayMs", delayMs);
        }
    }
}