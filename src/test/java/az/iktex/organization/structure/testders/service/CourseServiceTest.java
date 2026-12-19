package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.CourseMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private CourseService courseService;

    private final CourseRequest request = new CourseRequest("Java", 6, "Teacher");
    private final CourseResponse response = new CourseResponse(1L, "Java", 6, "Teacher");

    @Test
    void createSavesOrThrowsAlreadyExists() {
        Course course = new Course();
        when(courseRepository.existsByTitle("Java")).thenReturn(false);
        when(courseMapper.toEntity(request)).thenReturn(course);
        when(courseRepository.save(course)).thenReturn(course);
        when(courseMapper.toResponse(course)).thenReturn(response);
        assertEquals(response, courseService.create(request));

        when(courseRepository.existsByTitle("Java")).thenReturn(true);
        assertEquals(ErrorCode.COURSE_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> courseService.create(request)).getErrorCode());
    }

    @Test
    void getAllAndGetByIdAndGetByIdWithStudents() {
        Course course = new Course();
        when(courseRepository.findAll()).thenReturn(List.of(course));
        when(courseMapper.toResponseList(List.of(course))).thenReturn(List.of(response));
        assertEquals(List.of(response), courseService.getAll());

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseMapper.toResponse(course)).thenReturn(response);
        assertEquals(response, courseService.getById(1L));

        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> courseService.getById(99L)).getErrorCode());

        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));
        assertEquals(response, courseService.getByIdWithStudents(1L));

        when(courseRepository.findByIdWithStudents(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> courseService.getByIdWithStudents(99L)).getErrorCode());
    }

    @Test
    void getByStudentAndGetStudentsAndCountStudents() {
        when(studentRepository.existsById(99L)).thenReturn(false);
        assertEquals(ErrorCode.STUDENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> courseService.getByStudent(99L)).getErrorCode());

        Course course = new Course();
        when(studentRepository.existsById(1L)).thenReturn(true);
        when(courseRepository.findAllByStudentsId(1L)).thenReturn(List.of(course));
        when(courseMapper.toResponseList(List.of(course))).thenReturn(List.of(response));
        assertEquals(List.of(response), courseService.getByStudent(1L));

        Student student = new Student();
        StudentResponse studentResp = new StudentResponse(1L, "Ali", "Aliyev", 20, Set.of());
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findAllByCoursesId(1L)).thenReturn(List.of(student));
        when(studentMapper.toResponseList(List.of(student))).thenReturn(List.of(studentResp));
        assertEquals(List.of(studentResp), courseService.getStudents(1L));

        when(courseRepository.countByStudentsId(1L)).thenReturn(3L);
        assertEquals(3L, courseService.countStudents(1L));
    }

    @Test
    void updateCoversSuccessDuplicateAndNotFound() {
        Course course = new Course();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(false);
        when(courseMapper.toResponse(course)).thenReturn(response);
        assertEquals(response, courseService.update(1L, request));
        verify(courseMapper).updateEntity(request, course);

        when(courseRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(true);
        assertEquals(ErrorCode.COURSE_TITLE_USED,
                assertThrows(AlreadyExistsException.class, () -> courseService.update(1L, request)).getErrorCode());

        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> courseService.update(99L, request));
    }

    @Test
    void deleteRemovesLinksFromStudentsAndDeletesCourse() {
        when(courseRepository.findByIdWithStudents(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> courseService.delete(99L)).getErrorCode());

        Course emptyCourse = new Course();
        emptyCourse.setStudents(new HashSet<>());
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(emptyCourse));
        courseService.delete(1L);
        verify(courseRepository).delete(emptyCourse);

        Course courseWithStudent = new Course();
        Student student = new Student();
        student.addCourse(courseWithStudent);
        when(courseRepository.findByIdWithStudents(2L)).thenReturn(Optional.of(courseWithStudent));
        courseService.delete(2L);
        assertTrue(courseWithStudent.getStudents().isEmpty());
        assertTrue(student.getCourses().isEmpty());
        verify(courseRepository).delete(courseWithStudent);
    }

    @Test
    void increaseAllCapacityDelegatesToRepository() {
        when(courseRepository.increaseAllCapacity(5)).thenReturn(4);
        assertEquals(4, courseService.increaseAllCapacity(5));
    }
}
