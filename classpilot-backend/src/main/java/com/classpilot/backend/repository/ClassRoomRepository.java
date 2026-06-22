package com.classpilot.backend.repository;

import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassRoomRepository extends JpaRepository<ClassRoom, Long> {
    List<ClassRoom> findByTeacher(Teacher teacher);
    List<ClassRoom> findByDepartment(String department);
    List<ClassRoom> findByIsActive(boolean isActive);
    List<ClassRoom> findByTeacherId(Long teacherId);
}