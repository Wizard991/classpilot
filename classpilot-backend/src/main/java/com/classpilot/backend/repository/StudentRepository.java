package com.classpilot.backend.repository;

import com.classpilot.backend.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByRollNumber(String rollNumber);
    Optional<Student> findByStudentEmail(String email);
    boolean existsByRollNumber(String rollNumber);
    List<Student> findByDepartment(String department);

    @Query("SELECT s FROM Student s WHERE s.faceRegistered = false")
    List<Student> findStudentsWithoutFace();
}