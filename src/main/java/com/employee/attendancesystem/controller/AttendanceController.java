package com.employee.attendancesystem.controller;

import com.employee.attendancesystem.entity.Attendance;
import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.service.AttendanceService;
import com.employee.attendancesystem.service.EmployeeService;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final EmployeeService employeeService;

    public AttendanceController(
            AttendanceService attendanceService,
            EmployeeService employeeService) {

        this.attendanceService = attendanceService;
        this.employeeService = employeeService;
    }

    @PostMapping("/mark")
    public ResponseEntity<?> markAttendance(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        try {
            Employee employee = employeeService
                    .findEmployeeByEmail(authentication.getName())
                    .orElseThrow();

            LocalDate date = LocalDate.parse(request.get("date"));
            String status = request.get("status");

            Attendance attendance = attendanceService.markAttendance(
                    employee.getEmployeeId(), date, status);

            return ResponseEntity.ok(
                    "Attendance marked successfully as " + attendance.getStatus());

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());

        } catch (Exception exception) {

            return ResponseEntity.internalServerError()
                    .body("Unable to mark attendance.");
        }
    }

    @GetMapping("/history")
    public ResponseEntity<List<Attendance>> getAttendanceHistory(
            Authentication authentication) {

        Employee employee = employeeService
                .findEmployeeByEmail(authentication.getName())
                .orElseThrow();

        return ResponseEntity.ok(
                attendanceService.getEmployeeAttendance(
                        employee.getEmployeeId()));
    }
        @GetMapping("/csrf")
        public String getCsrfToken(CsrfToken csrfToken) {
        return csrfToken.getToken();
    }
    @GetMapping("/monthly")
public ResponseEntity<?> getMonthlyAttendance(
        @RequestParam String month,
        Authentication authentication) {

    try {
        Employee employee = employeeService
            .findEmployeeByEmail(authentication.getName())
            .orElseThrow();

            YearMonth selectedMonth = YearMonth.parse(month);
            return ResponseEntity.ok(
            attendanceService.getMonthlyAttendance(
            employee.getEmployeeId(), selectedMonth));

        } 
        catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
            .body(exception.getMessage());
        }
    }
}
