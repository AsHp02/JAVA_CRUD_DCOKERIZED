package com.ems.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ems.dto.EmployeeRequest;
import com.ems.entity.Employee;
import com.ems.repository.EmployeeRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeRestControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();
    }

    @Test
    void crudLifecycleWorksEndToEnd() throws Exception {
        EmployeeRequest createRequest = new EmployeeRequest(
                "Priya Sharma",
                "Priya.Sharma@example.com",
                "Engineering",
                new BigDecimal("95000.00")
        );

        String createdJson = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/employees/")))
                .andExpect(jsonPath("$.name").value("Priya Sharma"))
                .andExpect(jsonPath("$.email").value("priya.sharma@example.com"))
                .andExpect(jsonPath("$.department").value("Engineering"))
                .andExpect(jsonPath("$.salary").value(95000.0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long createdId = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(createdId));

        mockMvc.perform(get("/api/employees/{id}", createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("priya.sharma@example.com"));

        EmployeeRequest updateRequest = new EmployeeRequest(
                "Priya Nair",
                "priya.nair@example.com",
                "Platform",
                new BigDecimal("105000.00")
        );

        mockMvc.perform(put("/api/employees/{id}", createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priya Nair"))
                .andExpect(jsonPath("$.department").value("Platform"))
                .andExpect(jsonPath("$.salary").value(105000.0));

        mockMvc.perform(delete("/api/employees/{id}", createdId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/{id}", createdId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void createEmployeeReturnsBadRequestOnValidationFailure() throws Exception {
        EmployeeRequest invalid = new EmployeeRequest("", "not-an-email", "", new BigDecimal("-5.00"));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.department").exists())
                .andExpect(jsonPath("$.validationErrors.salary").exists());
    }

    @Test
    void createEmployeeReturnsConflictOnDuplicateEmail() throws Exception {
        employeeRepository.save(new Employee("Existing", "dup@example.com", "HR", new BigDecimal("60000.00")));
        EmployeeRequest duplicate = new EmployeeRequest("Another", "DUP@example.com", "Sales", new BigDecimal("65000.00"));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
