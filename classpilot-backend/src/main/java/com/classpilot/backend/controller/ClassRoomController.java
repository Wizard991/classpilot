package com.classpilot.backend.controller;

import com.classpilot.backend.dto.ApiResponse;
import com.classpilot.backend.dto.ClassRoomDTO;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.service.ClassRoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classrooms")
@RequiredArgsConstructor
public class ClassRoomController {

    private final ClassRoomService classRoomService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ClassRoom>> createClassRoom(
            @Valid @RequestBody ClassRoomDTO dto) {
        ClassRoom classRoom = classRoomService.createClassRoom(dto);
        return ResponseEntity.ok(
                ApiResponse.success("ClassRoom created successfully", classRoom));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<List<ClassRoom>>> getAllClassRooms() {
        List<ClassRoom> classRooms = classRoomService.getAllClassRooms();
        return ResponseEntity.ok(
                ApiResponse.success("ClassRooms fetched successfully", classRooms));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ClassRoom>> getClassRoomById(
            @PathVariable Long id) {
        ClassRoom classRoom = classRoomService.getClassRoomById(id);
        return ResponseEntity.ok(
                ApiResponse.success("ClassRoom fetched successfully", classRoom));
    }

    @GetMapping("/teacher/{teacherId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<List<ClassRoom>>> getClassRoomsByTeacher(
            @PathVariable Long teacherId) {
        List<ClassRoom> classRooms =
                classRoomService.getClassRoomsByTeacher(teacherId);
        return ResponseEntity.ok(
                ApiResponse.success("ClassRooms fetched successfully", classRooms));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ClassRoom>> updateClassRoom(
            @PathVariable Long id,
            @Valid @RequestBody ClassRoomDTO dto) {
        ClassRoom classRoom = classRoomService.updateClassRoom(id, dto);
        return ResponseEntity.ok(
                ApiResponse.success("ClassRoom updated successfully", classRoom));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteClassRoom(
            @PathVariable Long id) {
        classRoomService.deleteClassRoom(id);
        return ResponseEntity.ok(
                ApiResponse.success("ClassRoom deleted successfully", null));
    }

    @PostMapping("/{classId}/students/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ClassRoom>> addStudentToClass(
            @PathVariable Long classId,
            @PathVariable Long studentId) {
        ClassRoom classRoom =
                classRoomService.addStudentToClass(classId, studentId);
        return ResponseEntity.ok(
                ApiResponse.success("Student added successfully", classRoom));
    }

    @DeleteMapping("/{classId}/students/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ClassRoom>> removeStudentFromClass(
            @PathVariable Long classId,
            @PathVariable Long studentId) {
        ClassRoom classRoom =
                classRoomService.removeStudentFromClass(classId, studentId);
        return ResponseEntity.ok(
                ApiResponse.success("Student removed successfully", classRoom));
    }
}