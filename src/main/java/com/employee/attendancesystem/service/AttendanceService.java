package com.employee.attendancesystem.service;

import com.employee.attendancesystem.entity.Attendance;
import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.repository.AttendanceRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AttendanceService {
    private final EmployeeService employees;
    private final AttendanceRepository attendance;

    public AttendanceService(EmployeeService employees, AttendanceRepository attendance) {
        this.employees = employees;
        this.attendance = attendance;
    }

    public Attendance mark(String email, LocalDate date, String status) {
        Employee employee = requireEmployee(email);
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Attendance cannot be marked for future dates.");
        }
        if (!"Present".equals(status) && !"Absent".equals(status)) {
            throw new IllegalArgumentException("Invalid attendance status.");
        }
        if (attendance.existsForDate(employee.getEmployeeId(), date)) {
            throw new IllegalArgumentException("Attendance has already been marked for this date.");
        }
        return attendance.insert(employee.getEmployeeId(), date, status);
    }

    public List<Attendance> history(String email) {
        Employee employee = requireEmployee(email);
        return attendance.history(employee.getEmployeeId());
    }

    public List<Map<String, Object>> month(String email, YearMonth month) {
        if (month == null) throw new IllegalArgumentException("Invalid month format.");
        YearMonth current = YearMonth.from(LocalDate.now());
        if (month.isAfter(current)) throw new IllegalArgumentException("Future months cannot be viewed.");

        Employee employee = requireEmployee(email);
        LocalDate first = month.atDay(1);
        LocalDate last = month.equals(current) ? LocalDate.now() : month.atEndOfMonth();

        // The composite database index bounds this read to the selected employee and month.
        List<Attendance> records = attendance.forMonth(employee.getEmployeeId(), first, last);
        Map<LocalDate, String> statusByDay = new HashMap<>(records.size() * 2 + 1);
        for (Attendance record : records) statusByDay.put(record.getAttendanceDate(), record.getStatus());

        List<Map<String, Object>> days = new ArrayList<>(last.getDayOfMonth());
        for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
            Map<String, Object> day = new HashMap<>(2);
            day.put("date", date.toString());
            day.put("status", statusByDay.getOrDefault(date, "Not Marked"));
            days.add(day);
        }
        return days;
    }

    private Employee requireEmployee(String email) {
        Employee employee = employees.findByEmail(email);
        if (employee == null) throw new IllegalStateException("Employee record not found.");
        return employee;
    }
}
