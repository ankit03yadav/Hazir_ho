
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

        if (employeeRepository.findByEmail(employee.getEmail()).isPresent()) {
            throw new IllegalArgumentException(
                    "Email is already registered!");
        }

        if (employee.getPassword() == null ||
                employee.getPassword().length() < 8) {

            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        employee.setPassword(
                passwordEncoder.encode(employee.getPassword()));

        return employeeRepository.save(employee);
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
