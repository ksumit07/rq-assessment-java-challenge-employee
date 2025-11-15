package com.reliaquest.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.ServerResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.*;

public class EmployeeServiceTest {

    private EmployeeService service;
    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setup() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.createServer(restTemplate);
        service = new EmployeeService(restTemplate, "http://localhost:8112");
    }

    @Test
    void getAllEmployees_returnsList() throws Exception {
        Employee e = Employee.builder()
                .id(UUID.randomUUID().toString())
                .employee_name("Alice")
                .employee_salary(100)
                .employee_age(30)
                .employee_title("Engineer")
                .employee_email("a@x.com")
                .build();
        ServerResponse<Employee[]> resp = new ServerResponse<>(new Employee[] {e}, "ok");
        server.expect(once(), requestTo("http://localhost:8112/api/v1/employee"))
                .andExpect(method(GET))
                .andRespond(withSuccess(mapper.writeValueAsString(resp), MediaType.APPLICATION_JSON));

        List<Employee> employees = service.getAllEmployees();
        assertThat(employees).hasSize(1);
        assertThat(employees.get(0).getEmployee_name()).isEqualTo("Alice");
    }

    @Test
    void getHighestSalary_works() throws Exception {
        Employee a = Employee.builder().id(UUID.randomUUID().toString()).employee_name("A").employee_salary(10).build();
        Employee b = Employee.builder().id(UUID.randomUUID().toString()).employee_name("B").employee_salary(50).build();
        ServerResponse<Employee[]> resp = new ServerResponse<>(new Employee[] {a, b}, "ok");
        server.expect(once(), requestTo("http://localhost:8112/api/v1/employee"))
                .andExpect(method(GET))
                .andRespond(withSuccess(mapper.writeValueAsString(resp), MediaType.APPLICATION_JSON));

        Integer highest = service.getHighestSalary();
        assertThat(highest).isEqualTo(50);
    }

    @Test
    void createEmployee_returnsCreated() throws Exception {
        Employee created = Employee.builder()
                .id(UUID.randomUUID().toString())
                .employee_name("Bob")
                .employee_salary(200)
                .employee_age(40)
                .employee_title("Mgr")
                .employee_email("b@x.com")
                .build();
        ServerResponse<Employee> resp = new ServerResponse<>(created, "ok");
        server.expect(once(), requestTo("http://localhost:8112/api/v1/employee"))
                .andExpect(method(POST))
                .andRespond(withSuccess(mapper.writeValueAsString(resp), MediaType.APPLICATION_JSON));

        CreateEmployeeInput input = CreateEmployeeInput.builder().name("Bob").salary(200).age(40).title("Mgr").build();
        Employee result = service.createEmployee(input);
        assertThat(result.getEmployee_name()).isEqualTo("Bob");
    }
}


