package com.classpilot.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "students")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(unique = true, nullable = false)
    private String rollNumber;

    @Column(unique = true)
    private String studentEmail;

    private String parentEmail;
    private String parentPhone;
    private String profilePhoto;
    private String department;
    private Integer semester;

    // Alert flags
    private boolean subjectAlertSent = false;
    private boolean overallAlertSent = false;

    // Face registration
    private Integer totalFacePhotos = 0;
    private boolean faceRegistered = false;

    @OneToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToMany(mappedBy = "students")
    private List<ClassRoom> classRooms;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}