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
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {
    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        if (departmentRepository.existsByName(request.name())) {
            throw new AlreadyExistsException(ErrorCode.DEPARTMENT_ALREADY_EXISTS);
        }
        Department saved = departmentRepository.save(departmentMapper.toEntity(request));
        return departmentMapper.toResponse(saved);
    }

    // İşçilər ilə birlikdə (JOIN FETCH)
    public DepartmentResponse getById(Long id) {
        Department department = departmentRepository.findByIdWithEmployees(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));
        return departmentMapper.toDetailResponse(department);
    }

    // İşçilərsiz
    public List<DepartmentResponse> getAll() {
        return departmentMapper.toResponseList(departmentRepository.findAll());
    }

    public List<DepartmentResponse> getWithoutEmployees() {
        return departmentMapper.toResponseList(departmentRepository.findAllWithoutEmployees());
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DEPARTMENT_NAME_USED));
        if (departmentRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new AlreadyExistsException(ErrorCode.DEPARTMENT_ALREADY_EXISTS);
        }
        departmentMapper.updateEntity(request, department); // save() yoxdur: dirty checking
        return departmentMapper.toResponse(department);
    }

    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));
        // cascade ALL olduğu üçün silsək işçilər də silinərdi, ona görə əvvəlcədən qarşısını alırıq
        if (departmentRepository.hasEmployees(id)) {
            throw new BusinessException(ErrorCode.DEPARTMENT_HAS_EMPLOYEES);
        }
        departmentRepository.delete(department);
    }
}
