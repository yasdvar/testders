package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private SalaryService salaryService;

    @Test
    void raiseRejectsNullOrNonPositivePercent() {
        Employee emp = new Employee();
        emp.setSalary(BigDecimal.valueOf(1000));

        assertEquals(ErrorCode.EMPLOYEE_PERCENT_MUST_BE_POSITIVE,
                assertThrows(InvalidRequestException.class, () -> salaryService.raise(emp, null)).getErrorCode());
        assertEquals(ErrorCode.EMPLOYEE_PERCENT_MUST_BE_POSITIVE,
                assertThrows(InvalidRequestException.class, () -> salaryService.raise(emp, 0)).getErrorCode());
        assertEquals(ErrorCode.EMPLOYEE_PERCENT_MUST_BE_POSITIVE,
                assertThrows(InvalidRequestException.class, () -> salaryService.raise(emp, -5)).getErrorCode());
    }

    @Test
    void raiseRejectsSalaryAboveLimit() {
        Employee emp = new Employee();
        emp.setSalary(BigDecimal.valueOf(9500));

        assertEquals(ErrorCode.EMPLOYEE_SALARY_CANNOT_BE_GREATER_THAN_10000,
                assertThrows(BusinessException.class, () -> salaryService.raise(emp, 10)).getErrorCode());
    }

    @Test
    void raiseCalculatesNewSalaryWithHalfUpRounding() {
        Employee emp = new Employee();
        emp.setSalary(new BigDecimal("1000.00"));
        salaryService.raise(emp, 15);
        assertEquals(new BigDecimal("1150.00"), emp.getSalary());
    }
}
