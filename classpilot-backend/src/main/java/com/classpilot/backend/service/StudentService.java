package com.classpilot.backend.service;

import com.classpilot.backend.dto.StudentDTO;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.entity.User;
import com.classpilot.backend.repository.StudentRepository;
import com.classpilot.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Student createStudent(StudentDTO dto) {
        // Check if roll number exists
        if (studentRepository.existsByRollNumber(dto.getRollNumber())) {
            throw new RuntimeException("Roll number already exists");
        }

        // Create user account
        User user = new User();
        user.setFullName(dto.getFullName());
        user.setEmail(dto.getStudentEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(User.Role.STUDENT);
        User savedUser = userRepository.save(user);

        // Create student
        Student student = new Student();
        student.setFullName(dto.getFullName());
        student.setRollNumber(dto.getRollNumber());
        student.setStudentEmail(dto.getStudentEmail());
        student.setParentEmail(dto.getParentEmail());
        student.setParentPhone(dto.getParentPhone());
        student.setDepartment(dto.getDepartment());
        student.setSemester(dto.getSemester());
        student.setUser(savedUser);

        return studentRepository.save(student);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Student not found with id: " + id));
    }

    public Student getStudentByRollNumber(String rollNumber) {
        return studentRepository.findByRollNumber(rollNumber)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));
    }

    @Transactional
    public Student updateStudent(Long id, StudentDTO dto) {
        Student student = getStudentById(id);

        student.setFullName(dto.getFullName());
        student.setParentEmail(dto.getParentEmail());
        student.setParentPhone(dto.getParentPhone());
        student.setDepartment(dto.getDepartment());
        student.setSemester(dto.getSemester());

        // Update user email if changed
        if (dto.getStudentEmail() != null &&
                !dto.getStudentEmail().equals(student.getStudentEmail())) {
            student.setStudentEmail(dto.getStudentEmail());
            User user = student.getUser();
            user.setEmail(dto.getStudentEmail());
            userRepository.save(user);
        }

        return studentRepository.save(student);
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student student = getStudentById(id);
        userRepository.delete(student.getUser());
        studentRepository.delete(student);
    }

    public void updateFaceRegistration(Long studentId, int totalPhotos) {
        Student student = getStudentById(studentId);
        student.setTotalFacePhotos(totalPhotos);
        student.setFaceRegistered(totalPhotos > 0);
        studentRepository.save(student);
    }

    public List<Student> getStudentsByDepartment(String department) {
        return studentRepository.findByDepartment(department);
    }

    public List<Student> getStudentsWithoutFace() {
        return studentRepository.findStudentsWithoutFace();
    }

    public Student getStudentByEmail(String email) {
        return studentRepository.findByStudentEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));
    }
}