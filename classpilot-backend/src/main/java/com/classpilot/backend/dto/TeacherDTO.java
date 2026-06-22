package com.classpilot.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TeacherDTO {

    private Long id;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Employee ID is required")
    private String employeeId;

    @Email(message = "Invalid email")
    private String email;

    private String phone;
    private String department;
    private String profilePhoto;
    private boolean isActive;

    // For creating user account
    private String password;

}

