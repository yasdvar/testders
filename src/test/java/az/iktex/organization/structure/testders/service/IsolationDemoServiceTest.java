package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.SalaryReportResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IsolationDemoServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private IsolationDemoService isolationDemoService;

    @Test
    void salaryReportsCoverAllIsolationLevels() {
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(1000.0, 1200.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1100.0);

        SalaryReportResponse rc = isolationDemoService.salaryReportReadCommitted(1L, 0);
        assertEquals(1000.0, rc.firstAvg());
        assertEquals(1200.0, rc.secondAvg());
        assertEquals("READ_COMMITTED", rc.isolation());

        SalaryReportResponse rr = isolationDemoService.salaryReportRepeatableRead(1L, 0);
        assertEquals("REPEATABLE_READ", rr.isolation());

        SalaryReportResponse ser = isolationDemoService.salaryReportSerializable(1L, 0);
        assertEquals("SERIALIZABLE", ser.isolation());

        SalaryReportResponse ru = isolationDemoService.salaryReportReadUncommitted(1L, 0);
        assertEquals("READ_UNCOMMITTED", ru.isolation());
    }

    @Test
    void raiseCoversBothIsolationLevelsAndNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND,
                assertThrows(NotFoundException.class,
                        () -> isolationDemoService.raiseReadCommitted(99L, BigDecimal.TEN, 0)).getErrorCode());

        Employee emp = new Employee();
        emp.setSalary(BigDecimal.valueOf(1000));
        EmployeeResponse resp = new EmployeeResponse(1L, "Ali", "Aliyev", BigDecimal.valueOf(1100), 1L, "IT");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(resp);

        assertEquals(resp, isolationDemoService.raiseReadCommitted(1L, BigDecimal.valueOf(100), 0));
        assertEquals(BigDecimal.valueOf(1100), emp.getSalary());

        isolationDemoService.raiseRepeatableRead(1L, BigDecimal.valueOf(50), 0);
        assertEquals(BigDecimal.valueOf(1150), emp.getSalary());
    }

    @Test
    void enrollCoversNotFoundFullAndBothIsolationLevels() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class,
                        () -> isolationDemoService.enrollRepeatableRead(99L, 1L, 0)).getErrorCode());

        Course course = new Course();
        course.setCapacity(1);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.STUDENT_NOT_FOUND,
                assertThrows(NotFoundException.class,
                        () -> isolationDemoService.enrollRepeatableRead(1L, 99L, 0)).getErrorCode());

        Student student = new Student();
        student.setCourses(new HashSet<>());
        when(studentRepository.findById(2L)).thenReturn(Optional.of(student));
        when(studentRepository.countByCoursesId(1L)).thenReturn(1L);
        assertEquals(ErrorCode.COURSE_FULL,
                assertThrows(BusinessException.class,
                        () -> isolationDemoService.enrollRepeatableRead(1L, 2L, 0)).getErrorCode());

        when(studentRepository.countByCoursesId(1L)).thenReturn(0L);
        Map<String, Object> rrResult = isolationDemoService.enrollRepeatableRead(1L, 2L, 0);
        assertEquals("REPEATABLE_READ", rrResult.get("isolation"));
        assertTrue(student.getCourses().contains(course));

        Map<String, Object> serResult = isolationDemoService.enrollSerializable(1L, 2L, 0);
        assertEquals("SERIALIZABLE", serResult.get("isolation"));
        assertEquals(0L, serResult.get("countBefore"));
    }

    @Test
    void sleepRestoresInterruptAndThrowsInternalError() {
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1000.0);
        Thread.currentThread().interrupt();
        try {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> isolationDemoService.salaryReportReadCommitted(1L, 5000));
            assertEquals(ErrorCode.INTERNAL_ERROR, ex.getErrorCode());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
