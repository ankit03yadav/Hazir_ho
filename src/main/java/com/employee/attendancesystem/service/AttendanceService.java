package com.employee.attendancesystem.service;

import com.employee.attendancesystem.entity.Attendance;
import com.employee.attendancesystem.repository.AttendanceRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;

    public AttendanceService(AttendanceRepository attendanceRepository) {
        this.attendanceRepository = attendanceRepository;
    }

    public Attendance markAttendance(
            Long employeeId, LocalDate date, String status) {

        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Attendance cannot be marked for future dates.");
        }

        if (!status.equals("Present") && !status.equals("Absent")) {
            throw new IllegalArgumentException(
                    "Invalid attendance status.");
        }

        if (attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employeeId, date)
                .isPresent()) {

            throw new IllegalArgumentException(
                    "Attendance has already been marked for this date.");
        }

        Attendance attendance = new Attendance();

        attendance.setEmployeeId(employeeId);
        attendance.setAttendanceDate(date);
        attendance.setStatus(status);

        return attendanceRepository.save(attendance);
    }

    public List<Attendance> getEmployeeAttendance(Long employeeId) {
        return attendanceRepository
                .findByEmployeeIdOrderByAttendanceDateDesc(employeeId);
    }
    public List<Map<String, Object>> getMonthlyAttendance(
        Long employeeId, YearMonth month) {

    LocalDate today = LocalDate.now();

    if (month.isAfter(YearMonth.from(today))) {
        throw new IllegalArgumentException(
                "Future months cannot be viewed.");
    }

    LocalDate startDate = month.atDay(1);
    LocalDate endDate = month.atEndOfMonth();

    if (month.equals(YearMonth.from(today))) {
        endDate = today;
    }

    Map<LocalDate, String> attendanceMap = new HashMap<>();

    List<Attendance> allRecords =
            getEmployeeAttendance(employeeId);

    for (Attendance record : allRecords) {
        attendanceMap.put(
                record.getAttendanceDate(),
                record.getStatus());
    }

    List<Map<String, Object>> monthlyRecords = new ArrayList<>();

    for (LocalDate date = startDate;
            !date.isAfter(endDate);
            date = date.plusDays(1)) {

        Map<String, Object> dailyRecord = new HashMap<>();

        dailyRecord.put("date", date);
        dailyRecord.put(
                "status",
                attendanceMap.getOrDefault(date, "Not Marked"));

                monthlyRecords.add(dailyRecord);
        }
        return monthlyRecords;
    }
}
