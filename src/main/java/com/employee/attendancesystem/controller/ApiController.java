package com.employee.attendancesystem.controller;

import com.employee.attendancesystem.entity.Attendance;
import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.service.AttendanceService;
import com.employee.attendancesystem.service.EmployeeService;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final EmployeeService employeeService;
    private final AttendanceService attendanceService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public ApiController(
            EmployeeService employeeService,
            AttendanceService attendanceService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {

        this.employeeService = employeeService;
        this.attendanceService = attendanceService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<String> login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            HttpServletResponse response) {

        try {
            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    email, password));

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            securityContextRepository.saveContext(
                    context, request, response);

            return ResponseEntity.ok(
                    "Login successful! Welcome " + authentication.getName());

        } catch (AuthenticationException exception) {

            SecurityContextHolder.clearContext();

            return ResponseEntity.status(401)
                    .body("Invalid email or password!");
        }
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpServletRequest request) {

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.ok("Logged out successfully.");
    }

    // REGISTER
    @PostMapping("/register")
    public ResponseEntity<String> registerEmployee(
            @RequestBody Employee employee) {

        try {
            employeeService.registerEmployee(employee);

            return ResponseEntity.ok(
                    "Account created successfully! You can now log in.");

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());

        } catch (Exception exception) {

            return ResponseEntity.internalServerError()
                    .body("Unable to create account. Please try again.");
        }
    }

    // GET EMPLOYEE PROFILE
    @GetMapping("/me")
    public ResponseEntity<?> currentEmployee(
            Authentication authentication) {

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

    // MARK ATTENDANCE
    @PostMapping("/attendance/mark")
    public ResponseEntity<?> markAttendance(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        try {
            String dateText = request.get("date");
            String status = request.get("status");

            if (dateText == null || dateText.isBlank()) {
                throw new IllegalArgumentException("Please select a date.");
            }

            if (status == null || status.isBlank()) {
                throw new IllegalArgumentException(
                        "Please select an attendance status.");
            }

            LocalDate date = LocalDate.parse(dateText);

            Employee employee = employeeService
                    .findEmployeeByEmail(authentication.getName())
                    .orElseThrow();

            Attendance attendance = attendanceService.markAttendance(
                    employee.getEmployeeId(), date, status);

            return ResponseEntity.ok(
                    "Attendance marked successfully as " + attendance.getStatus());

        } catch (DateTimeParseException exception) {

            return ResponseEntity.badRequest()
                    .body("Invalid date format.");

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());

        } catch (Exception exception) {

            return ResponseEntity.internalServerError()
                    .body("Unable to mark attendance.");
        }
    }

    // ATTENDANCE HISTORY
    @GetMapping("/attendance/history")
    public ResponseEntity<List<Attendance>> getAttendanceHistory(
            Authentication authentication) {

        Employee employee = employeeService
                .findEmployeeByEmail(authentication.getName())
                .orElseThrow();

        return ResponseEntity.ok(
                attendanceService.getEmployeeAttendance(
                        employee.getEmployeeId()));
    }

    // CSRF TOKEN
    @GetMapping("/attendance/csrf")
    public String getCsrfToken(CsrfToken csrfToken) {
        return csrfToken.getToken();
    }

    // MONTHLY ATTENDANCE
    @GetMapping("/attendance/monthly")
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

        } catch (DateTimeParseException exception) {

            return ResponseEntity.badRequest()
                    .body("Invalid month format.");

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(exception.getMessage());
        }
    }
}