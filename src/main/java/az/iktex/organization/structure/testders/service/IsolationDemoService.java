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
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class IsolationDemoService {
    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    //D1: Non-repeatable read

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SalaryReportResponse salaryReportReadCommitted(Long departmentId, long delayMs) {
        return buildSalaryReport(departmentId, delayMs, Isolation.READ_COMMITTED);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public SalaryReportResponse salaryReportRepeatableRead(Long departmentId, long delayMs) {
        return buildSalaryReport(departmentId, delayMs, Isolation.REPEATABLE_READ);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public SalaryReportResponse salaryReportSerializable(Long departmentId, long delayMs) {
        return buildSalaryReport(departmentId, delayMs, Isolation.SERIALIZABLE);
    }

    // PostgreSQL-də READ_UNCOMMITTED əslində READ_COMMITTED kimi işləyir
    @Transactional(isolation = Isolation.READ_UNCOMMITTED)
    public SalaryReportResponse salaryReportReadUncommitted(Long departmentId, long delayMs) {
        return buildSalaryReport(departmentId, delayMs, Isolation.READ_UNCOMMITTED);
    }

    private SalaryReportResponse buildSalaryReport(Long departmentId, long delayMs, Isolation isolation) {
        // ENTITY yox, AGGREGATE (avg) sorğusu istifadə edirik. Entity oxusaq, ikinci dəfə
        // first-level cache (persistence context) onu bazaya getmədən qaytarardı və
        // non-repeatable read gizlənərdi. avg isə hər dəfə bazaya gedir.
        Double first = employeeRepository.findAverageSalaryByDepartmentId(departmentId);

        sleep(delayMs); // bu müddətdə başqa tranzaksiya maaşı dəyişir və commit edir

        Double second = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        return new SalaryReportResponse(first, second, isolation.name());
    }

    //D2: Lost update

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse raiseReadCommitted(Long employeeId, BigDecimal amount, long delayMs) {
        return doRaise(employeeId, amount, delayMs);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public EmployeeResponse raiseRepeatableRead(Long employeeId, BigDecimal amount, long delayMs) {
        return doRaise(employeeId, amount, delayMs);
    }

    private EmployeeResponse doRaise(Long employeeId, BigDecimal amount, long delayMs) {
        // 1) Oxuyuruq. REPEATABLE_READ-də snapshot məhz bu SELECT-də götürülür.
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, employeeId));

        sleep(delayMs); // bu müddətdə ikinci sorğu da eyni köhnə maaşı oxuyur

        // 2) Yazırıq. save() yoxdur: dirty checking UPDATE-i commit anında göndərir.
        // Hibernate "salary + amount" yox, Java-da hesablanmış MÜTLƏQ dəyəri yazır
        // (UPDATE ... SET salary = 3100), buna görə READ_COMMITTED-də update itir.
        employee.setSalary(employee.getSalary().add(amount));
        return employeeMapper.toResponse(employee);
    }

    //D3: Write skew

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String, Object> enrollRepeatableRead(Long courseId, Long studentId, long delayMs) {
        return doEnroll(courseId, studentId, delayMs, Isolation.REPEATABLE_READ);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Map<String, Object> enrollSerializable(Long courseId, Long studentId, long delayMs) {
        return doEnroll(courseId, studentId, delayMs, Isolation.SERIALIZABLE);
    }

    private Map<String, Object> doEnroll(Long courseId, Long studentId, long delayMs, Isolation isolation) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId));
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId));

        // sayı yoxlayırıq (capacity = 1). İki tranzaksiya da burada 0 görür
        long count = studentRepository.countByCoursesId(courseId);

        sleep(delayMs); // bu müddətdə ikinci tələbə də eyni yoxlamadan keçir

        if (count >= course.getCapacity()) {
            throw new BusinessException(ErrorCode.COURSE_FULL);
        }

        // İki tranzaksiya FƏRQLİ student_course sətri yazır, eyni sətrə toxunmurlar.
        // Ona görə REPEATABLE_READ konflikt görmür və kurs tutumu aşılır (write skew).
        // SERIALIZABLE isə oxuma/yazma asılılığını görüb birini ləğv edir.
        student.getCourses().add(course);

        return Map.of(
                "courseId", courseId,
                "studentId", studentId,
                "countBefore", count,
                "isolation", isolation.name()
        );
    }

    // ortaq

    private void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }
}