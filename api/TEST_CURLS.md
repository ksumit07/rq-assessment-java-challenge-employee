# API Test Curl Commands

The API runs on `http://localhost:8111` with base path `/api/v1/employee`.

## 1. Get All Employees
```bash
curl -X GET http://localhost:8111/api/v1/employee
```

## 2. Get Employee by ID
```bash
# Replace {id} with an actual employee UUID
curl -X GET http://localhost:8111/api/v1/employee/{id}
```

Example:
```bash
curl -X GET http://localhost:8111/api/v1/employee/123e4567-e89b-12d3-a456-426614174000
```

## 3. Search Employees by Name Fragment
```bash
curl -X GET http://localhost:8111/api/v1/employee/search/{searchString}
```

Example:
```bash
curl -X GET http://localhost:8111/api/v1/employee/search/john
```

## 4. Get Highest Salary
```bash
curl -X GET http://localhost:8111/api/v1/employee/highestSalary
```

## 5. Get Top 10 Highest Earning Employee Names
```bash
curl -X GET http://localhost:8111/api/v1/employee/topTenHighestEarningEmployeeNames
```

## 6. Create Employee
```bash
curl -X POST http://localhost:8111/api/v1/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "salary": 75000,
    "age": 30,
    "title": "Software Engineer"
  }'
```

**Validation Rules:**
- `name`: Required, cannot be blank
- `salary`: Required, minimum value is 1
- `age`: Required, must be between 16 and 75 (inclusive)
- `title`: Required, cannot be blank

Example with valid data:
```bash
curl -X POST http://localhost:8111/api/v1/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Jane Smith",
    "salary": 95000,
    "age": 28,
    "title": "Senior Developer"
  }'
```

## 7. Delete Employee by ID
```bash
# Replace {id} with an actual employee UUID
curl -X DELETE http://localhost:8111/api/v1/employee/{id}
```

Example:
```bash
curl -X DELETE http://localhost:8111/api/v1/employee/123e4567-e89b-12d3-a456-426614174000
```

## Pretty Print JSON Responses

Add `| jq` to any command for formatted JSON output (requires `jq` to be installed):

```bash
curl -X GET http://localhost:8111/api/v1/employee | jq
```

## Test Sequence Example

```bash
# 1. Get all employees
curl -X GET http://localhost:8111/api/v1/employee | jq

# 2. Create a new employee
curl -X POST http://localhost:8111/api/v1/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test User",
    "salary": 50000,
    "age": 25,
    "title": "Junior Developer"
  }' | jq

# 3. Search for the employee
curl -X GET http://localhost:8111/api/v1/employee/search/test | jq

# 4. Get highest salary
curl -X GET http://localhost:8111/api/v1/employee/highestSalary

# 5. Get top 10 highest earners
curl -X GET http://localhost:8111/api/v1/employee/topTenHighestEarningEmployeeNames | jq
```

