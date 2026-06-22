package com.classpilot.backend.controller;

import com.classpilot.backend.dto.ApiResponse;
import com.classpilot.backend.dto.StudentDTO;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Student>> createStudent(
            @Valid @RequestBody StudentDTO dto) {
        Student student = studentService.createStudent(dto);
        return ResponseEntity.ok(
                ApiResponse.success("Student created successfully", student));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<Student>>> getAllStudents() {
        List<Student> students = studentService.getAllStudents();
        return ResponseEntity.ok(
                ApiResponse.success("Students fetched successfully", students));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<Student>> getStudentById(
            @PathVariable Long id) {
        Student student = studentService.getStudentById(id);
        return ResponseEntity.ok(
                ApiResponse.success("Student fetched successfully", student));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Student>> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentDTO dto) {
        Student student = studentService.updateStudent(id, dto);
        return ResponseEntity.ok(
                ApiResponse.success("Student updated successfully", student));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteStudent(
            @PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(
                ApiResponse.success("Student deleted successfully", null));
    }
}