package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.StudentRequest;
import az.iktex.organization.structure.testders.response.StudentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentMapper studentMapper;
    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private StudentService studentService;

    private final StudentRequest request = new StudentRequest("Ali", "Aliyev", 20);
    private final StudentResponse response = new StudentResponse(1L, "Ali", "Aliyev", 20, Set.of());

    @Test
    void createGetAllGetWithoutCoursesGetByIdUpdateAndDelete() {
        Student student = new Student();
        when(studentMapper.toEntity(request)).thenReturn(student);
        when(studentRepository.save(student)).thenReturn(student);
        when(studentMapper.toResponse(student)).thenReturn(response);
        assertEquals(response, studentService.create(request));

        when(studentRepository.findAll()).thenReturn(List.of(student));
        when(studentRepository.findAllWithoutCourses()).thenReturn(List.of(student));
        when(studentMapper.toResponseList(List.of(student))).thenReturn(List.of(response));
        assertEquals(List.of(response), studentService.getAll());
        assertEquals(List.of(response), studentService.getWithoutCourses());

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(studentMapper.toDetailResponse(student)).thenReturn(response);
        assertEquals(response, studentService.getById(1L));
        when(studentRepository.findByIdWithCourses(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.STUDENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> studentService.getById(99L)).getErrorCode());

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        assertEquals(response, studentService.update(1L, request));
        verify(studentMapper).updateEntity(request, student);
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> studentService.update(99L, request));

        studentService.delete(1L);
        verify(studentRepository).delete(student);
        assertThrows(NotFoundException.class, () -> studentService.delete(99L));
    }

    @Test
    void enrollCoversAllBranches() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.STUDENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> studentService.enroll(99L, 2L)).getErrorCode());

        Student student = new Student();
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> studentService.enroll(1L, 99L)).getErrorCode());

        Course course = new Course();
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(true);
        assertEquals(ErrorCode.STUDENT_ALREADY_ENROLLED,
                assertThrows(AlreadyExistsException.class, () -> studentService.enroll(1L, 2L)).getErrorCode());

        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(false);
        when(studentMapper.toDetailResponse(student)).thenReturn(response);
        assertEquals(response, studentService.enroll(1L, 2L));
        verify(enrollmentService).reserveSeat(2L);
        assertTrue(student.getCourses().contains(course));
    }

    @Test
    void unenrollCoversAllBranches() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.STUDENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> studentService.unenroll(99L, 2L)).getErrorCode());

        Student student = new Student();
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> studentService.unenroll(1L, 99L)).getErrorCode());

        Course course = new Course();
        student.addCourse(course);
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(false);
        assertEquals(ErrorCode.STUDENT_NOT_ENROLLED,
                assertThrows(BusinessException.class, () -> studentService.unenroll(1L, 2L)).getErrorCode());

        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(true);
        studentService.unenroll(1L, 2L);
        assertFalse(student.getCourses().contains(course));
    }
}
