package com.ems.controller;

import com.ems.dto.EmployeeRequest;
import com.ems.dto.EmployeeResponse;
import com.ems.exception.DuplicateEmailException;
import com.ems.exception.EmployeeNotFoundException;
import com.ems.service.EmployeeService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EmployeeWebController {

    private final EmployeeService employeeService;

    public EmployeeWebController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/employees";
    }

    @GetMapping("/employees")
    public String listEmployees(
            @RequestParam(name = "q", required = false) String query,
            Model model) {
        List<EmployeeResponse> allEmployees = employeeService.getAllEmployees();
        String trimmedQuery = query == null ? "" : query.trim();

        List<EmployeeResponse> filteredEmployees = trimmedQuery.isEmpty()
                ? allEmployees
                : allEmployees.stream()
                        .filter(employee -> matchesQuery(employee, trimmedQuery))
                        .toList();

        BigDecimal totalPayroll = allEmployees.stream()
                .map(EmployeeResponse::getSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageSalary = allEmployees.isEmpty()
                ? BigDecimal.ZERO
                : totalPayroll.divide(BigDecimal.valueOf(allEmployees.size()), 2, RoundingMode.HALF_UP);

        long departmentCount = allEmployees.stream()
                .map(employee -> employee.getDepartment().toLowerCase(Locale.ROOT))
                .distinct()
                .count();

        model.addAttribute("employees", filteredEmployees);
        model.addAttribute("query", trimmedQuery);
        model.addAttribute("totalEmployees", allEmployees.size());
        model.addAttribute("departmentCount", departmentCount);
        model.addAttribute("totalPayroll", totalPayroll);
        model.addAttribute("averageSalary", averageSalary);
        return "employees/list";
    }

    @GetMapping("/employees/new")
    public String showCreateForm(Model model) {
        model.addAttribute("employeeForm", new EmployeeRequest());
        model.addAttribute("isEdit", false);
        model.addAttribute("formAction", "/employees");
        return "employees/form";
    }

    @PostMapping("/employees")
    public String createEmployee(
            @Valid @ModelAttribute("employeeForm") EmployeeRequest employeeForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, false, null);
            return "employees/form";
        }

        try {
            EmployeeResponse created = employeeService.createEmployee(employeeForm);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Employee '" + created.getName() + "' was added successfully."
            );
            return "redirect:/employees";
        } catch (DuplicateEmailException ex) {
            bindingResult.rejectValue("email", "duplicate.email", ex.getMessage());
            prepareFormModel(model, false, null);
            return "employees/form";
        }
    }

    @GetMapping("/employees/{id}/edit")
    public String showEditForm(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes,
            Model model) {
        try {
            EmployeeResponse existing = employeeService.getEmployeeById(id);
            EmployeeRequest form = new EmployeeRequest(
                    existing.getName(),
                    existing.getEmail(),
                    existing.getDepartment(),
                    existing.getSalary()
            );
            model.addAttribute("employeeForm", form);
            prepareFormModel(model, true, id);
            return "employees/form";
        } catch (EmployeeNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/employees";
        }
    }

    @PostMapping("/employees/{id}")
    public String updateEmployee(
            @PathVariable Long id,
            @Valid @ModelAttribute("employeeForm") EmployeeRequest employeeForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            prepareFormModel(model, true, id);
            return "employees/form";
        }

        try {
            EmployeeResponse updated = employeeService.updateEmployee(id, employeeForm);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Employee '" + updated.getName() + "' was updated successfully."
            );
            return "redirect:/employees";
        } catch (DuplicateEmailException ex) {
            bindingResult.rejectValue("email", "duplicate.email", ex.getMessage());
            prepareFormModel(model, true, id);
            return "employees/form";
        } catch (EmployeeNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/employees";
        }
    }

    @PostMapping("/employees/{id}/delete")
    public String deleteEmployee(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            employeeService.deleteEmployee(id);
            redirectAttributes.addFlashAttribute("successMessage", "Employee deleted successfully.");
        } catch (EmployeeNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/employees";
    }

    private void prepareFormModel(Model model, boolean isEdit, Long employeeId) {
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("employeeId", employeeId);
        model.addAttribute("formAction", isEdit ? "/employees/" + employeeId : "/employees");
    }

    private boolean matchesQuery(EmployeeResponse employee, String query) {
        String lower = query.toLowerCase(Locale.ROOT);
        return employee.getName().toLowerCase(Locale.ROOT).contains(lower)
                || employee.getEmail().toLowerCase(Locale.ROOT).contains(lower)
                || employee.getDepartment().toLowerCase(Locale.ROOT).contains(lower);
    }
}
