package com.employee.attendancesystem.service;

import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.repository.EmployeeRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

@Service
public class EmployeeService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder) {

        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // FIND EMPLOYEE BY EMAIL
    public Optional<Employee> findEmployeeByEmail(String email) {
        return employeeRepository.findByEmail(email);
    }

    // REGISTER EMPLOYEE
    public Employee registerEmployee(Employee employee) {

        // Clean up spaces (the password is never trimmed)
        String name = clean(employee.getName());
        String email = clean(employee.getEmail());
        String department = clean(employee.getDepartment());
        String phone = clean(employee.getPhone());

        // Check required fields and the database column limits
        if (name.isEmpty() || name.length() > 100) {
            throw new IllegalArgumentException(
                    "Name is required (maximum 100 characters).");
        }

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || email.length() > 100) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        if (department.isEmpty() || department.length() > 50) {
            throw new IllegalArgumentException(
                    "Department is required (maximum 50 characters).");
        }

        if (!phone.matches("^\\+?[0-9]{10,14}$")) {
            throw new IllegalArgumentException(
                    "Please enter a valid phone number (10 to 14 digits).");
        }

        if (employee.getPassword() == null ||
                employee.getPassword().length() < 8) {

            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (employee.getPassword().length() > 72) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 characters.");
        }

        if (employeeRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "Email is already registered!");
        }

        employee.setName(name);
        employee.setEmail(email);
        employee.setDepartment(department);
        employee.setPhone(phone);

        employee.setPassword(
                passwordEncoder.encode(employee.getPassword()));

        return employeeRepository.save(employee);
    }

    // Removes spaces at both ends; null becomes empty text
    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    // LOAD EMPLOYEE FOR LOGIN
    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Employee employee = findEmployeeByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Employee not found"));

        return User.withUsername(employee.getEmail())
                .password(employee.getPassword())
                .roles("EMPLOYEE")
                .build();
    }
}