package com.classpilot.backend.service;

import com.classpilot.backend.dto.TeacherDTO;
import com.classpilot.backend.entity.Teacher;
import com.classpilot.backend.entity.User;
import com.classpilot.backend.repository.TeacherRepository;
import com.classpilot.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Teacher createTeacher(TeacherDTO dto) {
        // Check if employee ID exists
        if (teacherRepository.existsByEmployeeId(dto.getEmployeeId())) {
            throw new RuntimeException("Employee ID already exists");
        }

        // Create user account
        User user = new User();
        user.setFullName(dto.getFullName());
        user.setEmail(dto.getEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(User.Role.TEACHER);
        User savedUser = userRepository.save(user);

        // Create teacher
        Teacher teacher = new Teacher();
        teacher.setFullName(dto.getFullName());
        teacher.setEmployeeId(dto.getEmployeeId());
        teacher.setEmail(dto.getEmail());
        teacher.setPhone(dto.getPhone());
        teacher.setDepartment(dto.getDepartment());
        teacher.setUser(savedUser);

        return teacherRepository.save(teacher);
    }

    public List<Teacher> getAllTeachers() {
        return teacherRepository.findAll();
    }

    public Teacher getTeacherById(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Teacher not found with id: " + id));
    }

    public Teacher getTeacherByEmployeeId(String employeeId) {
        return teacherRepository.findByEmployeeId(employeeId)
                .orElseThrow(() ->
                        new RuntimeException("Teacher not found"));
    }

    public Teacher getTeacherByEmail(String email) {
        return teacherRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Teacher not found"));
    }

    @Transactional
    public Teacher updateTeacher(Long id, TeacherDTO dto) {
        Teacher teacher = getTeacherById(id);

        teacher.setFullName(dto.getFullName());
        teacher.setPhone(dto.getPhone());
        teacher.setDepartment(dto.getDepartment());
        teacher.setActive(dto.isActive());

        // Update user email if changed
        if (dto.getEmail() != null &&
                !dto.getEmail().equals(teacher.getEmail())) {
            teacher.setEmail(dto.getEmail());
            User user = teacher.getUser();
            user.setEmail(dto.getEmail());
            userRepository.save(user);
        }

        return teacherRepository.save(teacher);
    }

    @Transactional
    public void deleteTeacher(Long id) {
        Teacher teacher = getTeacherById(id);
        userRepository.delete(teacher.getUser());
        teacherRepository.delete(teacher);
    }

    public List<Teacher> getTeachersByDepartment(String department) {
        return teacherRepository.findByDepartment(department);
    }

    public List<Teacher> getActiveTeachers() {
        return teacherRepository.findByIsActive(true);
    }
}