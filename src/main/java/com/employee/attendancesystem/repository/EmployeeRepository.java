package com.employee.attendancesystem.repository;

import com.employee.attendancesystem.AttendanceSystemApplication.Database;
import com.employee.attendancesystem.entity.Employee;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class EmployeeRepository {
    private final Database database;

    public EmployeeRepository(Database database) {
        this.database = database;
    }

    public Optional<Employee> findByEmail(String email) {
        String sql = "SELECT employee_id, name, email, password, department, phone FROM employees WHERE email = ? LIMIT 1";
        try (var connection = database.connect(); var statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? Optional.of(read(row)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not read employee.", e);
        }
    }

    public Employee insert(Employee employee) {
        String sql = "INSERT INTO employees (name, email, password, department, phone) VALUES (?, ?, ?, ?, ?)";
        try (var connection = database.connect();
             var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, employee.getName());
            statement.setString(2, employee.getEmail());
            statement.setString(3, employee.getPassword());
            statement.setString(4, employee.getDepartment());
            statement.setString(5, employee.getPhone());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) employee.setEmployeeId(keys.getLong(1));
            }
            return employee;
        } catch (SQLException e) {
            throw new RepositoryException("Could not save employee.", e);
        }
    }

    private static Employee read(ResultSet row) throws SQLException {
        Employee employee = new Employee();
        employee.setEmployeeId(row.getLong("employee_id"));
        employee.setName(row.getString("name"));
        employee.setEmail(row.getString("email"));
        employee.setPassword(row.getString("password"));
        employee.setDepartment(row.getString("department"));
        employee.setPhone(row.getString("phone"));
        return employee;
    }

    public static final class RepositoryException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public RepositoryException(String message, Throwable cause) { super(message, cause); }
    }
}
