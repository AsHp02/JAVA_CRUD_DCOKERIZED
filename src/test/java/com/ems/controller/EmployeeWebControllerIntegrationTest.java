package com.ems.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.ems.entity.Employee;
import com.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeWebControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();
    }

    @Test
    void rootRedirectsToEmployeesList() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"));
    }

    @Test
    void listAndSearchEmployeesRenderCorrectly() throws Exception {
        employeeRepository.save(new Employee("Alice Dev", "alice@ems.com", "Engineering", new BigDecimal("90000.00")));
        employeeRepository.save(new Employee("Bob HR", "bob@ems.com", "People", new BigDecimal("68000.00")));

        mockMvc.perform(get("/employees").param("q", "Engineering"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/list"))
                .andExpect(content().string(containsString("Alice Dev")))
                .andExpect(content().string(not(containsString("Bob HR"))));
    }

    @Test
    void createUpdateAndDeleteViaWebForms() throws Exception {
        mockMvc.perform(get("/employees/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/form"));

        mockMvc.perform(post("/employees")
                        .param("name", "Rahul Verma")
                        .param("email", "rahul@ems.com")
                        .param("department", "Product")
                        .param("salary", "88000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"))
                .andExpect(flash().attributeExists("successMessage"));

        Employee saved = employeeRepository.findAll().get(0);
        assertEquals("Rahul Verma", saved.getName());

        mockMvc.perform(get("/employees/{id}/edit", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/form"))
                .andExpect(model().attribute("isEdit", true));

        mockMvc.perform(post("/employees/{id}", saved.getId())
                        .param("name", "Rahul V.")
                        .param("email", "rahul@ems.com")
                        .param("department", "Design")
                        .param("salary", "91000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"));

        Employee updated = employeeRepository.findById(saved.getId()).orElseThrow();
        assertEquals("Design", updated.getDepartment());

        mockMvc.perform(post("/employees/{id}/delete", saved.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"));

        assertFalse(employeeRepository.existsById(saved.getId()));
    }

    @Test
    void createFormRejectsInvalidInputAndDuplicateEmail() throws Exception {
        employeeRepository.save(new Employee("Existing", "taken@ems.com", "HR", new BigDecimal("50000.00")));

        mockMvc.perform(post("/employees")
                        .param("name", "")
                        .param("email", "bad-email")
                        .param("department", "")
                        .param("salary", "-10"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/form"))
                .andExpect(model().hasErrors());

        mockMvc.perform(post("/employees")
                        .param("name", "Duplicate User")
                        .param("email", "TAKEN@ems.com")
                        .param("department", "HR")
                        .param("salary", "55000.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/form"))
                .andExpect(model().attributeHasFieldErrors("employeeForm", "email"));
    }
}
