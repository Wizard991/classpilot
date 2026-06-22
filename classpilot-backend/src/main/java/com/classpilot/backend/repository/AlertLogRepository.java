package com.classpilot.backend.repository;

import com.classpilot.backend.entity.AlertLog;
import com.classpilot.backend.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertLogRepository extends JpaRepository<AlertLog, Long> {
    List<AlertLog> findByStudent(Student student);
    List<AlertLog> findByStudentAndAlertType(
            Student student, AlertLog.AlertType alertType);
    boolean existsByStudentAndAlertType(
            Student student, AlertLog.AlertType alertType);
}