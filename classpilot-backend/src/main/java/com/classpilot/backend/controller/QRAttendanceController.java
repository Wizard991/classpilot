package com.classpilot.backend.controller;

import com.classpilot.backend.dto.ApiResponse;
import com.classpilot.backend.entity.AttendanceRecord;
import com.classpilot.backend.service.AttendanceService;
import com.classpilot.backend.service.QRCodeService;
import com.classpilot.backend.service.StudentService;
import com.classpilot.backend.entity.Student;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/qr")
@RequiredArgsConstructor
public class QRAttendanceController {

    private final QRCodeService qrCodeService;
    private final AttendanceService attendanceService;
    private final StudentService studentService;

    @PostMapping("/generate/{classRoomId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<QRCodeService.QRResponse>> generateQR(
            @PathVariable Long classRoomId) throws Exception {

        QRCodeService.QRResponse response =
                qrCodeService.generateQRCode(classRoomId);

        return ResponseEntity.ok(
                ApiResponse.success("QR code generated successfully", response));
    }

    @PostMapping("/scan")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<String>> scanQR(
            @RequestParam String token,
            @AuthenticationPrincipal UserDetails userDetails) {

        // Get student from logged in user
        Student student = studentService
                .getStudentByEmail(userDetails.getUsername());

        // Validate QR token
        QRCodeService.QRValidationResult result =
                qrCodeService.validateQRToken(token, student.getId());

        if (!result.valid()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(result.message()));
        }

        // Mark attendance
        attendanceService.manualOverride(
                student.getId(),
                result.classRoomId(),
                LocalDate.now(),
                AttendanceRecord.AttendanceStatus.PRESENT.name(),
                student.getFullName()
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Attendance marked successfully via QR", null));
    }

    @GetMapping("/validate/{token}")
    public ResponseEntity<ApiResponse<Boolean>> validateQR(
            @PathVariable String token) {

        boolean isValid = qrCodeService.isQRValid(token);
        return ResponseEntity.ok(
                ApiResponse.success("QR validation result", isValid));
    }

    @DeleteMapping("/invalidate/{token}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<Void>> invalidateQR(
            @PathVariable String token) {

        qrCodeService.invalidateQR(token);
        return ResponseEntity.ok(
                ApiResponse.success("QR code invalidated", null));
    }
}
