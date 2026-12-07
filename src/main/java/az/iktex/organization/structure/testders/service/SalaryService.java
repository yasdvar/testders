package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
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
            throw new IllegalArgumentException("Percent must be positive");
        }
        BigDecimal newSalary=employee.getSalary().multiply(BigDecimal.valueOf(100 + percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (newSalary.compareTo(BigDecimal.valueOf(10000))>0){
            //bu exception xarici tranzaksiyanı rollback-only edir
            throw new IllegalStateException("Salary can not be greater than 10000");
        }
        employee.setSalary(newSalary);
    }


}
