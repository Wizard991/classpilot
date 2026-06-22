package com.classpilot.backend.repository;

import com.classpilot.backend.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    Optional<Teacher> findByEmployeeId(String employeeId);
    Optional<Teacher> findByEmail(String email);
    boolean existsByEmployeeId(String employeeId);
    List<Teacher> findByDepartment(String department);
    List<Teacher> findByIsActive(boolean isActive);
}