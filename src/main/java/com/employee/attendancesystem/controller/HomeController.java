
package com.employee.attendancesystem.controller;

import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.service.EmployeeService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

@RestController
public class HomeController {

    private final EmployeeService employeeService;

    public HomeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/api/me")
    public ResponseEntity<?> currentEmployee(Authentication authentication) {

        Employee employee = employeeService
                .findEmployeeByEmail(authentication.getName())
                .orElseThrow();

        Map<String, Object> profile = new HashMap<>();

        profile.put("employeeId", employee.getEmployeeId());
        profile.put("name", employee.getName());
        profile.put("email", employee.getEmail());
        profile.put("department", employee.getDepartment());
        profile.put("phone", employee.getPhone());

        return ResponseEntity.ok(profile);
    }
}
