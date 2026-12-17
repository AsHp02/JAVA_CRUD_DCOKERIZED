package com.ems.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ems.dto.EmployeeRequest;
import com.ems.dto.EmployeeResponse;
import com.ems.entity.Employee;
import com.ems.exception.DuplicateEmailException;
import com.ems.exception.EmployeeNotFoundException;
import com.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    @Test
    void createEmployeeNormalizesFieldsAndSaves() {
        EmployeeRequest request = new EmployeeRequest(
                "  Alice Johnson  ",
                "  Alice.Johnson@Example.COM ",
                "  Engineering ",
                new BigDecimal("92000.50")
        );

        when(employeeRepository.existsByEmailIgnoreCase("alice.johnson@example.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });

        EmployeeResponse response = employeeService.createEmployee(request);

        assertEquals(1L, response.getId());
        assertEquals("Alice Johnson", response.getName());
        assertEquals("alice.johnson@example.com", response.getEmail());
        assertEquals("Engineering", response.getDepartment());
        assertEquals(new BigDecimal("92000.50"), response.getSalary());
        assertNotNull(response.getCreatedAt());
    }

    @Test
    void createEmployeeThrowsOnDuplicateEmail() {
        EmployeeRequest request = new EmployeeRequest(
                "Alice",
                "alice@example.com",
                "Engineering",
                new BigDecimal("80000.00")
        );
        when(employeeRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> employeeService.createEmployee(request));
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void getAllEmployeesReturnsSortedList() {
        Employee emp = new Employee("Bob", "bob@example.com", "Finance", new BigDecimal("70000.00"));
        emp.setId(2L);
        when(employeeRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))).thenReturn(List.of(emp));

        List<EmployeeResponse> employees = employeeService.getAllEmployees();

        assertEquals(1, employees.size());
        assertEquals("Bob", employees.get(0).getName());
    }

    @Test
    void getEmployeeByIdThrowsWhenNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EmployeeNotFoundException.class, () -> employeeService.getEmployeeById(99L));
    }

    @Test
    void updateEmployeeThrowsOnEmailConflictWithAnotherRecord() {
        Employee existing = new Employee("Bob", "bob@example.com", "Finance", new BigDecimal("70000.00"));
        existing.setId(1L);
        EmployeeRequest request = new EmployeeRequest(
                "Bob",
                "taken@example.com",
                "Finance",
                new BigDecimal("75000.00")
        );

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot("taken@example.com", 1L)).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> employeeService.updateEmployee(1L, request));
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void deleteEmployeeDeletesExistingEmployee() {
        Employee existing = new Employee("Bob", "bob@example.com", "Finance", new BigDecimal("70000.00"));
        existing.setId(1L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));

        employeeService.deleteEmployee(1L);

        verify(employeeRepository).delete(existing);
    }
}
