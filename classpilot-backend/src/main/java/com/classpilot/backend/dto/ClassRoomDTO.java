package com.classpilot.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class ClassRoomDTO {

    private Long id;

    @NotBlank(message = "Class name is required")
    private String className;

    @NotBlank(message = "Subject is required")
    private String subject;

    private String department;
    private Integer semester;
    private String section;
    private String academicYear;
    private Long teacherId;
    private String teacherName;
    private List<Long> studentIds;
    private Integer totalStudents;
    private boolean isActive;
}