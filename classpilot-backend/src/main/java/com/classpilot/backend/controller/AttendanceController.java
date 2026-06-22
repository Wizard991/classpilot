package com.classpilot.backend.controller;

import com.classpilot.backend.dto.ApiResponse;
import com.classpilot.backend.dto.AttendanceDTO;
import com.classpilot.backend.entity.AttendanceRecord;
import com.classpilot.backend.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/group/{classRoomId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<AttendanceDTO>> processGroupPhoto(
            @PathVariable Long classRoomId,
            @RequestParam("photo") MultipartFile photo,
            @AuthenticationPrincipal UserDetails userDetails) throws Exception {

        AttendanceDTO result = attendanceService.processGroupPhoto(
                classRoomId, photo, userDetails.getUsername());

        return ResponseEntity.ok(
                ApiResponse.success("Attendance marked successfully", result));
    }

    @GetMapping("/class/{classRoomId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getAttendanceByClass(
            @PathVariable Long classRoomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        List<AttendanceRecord> records =
                attendanceService.getAttendanceByClassAndDate(classRoomId, date);

        return ResponseEntity.ok(
                ApiResponse.success("Attendance fetched successfully", records));
    }

    @GetMapping("/class/{classRoomId}/range")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getAttendanceByDateRange(
            @PathVariable Long classRoomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        List<AttendanceRecord> records =
                attendanceService.getAttendanceByClassAndDateRange(
                        classRoomId, startDate, endDate);

        return ResponseEntity.ok(
                ApiResponse.success("Attendance fetched successfully", records));
    }

    @GetMapping("/student/{studentId}/class/{classRoomId}/percentage")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<ApiResponse<Double>> getAttendancePercentage(
            @PathVariable Long studentId,
            @PathVariable Long classRoomId) {

        Double percentage = attendanceService
                .getStudentAttendancePercentage(studentId, classRoomId);

        return ResponseEntity.ok(
                ApiResponse.success("Percentage fetched successfully", percentage));
    }

    @PutMapping("/manual")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<Void>> manualOverride(
            @RequestParam Long studentId,
            @RequestParam Long classRoomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            @RequestParam String status,
            @AuthenticationPrincipal UserDetails userDetails) {

        attendanceService.manualOverride(
                studentId, classRoomId, date,
                status, userDetails.getUsername());

        return ResponseEntity.ok(
                ApiResponse.success("Attendance updated successfully", null));
    }
}