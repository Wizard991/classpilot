package com.classpilot.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "alert_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne
    @JoinColumn(name = "classroom_id")
    private ClassRoom classRoom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertMethod alertMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus alertStatus;

    private String sentTo;
    private String message;
    private Double attendancePercentage;
    private String errorMessage;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum AlertType {
        SUBJECT_BELOW_75,
        OVERALL_BELOW_75
    }

    public enum AlertMethod {
        EMAIL,
        WHATSAPP
    }

    public enum AlertStatus {
        SENT,
        FAILED,
        PENDING
    }
}