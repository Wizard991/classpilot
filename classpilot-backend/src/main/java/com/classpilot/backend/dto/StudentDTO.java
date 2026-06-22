package com.classpilot.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class StudentDTO {

    private Long id;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Roll number is required")
    private String rollNumber;

    @Email(message = "Invalid student email")
    private String studentEmail;

    @Email(message = "Invalid parent email")
    private String parentEmail;

    private String parentPhone;
    private String department;
    private Integer semester;
    private String profilePhoto;
    private boolean faceRegistered;
    private Integer totalFacePhotos;

    // For creating user account
    private String password;
}