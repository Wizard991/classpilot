package com.classpilot.backend.repository;

import com.classpilot.backend.entity.AttendanceRecord;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findByClassRoomAndDate(ClassRoom classRoom, LocalDate date);

    List<AttendanceRecord> findByStudentAndClassRoom(Student student, ClassRoom classRoom);

    List<AttendanceRecord> findByClassRoomAndDateBetween(
            ClassRoom classRoom, LocalDate startDate, LocalDate endDate);

    List<AttendanceRecord> findByStudentAndDateBetween(
            Student student, LocalDate startDate, LocalDate endDate);

    Optional<AttendanceRecord> findByStudentAndClassRoomAndDate(
            Student student, ClassRoom classRoom, LocalDate date);

    @Query("SELECT COUNT(a) FROM AttendanceRecord a WHERE " +
            "a.student = :student AND a.classRoom = :classRoom AND " +
            "a.status = 'PRESENT'")
    Long countPresentByStudentAndClassRoom(
            @Param("student") Student student,
            @Param("classRoom") ClassRoom classRoom);

    @Query("SELECT COUNT(a) FROM AttendanceRecord a WHERE " +
            "a.student = :student AND a.classRoom = :classRoom")
    Long countTotalByStudentAndClassRoom(
            @Param("student") Student student,
            @Param("classRoom") ClassRoom classRoom);

    @Query("SELECT (COUNT(CASE WHEN a.status = 'PRESENT' THEN 1 END) * 100.0 / COUNT(a)) " +
            "FROM AttendanceRecord a WHERE " +
            "a.student = :student AND a.classRoom = :classRoom")
    Double calculateAttendancePercentage(
            @Param("student") Student student,
            @Param("classRoom") ClassRoom classRoom);

    boolean existsByStudentAndClassRoomAndDate(
            Student student, ClassRoom classRoom, LocalDate date);
}