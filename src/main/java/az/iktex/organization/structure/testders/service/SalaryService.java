package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.springframework.transaction.annotation.Propagation.REQUIRED;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalaryService {
    private  final EmployeeRepository employeeRepository;



    @Transactional(propagation = REQUIRED)
    public void raise(Employee employee, Integer percent){

        if (percent==null || percent<=0){
            throw new InvalidRequestException(ErrorCode.EMPLOYEE_PERCENT_MUST_BE_POSITIVE);
        }
        BigDecimal newSalary=employee.getSalary().multiply(BigDecimal.valueOf(100 + percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (newSalary.compareTo(BigDecimal.valueOf(10000))>0){
            //bu exception xarici tranzaksiyanı rollback-only edir
            throw new BusinessException(ErrorCode.EMPLOYEE_SALARY_CANNOT_BE_GREATER_THAN_10000);
        }
        employee.setSalary(newSalary);
    }


}
