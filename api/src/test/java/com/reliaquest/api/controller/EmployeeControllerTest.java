package com.reliaquest.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.service.EmployeeService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

public class EmployeeControllerTest {

    @Test
    void getAllEmployees_ok() {
        EmployeeService service = Mockito.mock(EmployeeService.class);
        when(service.getAllEmployees()).thenReturn(List.of(Employee.builder().employee_name("X").build()));
        EmployeeController controller = new EmployeeController(service);
        ResponseEntity<List<Employee>> resp = controller.getAllEmployees();
        assertThat(resp.getBody()).hasSize(1);
    }

    @Test
    void getEmployeeById_notFound() {
        EmployeeService service = Mockito.mock(EmployeeService.class);
        when(service.getEmployeeById("id")).thenReturn(Optional.empty());
        EmployeeController controller = new EmployeeController(service);
        ResponseEntity<Employee> resp = controller.getEmployeeById("id");
        assertThat(resp.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void deleteEmployeeById_deletesByName() {
        String id = UUID.randomUUID().toString();
        Employee emp = Employee.builder().id(id).employee_name("ToDelete").build();
        EmployeeService service = Mockito.mock(EmployeeService.class);
        when(service.getEmployeeById(id)).thenReturn(Optional.of(emp));
        when(service.deleteEmployeeByName("ToDelete")).thenReturn(true);
        EmployeeController controller = new EmployeeController(service);
        ResponseEntity<String> resp = controller.deleteEmployeeById(id);
        assertThat(resp.getBody()).isEqualTo("ToDelete");
    }
}


