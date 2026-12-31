package com.employee.attendancesystem.repository;

import com.employee.attendancesystem.AttendanceSystemApplication.Database;
import com.employee.attendancesystem.entity.Attendance;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class AttendanceRepository {
    private final Database database;

    public AttendanceRepository(Database database) {
        this.database = database;
    }

    public boolean existsForDate(long employeeId, LocalDate date) {
        String sql = "SELECT 1 FROM attendance WHERE employee_id = ? AND attendance_date = ? LIMIT 1";
        try (var connection = database.connect(); var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, employeeId);
            statement.setObject(2, date);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new EmployeeRepository.RepositoryException("Could not check attendance.", e);
        }
    }

    public Attendance insert(long employeeId, LocalDate date, String status) {
        String sql = "INSERT INTO attendance (employee_id, attendance_date, status) VALUES (?, ?, ?)";
        try (var connection = database.connect();
             var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, employeeId);
            statement.setObject(2, date);
            statement.setString(3, status);
            statement.executeUpdate();
            Attendance row = new Attendance();
            row.setEmployeeId(employeeId);
            row.setAttendanceDate(date);
            row.setStatus(status);
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) row.setAttendanceId(keys.getLong(1));
            }
            return row;
        } catch (SQLException e) {
            throw new EmployeeRepository.RepositoryException("Could not save attendance.", e);
        }
    }

    public List<Attendance> history(long employeeId) {
        String sql = "SELECT attendance_id, employee_id, attendance_date, status, marked_at "
                + "FROM attendance WHERE employee_id = ? ORDER BY attendance_date DESC";
        return query(sql, statement -> statement.setLong(1, employeeId));
    }

    public List<Attendance> forMonth(long employeeId, LocalDate start, LocalDate end) {
        String sql = "SELECT attendance_id, employee_id, attendance_date, status, marked_at FROM attendance "
                + "WHERE employee_id = ? AND attendance_date >= ? AND attendance_date <= ? ORDER BY attendance_date DESC";
        return query(sql, statement -> {
            statement.setLong(1, employeeId);
            statement.setObject(2, start);
            statement.setObject(3, end);
        });
    }

    private List<Attendance> query(String sql, Binder binder) {
        try (var connection = database.connect(); var statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                List<Attendance> records = new ArrayList<>();
                while (rows.next()) {
                    Attendance record = new Attendance();
                    record.setAttendanceId(rows.getLong("attendance_id"));
                    record.setEmployeeId(rows.getLong("employee_id"));
                    record.setAttendanceDate(rows.getDate("attendance_date").toLocalDate());
                    record.setStatus(rows.getString("status"));
                    var timestamp = rows.getTimestamp("marked_at");
                    record.setMarkedAt(timestamp == null ? null : timestamp.toLocalDateTime());
                    records.add(record);
                }
                return records;
            }
        } catch (SQLException e) {
            throw new EmployeeRepository.RepositoryException("Could not read attendance.", e);
        }
    }

    @FunctionalInterface
    private interface Binder {
        void bind(java.sql.PreparedStatement statement) throws SQLException;
    }
}
