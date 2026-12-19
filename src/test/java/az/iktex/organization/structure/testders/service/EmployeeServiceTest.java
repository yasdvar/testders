package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.TransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private SalaryService salaryService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private EmployeeService employeeService;

    private final EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2000), 1L);
    private final EmployeeResponse response = new EmployeeResponse(10L, "Ali", "Aliyev", BigDecimal.valueOf(2000), 1L, "IT");

    private Department department(Long id) {
        Department d = new Department();
        d.setId(id);
        d.setName("Dept" + id);
        return d;
    }

    private Employee employee(Long id, Department dept) {
        Employee e = new Employee();
        e.setId(id);
        e.setName("Ali");
        e.setSurname("Aliyev");
        e.setSalary(BigDecimal.valueOf(2000));
        e.setDepartment(dept);
        return e;
    }

    @Test
    void createCoversDeptNotFoundDuplicateAndSuccess() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> employeeService.create(request)).getErrorCode());

        Department dept = department(1L);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Aliyev", 1L)).thenReturn(true);
        assertEquals(ErrorCode.EMPLOYEE_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> employeeService.create(request)).getErrorCode());

        Employee emp = employee(10L, null);
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Aliyev", 1L)).thenReturn(false);
        when(employeeMapper.toEntity(request)).thenReturn(emp);
        when(employeeRepository.save(emp)).thenReturn(emp);
        when(employeeMapper.toResponse(emp)).thenReturn(response);

        assertEquals(response, employeeService.create(request));
        assertEquals(dept, emp.getDepartment());
    }

    @Test
    void getByIdAndGetByDepartment() {
        Employee emp = employee(10L, department(1L));
        when(employeeRepository.findByIdWithDepartment(10L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(response);
        assertEquals(response, employeeService.getById(10L));

        when(employeeRepository.findByIdWithDepartment(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> employeeService.getById(99L)).getErrorCode());

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L)));
        when(employeeRepository.findAllByDepartmentId(1L)).thenReturn(List.of(emp));
        when(employeeMapper.toResponseList(List.of(emp))).thenReturn(List.of(response));
        assertEquals(List.of(response), employeeService.getByDepartment(1L));
    }

    @Test
    void getBySalaryRangeValidatesMinMax() {
        assertEquals(ErrorCode.EMPLOYEE_SALARY_RANGE,
                assertThrows(InvalidRequestException.class,
                        () -> employeeService.getBySalaryRange(BigDecimal.TEN, BigDecimal.ONE)).getErrorCode());

        Employee emp = employee(10L, department(1L));
        when(employeeRepository.findAllBySalaryBetween(BigDecimal.ONE, BigDecimal.TEN)).thenReturn(List.of(emp));
        when(employeeMapper.toResponseList(List.of(emp))).thenReturn(List.of(response));
        assertEquals(List.of(response), employeeService.getBySalaryRange(BigDecimal.ONE, BigDecimal.TEN));
    }

    @Test
    void getAverageSalaryHandlesNullAndValue() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L)));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(null);
        assertEquals(0.0, employeeService.getAverageSalary(1L));

        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1500.5);
        assertEquals(1500.5, employeeService.getAverageSalary(1L));
    }

    @Test
    void updateCoversNotFoundSameDeptAndChangedDept() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> employeeService.update(99L, request));

        Department dept1 = department(1L);
        Employee emp = employee(10L, dept1);
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(response);
        assertEquals(response, employeeService.update(10L, request));
        verify(employeeMapper).updateEntity(request, emp);

        Department dept2 = department(2L);
        EmployeeRequest moveReq = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 2L);
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(dept2));
        employeeService.update(10L, moveReq);
        assertEquals(dept2, emp.getDepartment());
    }

    @Test
    void deleteRemovesEmployeeOrThrowsNotFound() {
        Employee emp = employee(10L, department(1L));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(emp));
        employeeService.delete(10L);
        verify(employeeRepository).delete(emp);

        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> employeeService.delete(99L));
    }

    @Test
    void transferLogsSuccessAndFailureAudits() {
        TransferRequest transferReq = new TransferRequest(2L, 10);
        Department targetDept = department(2L);
        Employee emp = employee(10L, department(1L));

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(emp));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(targetDept));
        when(employeeMapper.toResponse(emp)).thenReturn(response);
        assertEquals(response, employeeService.transfer(10L, transferReq));
        verify(salaryService).raise(emp, 10);
        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(10L), eq(AuditStatus.SUCCESS), anyString());

        doThrow(new BusinessException(ErrorCode.EMPLOYEE_SALARY_CANNOT_BE_GREATER_THAN_10000))
                .when(salaryService).raise(emp, 10);
        assertThrows(BusinessException.class, () -> employeeService.transfer(10L, transferReq));
        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(10L), eq(AuditStatus.FAILED), anyString());

        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> employeeService.transfer(99L, transferReq));
        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(99L), eq(AuditStatus.FAILED), anyString());
    }
}
