package com.employee.attendancesystem;

import com.employee.attendancesystem.repository.AttendanceRepository;
import com.employee.attendancesystem.repository.EmployeeRepository;
import com.employee.attendancesystem.service.AttendanceService;
import com.employee.attendancesystem.service.EmployeeService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.Executors;

public final class AttendanceSystemApplication {
    private AttendanceSystemApplication() {}

    public static void main(String[] args) throws IOException, SQLException {
        String databaseUrl = setting("DATABASE_URL", "jdbc:mysql://localhost:3306/employee_attendance_db");
        String databaseUsername = setting("DB_USERNAME", "root");
        String databasePassword = setting("DB_PASSWORD", "");

        Database database = new Database(databaseUrl, databaseUsername, databasePassword);
        database.initializeSchema();

        EmployeeRepository employees = new EmployeeRepository(database);
        AttendanceRepository attendance = new AttendanceRepository(database);
        EmployeeService employeeService = new EmployeeService(employees);
        AttendanceService attendanceService = new AttendanceService(employeeService, attendance);

        int port = Integer.parseInt(setting("PORT", "8080"));
        var server = com.sun.net.httpserver.HttpServer.create(new InetSocketAddress("0.0.0.0", port), 128);
        var sessions = new SessionStore();
        server.createContext("/api", new ApiServer(employeeService, attendanceService, sessions));
        server.setExecutor(Executors.newFixedThreadPool(16));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
        server.start();
        System.out.println("Hazir Ho API listening on port " + port);
    }

    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    public static final class Database {
        private final String url;
        private final String username;
        private final String password;

        public Database(String url, String username, String password) {
            this.url = url;
            this.username = username;
            this.password = password;
        }

        public Connection connect() throws SQLException {
            return DriverManager.getConnection(url, username, password);
        }

        public void initializeSchema() throws SQLException {
            try (Connection connection = connect()) {
                boolean postgres = connection.getMetaData().getDatabaseProductName().toLowerCase().contains("postgres");
                String employeeId = postgres ? "BIGSERIAL PRIMARY KEY" : "BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY";
                String attendanceId = postgres ? "BIGSERIAL PRIMARY KEY" : "BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY";
                try (var statement = connection.createStatement()) {
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS employees ("
                            + "employee_id " + employeeId + ", name VARCHAR(255), email VARCHAR(255), "
                            + "password VARCHAR(255), department VARCHAR(255), phone VARCHAR(255))");
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS attendance ("
                            + "attendance_id " + attendanceId + ", employee_id BIGINT NOT NULL, "
                            + "attendance_date DATE NOT NULL, status VARCHAR(10) NOT NULL, "
                            + "marked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
                }
                createIndexIfMissing(connection, "employees", "idx_employees_email",
                        "CREATE INDEX idx_employees_email ON employees (email)");
                createIndexIfMissing(connection, "attendance", "idx_attendance_employee_date",
                        "CREATE INDEX idx_attendance_employee_date ON attendance (employee_id, attendance_date)");
            }
        }

        private void createIndexIfMissing(Connection connection, String table, String index, String sql)
                throws SQLException {
            try (var indexes = connection.getMetaData().getIndexInfo(connection.getCatalog(), null, table, false, false)) {
                while (indexes.next()) {
                    if (index.equalsIgnoreCase(indexes.getString("INDEX_NAME"))) return;
                }
            }
            try (var statement = connection.createStatement()) {
                statement.executeUpdate(sql);
            }
        }
    }
}
