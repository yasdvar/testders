package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void reserveSeatThrowsWhenCourseNotFound() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.COURSE_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> enrollmentService.reserveSeat(99L)).getErrorCode());
    }

    @Test
    void reserveSeatThrowsWhenCourseIsFull() {
        Course course = new Course();
        course.setCapacity(2);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseRepository.countStudentsById(1L)).thenReturn(2);

        assertEquals(ErrorCode.COURSE_FULL,
                assertThrows(BusinessException.class, () -> enrollmentService.reserveSeat(1L)).getErrorCode());
    }

    @Test
    void reserveSeatSucceedsWhenCapacityAvailable() {
        Course course = new Course();
        course.setCapacity(2);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseRepository.countStudentsById(1L)).thenReturn(1);

        enrollmentService.reserveSeat(1L);
    }
}
