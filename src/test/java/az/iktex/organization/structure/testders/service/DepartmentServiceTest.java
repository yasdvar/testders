package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.request.DepartmentRequest;
import az.iktex.organization.structure.testders.response.DepartmentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    private final DepartmentRequest request = new DepartmentRequest("IT", "Baku", "+994501234567");
    private final DepartmentResponse response = new DepartmentResponse(1L, "IT", "Baku", "+994501234567", List.of());

    @Test
    void createSavesOrThrowsAlreadyExists() {
        Department dept = new Department();
        when(departmentRepository.existsByName("IT")).thenReturn(false);
        when(departmentMapper.toEntity(request)).thenReturn(dept);
        when(departmentRepository.save(dept)).thenReturn(dept);
        when(departmentMapper.toResponse(dept)).thenReturn(response);
        assertEquals(response, departmentService.create(request));

        when(departmentRepository.existsByName("IT")).thenReturn(true);
        assertEquals(ErrorCode.DEPARTMENT_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> departmentService.create(request)).getErrorCode());
    }

    @Test
    void getByIdGetAllAndGetWithoutEmployees() {
        Department dept = new Department();
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.of(dept));
        when(departmentMapper.toDetailResponse(dept)).thenReturn(response);
        assertEquals(response, departmentService.getById(1L));

        when(departmentRepository.findByIdWithEmployees(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> departmentService.getById(99L)).getErrorCode());

        when(departmentRepository.findAll()).thenReturn(List.of(dept));
        when(departmentRepository.findAllWithoutEmployees()).thenReturn(List.of(dept));
        when(departmentMapper.toResponseList(List.of(dept))).thenReturn(List.of(response));
        assertEquals(List.of(response), departmentService.getAll());
        assertEquals(List.of(response), departmentService.getWithoutEmployees());
    }

    @Test
    void updateCoversSuccessDuplicateAndNotFound() {
        Department dept = new Department();
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(departmentRepository.existsByNameAndIdNot("IT", 1L)).thenReturn(false);
        when(departmentMapper.toResponse(dept)).thenReturn(response);
        assertEquals(response, departmentService.update(1L, request));
        verify(departmentMapper).updateEntity(request, dept);

        when(departmentRepository.existsByNameAndIdNot("IT", 1L)).thenReturn(true);
        assertEquals(ErrorCode.DEPARTMENT_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> departmentService.update(1L, request)).getErrorCode());

        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> departmentService.update(99L, request));
    }

    @Test
    void deleteCoversNotFoundHasEmployeesAndSuccess() {
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> departmentService.delete(99L)).getErrorCode());

        Department dept = new Department();
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(departmentRepository.hasEmployees(1L)).thenReturn(true);
        assertEquals(ErrorCode.DEPARTMENT_HAS_EMPLOYEES,
                assertThrows(BusinessException.class, () -> departmentService.delete(1L)).getErrorCode());

        when(departmentRepository.hasEmployees(1L)).thenReturn(false);
        departmentService.delete(1L);
        verify(departmentRepository).delete(dept);
    }
}
