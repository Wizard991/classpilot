package com.classpilot.backend.controller;

import com.classpilot.backend.dto.ApiResponse;
import com.classpilot.backend.dto.TeacherDTO;
import com.classpilot.backend.entity.Teacher;
import com.classpilot.backend.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Teacher>> createTeacher(
            @Valid @RequestBody TeacherDTO dto) {
        Teacher teacher = teacherService.createTeacher(dto);
        return ResponseEntity.ok(
                ApiResponse.success("Teacher created successfully", teacher));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<Teacher>>> getAllTeachers() {
        List<Teacher> teachers = teacherService.getAllTeachers();
        return ResponseEntity.ok(
                ApiResponse.success("Teachers fetched successfully", teachers));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<ApiResponse<Teacher>> getTeacherById(
            @PathVariable Long id) {
        Teacher teacher = teacherService.getTeacherById(id);
        return ResponseEntity.ok(
                ApiResponse.success("Teacher fetched successfully", teacher));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Teacher>> updateTeacher(
            @PathVariable Long id,
            @Valid @RequestBody TeacherDTO dto) {
        Teacher teacher = teacherService.updateTeacher(id, dto);
        return ResponseEntity.ok(
                ApiResponse.success("Teacher updated successfully", teacher));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteTeacher(
            @PathVariable Long id) {
        teacherService.deleteTeacher(id);
        return ResponseEntity.ok(
                ApiResponse.success("Teacher deleted successfully", null));
    }
}