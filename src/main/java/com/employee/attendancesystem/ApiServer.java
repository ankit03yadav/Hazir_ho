package com.employee.attendancesystem;

import com.employee.attendancesystem.entity.Attendance;
import com.employee.attendancesystem.entity.Employee;
import com.employee.attendancesystem.service.AttendanceService;
import com.employee.attendancesystem.service.EmployeeService;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ApiServer implements HttpHandler {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private static final int MAX_BODY_BYTES = 1_048_576;
    private final EmployeeService employees;
    private final AttendanceService attendance;
    private final SessionStore sessions;

    public ApiServer(EmployeeService employees, AttendanceService attendance, SessionStore sessions) {
        this.employees = employees;
        this.attendance = attendance;
        this.sessions = sessions;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            route(exchange);
        } catch (UnauthorizedException e) {
            send(exchange, 401, "Unauthorized");
        } catch (ForbiddenException e) {
            send(exchange, 403, "Forbidden");
        } catch (IllegalArgumentException e) {
            send(exchange, 400, e.getMessage());
        } catch (Exception e) {
            System.err.println("API request failed: " + e.getClass().getSimpleName());
            send(exchange, 500, "Unable to process the request.");
        } finally {
            exchange.close();
        }
    }

    private void route(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String oldSessionId = cookie(exchange, "JSESSIONID");
        SessionStore.Session session = sessions.find(oldSessionId);

        if ("POST".equals(method) && "/api/login".equals(path)) {
            Map<String, String> form = parseForm(readBody(exchange));
            Employee employee = employees.authenticate(form.get("email"), form.get("password"));
            if (employee == null) {
                sessions.remove(oldSessionId);
                send(exchange, 401, "Invalid email or password!");
                return;
            }
            sessions.remove(oldSessionId);
            SessionStore.Session loggedIn = sessions.create(employee.getEmail());
            setSessionCookie(exchange, loggedIn.id());
            send(exchange, 200, "Login successful! Welcome " + employee.getEmail());
            return;
        }

        if ("POST".equals(method) && "/api/register".equals(path)) {
            Employee employee = JSON.fromJson(readBody(exchange), Employee.class);
            try {
                employees.register(employee);
                send(exchange, 200, "Account created successfully! You can now log in.");
            } catch (com.employee.attendancesystem.repository.EmployeeRepository.RepositoryException e) {
                send(exchange, 500, "Unable to create account. Please try again.");
            }
            return;
        }

        if ("GET".equals(method) && "/api/attendance/csrf".equals(path)) {
            requireLogin(session);
            send(exchange, 200, session.csrfToken());
            return;
        }

        if ("POST".equals(method) && "/api/logout".equals(path)) {
            requireLogin(session);
            requireCsrf(exchange, session);
            sessions.remove(oldSessionId);
            exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax" + secureCookie(exchange));
            send(exchange, 200, "Logged out successfully.");
            return;
        }

        if ("GET".equals(method) && "/api/me".equals(path)) {
            requireLogin(session);
            Employee employee = employees.findByEmail(session.email());
            if (employee == null) throw new IllegalStateException("Employee record not found.");
            Map<String, Object> profile = new HashMap<>();
            profile.put("employeeId", employee.getEmployeeId());
            profile.put("name", employee.getName());
            profile.put("email", employee.getEmail());
            profile.put("department", employee.getDepartment());
            profile.put("phone", employee.getPhone());
            sendJson(exchange, 200, profile);
            return;
        }

        if ("POST".equals(method) && "/api/attendance/mark".equals(path)) {
            requireLogin(session);
            requireCsrf(exchange, session);
            Map<String, String> request = JSON.fromJson(readBody(exchange), new TypeToken<Map<String, String>>() {}.getType());
            String dateText = request == null ? null : request.get("date");
            String status = request == null ? null : request.get("status");
            if (dateText == null || dateText.isBlank()) throw new IllegalArgumentException("Please select a date.");
            if (status == null || status.isBlank()) throw new IllegalArgumentException("Please select an attendance status.");
            try {
                Attendance marked = attendance.mark(session.email(), LocalDate.parse(dateText), status);
                send(exchange, 200, "Attendance marked successfully as " + marked.getStatus());
            } catch (DateTimeParseException e) {
                send(exchange, 400, "Invalid date format.");
            } catch (com.employee.attendancesystem.repository.EmployeeRepository.RepositoryException e) {
                send(exchange, 500, "Unable to mark attendance.");
            }
            return;
        }

        if ("GET".equals(method) && "/api/attendance/history".equals(path)) {
            requireLogin(session);
            List<Map<String, Object>> history = new java.util.ArrayList<>();
            for (Attendance record : attendance.history(session.email())) {
                Map<String, Object> item = new HashMap<>();
                item.put("attendanceId", record.getAttendanceId());
                item.put("employeeId", record.getEmployeeId());
                item.put("attendanceDate", record.getAttendanceDate().toString());
                item.put("status", record.getStatus());
                item.put("markedAt", record.getMarkedAt() == null ? null : record.getMarkedAt().toString());
                history.add(item);
            }
            sendJson(exchange, 200, history);
            return;
        }

        if ("GET".equals(method) && "/api/attendance/monthly".equals(path)) {
            requireLogin(session);
            String monthValue = queryParam(exchange, "month");
            try {
                sendJson(exchange, 200, attendance.month(session.email(), YearMonth.parse(monthValue)));
            } catch (DateTimeParseException e) {
                send(exchange, 400, "Invalid month format.");
            }
            return;
        }

        if (path.startsWith("/api/")) {
            send(exchange, 404, "Not Found");
        } else {
            send(exchange, 404, "Not Found");
        }
    }

    private static void requireLogin(SessionStore.Session session) {
        if (session == null || session.email() == null) throw new UnauthorizedException();
    }

    private static void requireCsrf(HttpExchange exchange, SessionStore.Session session) {
        String supplied = exchange.getRequestHeaders().getFirst("X-CSRF-TOKEN");
        if (supplied == null || !java.security.MessageDigest.isEqual(
                supplied.getBytes(StandardCharsets.UTF_8), session.csrfToken().getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException();
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) throw new IllegalArgumentException("Request body is too large.");
        return new String(body, StandardCharsets.UTF_8);
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> fields = new HashMap<>();
        for (String field : body.split("&")) {
            int separator = field.indexOf('=');
            if (separator < 0) continue;
            fields.put(URLDecoder.decode(field.substring(0, separator), StandardCharsets.UTF_8),
                    URLDecoder.decode(field.substring(separator + 1), StandardCharsets.UTF_8));
        }
        return fields;
    }

    private static String queryParam(HttpExchange exchange, String name) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) return null;
        for (String field : query.split("&")) {
            int separator = field.indexOf('=');
            String key = separator < 0 ? field : field.substring(0, separator);
            if (URLDecoder.decode(key, StandardCharsets.UTF_8).equals(name)) {
                return separator < 0 ? "" : URLDecoder.decode(field.substring(separator + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static String cookie(HttpExchange exchange, String name) {
        List<String> headers = exchange.getRequestHeaders().get("Cookie");
        if (headers == null) return null;
        for (String header : headers) {
            for (String pair : header.split(";")) {
                String[] keyValue = pair.trim().split("=", 2);
                if (keyValue.length == 2 && name.equals(keyValue[0])) return keyValue[1];
            }
        }
        return null;
    }

    private static void setSessionCookie(HttpExchange exchange, String id) {
        exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=" + id + "; Path=/; HttpOnly; SameSite=Lax" + secureCookie(exchange));
    }

    private static String secureCookie(HttpExchange exchange) {
        String forwarded = exchange.getRequestHeaders().getFirst("X-Forwarded-Proto");
        return "https".equalsIgnoreCase(forwarded) ? "; Secure" : "";
    }

    private static void sendJson(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] bytes = JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static void send(HttpExchange exchange, int status, String value) throws IOException {
        String message = value == null ? "" : value;
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static final class UnauthorizedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private static final class ForbiddenException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
