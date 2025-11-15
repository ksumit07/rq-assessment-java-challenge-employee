package com.reliaquest.api.service;

import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.ServerResponse;
import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class EmployeeService {
    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final RestTemplate restTemplate;
    private final String mockServerBaseUrl;

    public List<Employee> getAllEmployees() {
        try {
            String url = mockServerBaseUrl + "/api/v1/employee";
            ParameterizedTypeReference<ServerResponse<Employee[]>> responseType =
                    new ParameterizedTypeReference<ServerResponse<Employee[]>>() {};
            ResponseEntity<ServerResponse<Employee[]>> response = executeWithRetry(() ->
                    restTemplate.exchange(url, HttpMethod.GET, null, responseType));
            ServerResponse<Employee[]> body = response.getBody();
            Employee[] data = body != null ? body.getData() : new Employee[0];
            return Arrays.asList(data);
        } catch (RestClientException e) {
            log.error("Failed to fetch employees from mock server: {}", e.getMessage());
            throw new RuntimeException("Failed to connect to mock server. Make sure it's running on port 8112.", e);
        }
    }

    public Optional<Employee> getEmployeeById(String id) {
        try {
            UUID uuid = UUID.fromString(id);
            String url = mockServerBaseUrl + "/api/v1/employee/" + uuid;
            ParameterizedTypeReference<ServerResponse<Employee>> responseType =
                    new ParameterizedTypeReference<ServerResponse<Employee>>() {};
            ResponseEntity<ServerResponse<Employee>> response = executeWithRetry(() ->
                    restTemplate.exchange(url, HttpMethod.GET, null, responseType));
            ServerResponse<Employee> body = response.getBody();
            return Optional.ofNullable(body != null ? body.getData() : null);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw e;
        } catch (RestClientException e) {
            log.error("Failed to get employee by id from mock server: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to connect to mock server. Make sure it's running on port 8112.", e);
        } catch (Exception e) {
            log.error("Unexpected error getting employee by id: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to get employee: " + e.getMessage(), e);
        }
    }

    public Employee createEmployee(CreateEmployeeInput input) {
        try {
            String url = mockServerBaseUrl + "/api/v1/employee";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<CreateEmployeeInput> requestEntity = new HttpEntity<>(input, headers);
            ParameterizedTypeReference<ServerResponse<Employee>> responseType =
                    new ParameterizedTypeReference<ServerResponse<Employee>>() {};
            ResponseEntity<ServerResponse<Employee>> response = executeWithRetry(() ->
                    restTemplate.exchange(url, HttpMethod.POST, requestEntity, responseType));
            ServerResponse<Employee> body = response.getBody();
            if (body == null) {
                log.error("Received null response body from mock server");
                return null;
            }
            return body.getData();
        } catch (HttpStatusCodeException e) {
            log.error("HTTP error creating employee: status={}, body={}", 
                    e.getStatusCode(), e.getResponseBodyAsString(), e);
            // If it's a client error (4xx), return null to indicate failure
            if (e.getStatusCode().is4xxClientError()) {
                return null;
            }
            throw e;
        } catch (RestClientException e) {
            log.error("Failed to create employee on mock server: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to connect to mock server. Make sure it's running on port 8112.", e);
        } catch (Exception e) {
            log.error("Unexpected error creating employee: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create employee: " + e.getMessage(), e);
        }
    }

    public boolean deleteEmployeeByName(String name) {
        try {
            String url = mockServerBaseUrl + "/api/v1/employee";
            DeleteBody deleteBody = new DeleteBody(name);
            RequestEntity<DeleteBody> request = RequestEntity
                    .method(HttpMethod.DELETE, URI.create(url))
                    .body(deleteBody);
            ParameterizedTypeReference<ServerResponse<Boolean>> responseType =
                    new ParameterizedTypeReference<ServerResponse<Boolean>>() {};
            ResponseEntity<ServerResponse<Boolean>> response = executeWithRetry(() ->
                    restTemplate.exchange(request, responseType));
            ServerResponse<Boolean> body = response.getBody();
            return body != null && Boolean.TRUE.equals(body.getData());
        } catch (RestClientException e) {
            log.error("Failed to delete employee on mock server: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to connect to mock server. Make sure it's running on port 8112.", e);
        } catch (Exception e) {
            log.error("Unexpected error deleting employee: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to delete employee: " + e.getMessage(), e);
        }
    }

    public List<Employee> searchByNameFragment(String searchString) {
        String lower = searchString.toLowerCase();
        return getAllEmployees().stream()
                .filter(e -> e.getEmployee_name() != null && e.getEmployee_name().toLowerCase().contains(lower))
                .collect(Collectors.toList());
    }

    public Integer getHighestSalary() {
        return getAllEmployees().stream()
                .map(Employee::getEmployee_salary)
                .filter(s -> s != null)
                .max(Integer::compareTo)
                .orElse(0);
    }

    public List<String> getTop10HighestEarningEmployeeNames() {
        return getAllEmployees().stream()
                .sorted((a, b) -> Integer.compare(
                        b.getEmployee_salary() != null ? b.getEmployee_salary() : 0,
                        a.getEmployee_salary() != null ? a.getEmployee_salary() : 0))
                .limit(10)
                .map(Employee::getEmployee_name)
                .collect(Collectors.toList());
    }

    private <T> ResponseEntity<T> executeWithRetry(SupplierWithHttp<T> supplier) {
        int attempts = 0;
        long backoffMs = 200L;
        while (true) {
            attempts++;
            try {
                return supplier.get();
            } catch (HttpStatusCodeException e) {
                int status = e.getStatusCode().value();
                if ((status == 429 || status == 503) && attempts < 4) {
                    log.warn("Request rate-limited (status {}). Retrying attempt {}...", status, attempts);
                    sleep(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                throw e;
            } catch (RestClientException e) {
                // Connection errors and other RestClientExceptions (not HttpStatusCodeException)
                // Re-throw to be handled by the calling method
                throw e;
            }
        }
    }

    private void sleep(long ms) {
        try {
            TimeUnit.MILLISECONDS.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private interface SupplierWithHttp<T> {
        ResponseEntity<T> get() throws RestClientException;
    }

    private record DeleteBody(String name) {}
}


