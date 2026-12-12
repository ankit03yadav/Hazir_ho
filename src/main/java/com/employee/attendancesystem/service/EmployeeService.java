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

        String name = clean(employee.getName());
        String email = clean(employee.getEmail());
        String department = clean(employee.getDepartment());
        String phone = clean(employee.getPhone());
        String password = employee.getPassword();

        if (name.isEmpty() || email.isEmpty()
                || department.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please fill in all the fields.");
        }

        if (name.length() > 100 || email.length() > 100
                || department.length() > 50) {
            throw new IllegalArgumentException(
                    "One of the fields is too long.");
        }

        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        if (!phone.matches("^[0-9+\\- ]{7,15}$")) {
            throw new IllegalArgumentException(
                    "Phone number must be 7 to 15 digits.");
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (password.length() > 64) {
            throw new IllegalArgumentException(
                    "Password must not be longer than 64 characters.");
        }

        if (employeeRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "Email is already registered!");
        }

        employee.setName(name);
        employee.setEmail(email);
        employee.setDepartment(department);
        employee.setPhone(phone);
        employee.setPassword(passwordEncoder.encode(password));

        return employeeRepository.save(employee);
    }

        // REMOVE EXTRA SPACES (and treat missing values as empty)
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