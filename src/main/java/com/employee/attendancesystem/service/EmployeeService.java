package com.employee.attendancesystem.service;

import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.repository.EmployeeRepository;
import org.mindrot.jbcrypt.BCrypt;

public final class EmployeeService {
    private final EmployeeRepository employees;

    public EmployeeService(EmployeeRepository employees) {
        this.employees = employees;
    }

    public Employee findByEmail(String email) {
        return email == null ? null : employees.findByEmail(email).orElse(null);
    }

    public Employee authenticate(String email, String password) {
        if (email == null || password == null) return null;
        Employee employee = findByEmail(email);
        if (employee == null || employee.getPassword() == null) return null;
        try {
            return BCrypt.checkpw(password, employee.getPassword()) ? employee : null;
        } catch (IllegalArgumentException invalidHash) {
            return null;
        }
    }

    public Employee register(Employee employee) {
        if (employee == null) throw new IllegalArgumentException("Please fill in all the fields.");

        String name = clean(employee.getName());
        String email = clean(employee.getEmail());
        String department = clean(employee.getDepartment());
        String phone = clean(employee.getPhone());
        String password = employee.getPassword();

        if (name.isEmpty() || email.isEmpty() || department.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException("Please fill in all the fields.");
        }
        if (name.length() > 100 || email.length() > 100 || department.length() > 50) {
            throw new IllegalArgumentException("One of the fields is too long.");
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (!phone.matches("^[0-9+\\- ]{7,15}$")) {
            throw new IllegalArgumentException("Phone number must be 7 to 15 digits.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters.");
        }
        if (password.length() > 64) {
            throw new IllegalArgumentException("Password must not be longer than 64 characters.");
        }
        if (employees.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email is already registered!");
        }

        employee.setName(name);
        employee.setEmail(email);
        employee.setDepartment(department);
        employee.setPhone(phone);
        employee.setPassword(BCrypt.hashpw(password, BCrypt.gensalt(10)));
        return employees.insert(employee);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
