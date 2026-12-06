
package com.employee.attendancesystem.controller;

import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.service.EmployeeService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final EmployeeService employeeService;

    public RegistrationController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping("/register")
    public ResponseEntity<String> registerEmployee(@RequestBody Employee employee) {

        try {
            employeeService.registerEmployee(employee);

            return ResponseEntity.ok("Account created successfully! You can now log in.");

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest().body(exception.getMessage());

        } catch (Exception exception) {

            return ResponseEntity.internalServerError()
                    .body("Unable to create account. Please try again.");
        }
    }
}
