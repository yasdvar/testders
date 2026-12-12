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
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final CourseMapper courseMapper;
    private final StudentMapper studentMapper;

    @Transactional
    public CourseResponse create(CourseRequest request) {
        if (courseRepository.existsByTitle(request.title())) {
            throw new AlreadyExistsException(ErrorCode.COURSE_ALREADY_EXISTS);
        }
        Course saved = courseRepository.save(courseMapper.toEntity(request));
        return courseMapper.toResponse(saved);
    }

    public List<CourseResponse> getAll() {
        return courseMapper.toResponseList(courseRepository.findAll());
    }

    public CourseResponse getById(Long id) {
        return courseMapper.toResponse(findCourse(id));
    }

    public List<CourseResponse> getByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId);
        }
        return courseMapper.toResponseList(courseRepository.findAllByStudentsId(studentId));
    }

    public List<StudentResponse> getStudents(Long courseId) {
        findCourse(courseId);
        return studentMapper.toResponseList(studentRepository.findAllByCoursesId(courseId));
    }

    public long countStudents(Long courseId) {
        findCourse(courseId);
        return courseRepository.countByStudentsId(courseId);
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request) {
        Course course = findCourse(id);
        if (courseRepository.existsByTitleAndIdNot(request.title(), id)) {
            throw new AlreadyExistsException(ErrorCode.COURSE_TITLE_USED);
        }
        courseMapper.updateEntity(request, course); // save() yoxdur: dirty checking
        return courseMapper.toResponse(course);
    }

    @Transactional
    public void delete(Long id) {
        Course course = courseRepository.findByIdWithStudents(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND, id));
        // Course inverse (mappedBy) tərəfdir: student_course cədvəlini yalnız owner tərəf (Student.courses) idarə edir.
        // Əlaqəni owner tərəfdən qırmasaq, kurs silinəndə FK (fk_sc_course) pozulur.
        for (Student student : new ArrayList<>(course.getStudents())) {
            student.removeCourse(course);
        }
        courseRepository.delete(course);
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND,id));
    }

    @Transactional(readOnly = true)
    public CourseResponse getByIdWithStudents(Long id){
        Course course=courseRepository.findByIdWithStudents(id).orElseThrow(()->new NotFoundException(ErrorCode.COURSE_NOT_FOUND,id));
        return courseMapper.toResponse(course);

    }
    @Transactional
    public int increaseAllCapacity(int delta){
        return courseRepository.increaseAllCapacity(delta);
    }
}
