package com.classpilot.backend.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class AttendanceDTO {

    private Long id;
    private Long classRoomId;
    private String className;
    private String subject;
    private LocalDate date;
    private String markedBy;
    private String method;

    // Results
    private Integer totalStudents;
    private Integer presentCount;
    private Integer absentCount;
    private Double attendancePercentage;

    private List<StudentAttendanceDTO> presentStudents;
    private List<StudentAttendanceDTO> absentStudents;
    private String annotatedImage;
}