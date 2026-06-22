package com.classpilot.backend.service;

import com.classpilot.backend.dto.ClassRoomDTO;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.entity.Teacher;
import com.classpilot.backend.repository.ClassRoomRepository;
import com.classpilot.backend.repository.StudentRepository;
import com.classpilot.backend.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClassRoomService {

    private final ClassRoomRepository classRoomRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;

    @Transactional
    public ClassRoom createClassRoom(ClassRoomDTO dto) {
        Teacher teacher = teacherRepository.findById(dto.getTeacherId())
                .orElseThrow(() ->
                        new RuntimeException("Teacher not found"));

        ClassRoom classRoom = new ClassRoom();
        classRoom.setClassName(dto.getClassName());
        classRoom.setSubject(dto.getSubject());
        classRoom.setDepartment(dto.getDepartment());
        classRoom.setSemester(dto.getSemester());
        classRoom.setSection(dto.getSection());
        classRoom.setAcademicYear(dto.getAcademicYear());
        classRoom.setTeacher(teacher);

        // Add students if provided
        if (dto.getStudentIds() != null && !dto.getStudentIds().isEmpty()) {
            List<Student> students = studentRepository
                    .findAllById(dto.getStudentIds());
            classRoom.setStudents(students);
        }

        return classRoomRepository.save(classRoom);
    }

    public List<ClassRoom> getAllClassRooms() {
        return classRoomRepository.findAll();
    }

    public ClassRoom getClassRoomById(Long id) {
        return classRoomRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found with id: " + id));
    }

    public List<ClassRoom> getClassRoomsByTeacher(Long teacherId) {
        return classRoomRepository.findByTeacherId(teacherId);
    }

    @Transactional
    public ClassRoom updateClassRoom(Long id, ClassRoomDTO dto) {
        ClassRoom classRoom = getClassRoomById(id);

        classRoom.setClassName(dto.getClassName());
        classRoom.setSubject(dto.getSubject());
        classRoom.setDepartment(dto.getDepartment());
        classRoom.setSemester(dto.getSemester());
        classRoom.setSection(dto.getSection());
        classRoom.setAcademicYear(dto.getAcademicYear());
        classRoom.setActive(dto.isActive());

        // Update teacher
        if (dto.getTeacherId() != null) {
            Teacher teacher = teacherRepository.findById(dto.getTeacherId())
                    .orElseThrow(() ->
                            new RuntimeException("Teacher not found"));
            classRoom.setTeacher(teacher);
        }

        // Update students
        if (dto.getStudentIds() != null) {
            List<Student> students = studentRepository
                    .findAllById(dto.getStudentIds());
            classRoom.setStudents(students);
        }

        return classRoomRepository.save(classRoom);
    }

    @Transactional
    public void deleteClassRoom(Long id) {
        ClassRoom classRoom = getClassRoomById(id);
        classRoomRepository.delete(classRoom);
    }

    @Transactional
    public ClassRoom addStudentToClass(Long classId, Long studentId) {
        ClassRoom classRoom = getClassRoomById(classId);
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));

        if (!classRoom.getStudents().contains(student)) {
            classRoom.getStudents().add(student);
        }

        return classRoomRepository.save(classRoom);
    }

    @Transactional
    public ClassRoom removeStudentFromClass(Long classId, Long studentId) {
        ClassRoom classRoom = getClassRoomById(classId);
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));

        classRoom.getStudents().remove(student);
        return classRoomRepository.save(classRoom);
    }

    public List<ClassRoom> getActiveClassRooms() {
        return classRoomRepository.findByIsActive(true);
    }
}