package com.classpilot.backend.dto;

import lombok.Data;

@Data
public class StudentAttendanceDTO {
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String status;
    private Double confidence;
    private String method;
    private Integer x1;
    private Integer y1;
    private Integer x2;
    private Integer y2;
}