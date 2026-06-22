package com.classpilot.backend.service;

import com.classpilot.backend.dto.AttendanceDTO;
import com.classpilot.backend.dto.StudentAttendanceDTO;
import com.classpilot.backend.entity.AttendanceRecord;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.repository.AttendanceRecordRepository;
import com.classpilot.backend.repository.ClassRoomRepository;
import com.classpilot.backend.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.BodyInserters;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRecordRepository attendanceRepository;
    private final ClassRoomRepository classRoomRepository;
    private final StudentRepository studentRepository;
    private final AlertService alertService;
    private final WebClient.Builder webClientBuilder;

    private static final String PYTHON_SERVICE_URL = "http://localhost:8000";

    @Transactional
    public AttendanceDTO processGroupPhoto(
            Long classRoomId,
            MultipartFile photo,
            String markedBy) throws Exception {

        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));

        // Call Python AI service
        Map<String, Object> aiResult = callPythonDetectionService(
                classRoomId.toString(), photo);

        // Save attendance records
        LocalDate today = LocalDate.now();
        List<StudentAttendanceDTO> presentStudents = new ArrayList<>();
        List<StudentAttendanceDTO> absentStudents = new ArrayList<>();

        // Process present students
        List<Map<String, Object>> presentList =
                (List<Map<String, Object>>) aiResult.get("present_students");

        for (Map<String, Object> faceResult : presentList) {
            String studentId = (String) faceResult.get("student_id");
            Student student = studentRepository.findByRollNumber(studentId)
                    .orElse(null);

            if (student != null) {
                saveAttendanceRecord(
                        student, classRoom, today,
                        AttendanceRecord.AttendanceStatus.PRESENT,
                        AttendanceRecord.AttendanceMethod.GROUP_PHOTO,
                        markedBy,
                        ((Number) faceResult.get("confidence")).doubleValue()
                );

                StudentAttendanceDTO dto = new StudentAttendanceDTO();
                dto.setStudentId(student.getId());
                dto.setStudentName(student.getFullName());
                dto.setRollNumber(student.getRollNumber());
                dto.setStatus("PRESENT");
                dto.setConfidence(
                        ((Number) faceResult.get("confidence")).doubleValue());
                presentStudents.add(dto);

                // Check attendance percentage and send alerts
                alertService.checkAndSendAlerts(student, classRoom);
            }
        }

        // Process absent students
        List<Map<String, Object>> absentList =
                (List<Map<String, Object>>) aiResult.get("absent_students");

        for (Map<String, Object> absentResult : absentList) {
            String studentId = (String) absentResult.get("student_id");
            Student student = studentRepository.findByRollNumber(studentId)
                    .orElse(null);

            if (student != null) {
                saveAttendanceRecord(
                        student, classRoom, today,
                        AttendanceRecord.AttendanceStatus.ABSENT,
                        AttendanceRecord.AttendanceMethod.GROUP_PHOTO,
                        markedBy, null
                );

                StudentAttendanceDTO dto = new StudentAttendanceDTO();
                dto.setStudentId(student.getId());
                dto.setStudentName(student.getFullName());
                dto.setRollNumber(student.getRollNumber());
                dto.setStatus("ABSENT");
                absentStudents.add(dto);

                // Check attendance percentage and send alerts
                alertService.checkAndSendAlerts(student, classRoom);
            }
        }

        // Build response
        AttendanceDTO result = new AttendanceDTO();
        result.setClassRoomId(classRoomId);
        result.setClassName(classRoom.getClassName());
        result.setSubject(classRoom.getSubject());
        result.setDate(today);
        result.setMarkedBy(markedBy);
        result.setMethod("GROUP_PHOTO");
        result.setTotalStudents(classRoom.getStudents().size());
        result.setPresentCount(presentStudents.size());
        result.setAbsentCount(absentStudents.size());
        result.setAttendancePercentage(
                (presentStudents.size() * 100.0) / classRoom.getStudents().size());
        result.setPresentStudents(presentStudents);
        result.setAbsentStudents(absentStudents);
        result.setAnnotatedImage(
                (String) aiResult.get("annotated_image"));

        return result;
    }

    private Map<String, Object> callPythonDetectionService(
            String classId, MultipartFile photo) throws Exception {

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(photo.getBytes()) {
            @Override
            public String getFilename() {
                return photo.getOriginalFilename();
            }
        }).contentType(MediaType.IMAGE_JPEG);

        return webClientBuilder.build()
                .post()
                .uri(PYTHON_SERVICE_URL +
                        "/api/detection/group/" + classId)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }

    private void saveAttendanceRecord(
            Student student,
            ClassRoom classRoom,
            LocalDate date,
            AttendanceRecord.AttendanceStatus status,
            AttendanceRecord.AttendanceMethod method,
            String markedBy,
            Double confidence) {

        // Check if already marked
        if (attendanceRepository.existsByStudentAndClassRoomAndDate(
                student, classRoom, date)) {
            return;
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setStudent(student);
        record.setClassRoom(classRoom);
        record.setDate(date);
        record.setStatus(status);
        record.setMethod(method);
        record.setMarkedBy(markedBy);
        record.setConfidence(confidence);
        attendanceRepository.save(record);
    }

    public List<AttendanceRecord> getAttendanceByClassAndDate(
            Long classRoomId, LocalDate date) {
        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));
        return attendanceRepository.findByClassRoomAndDate(classRoom, date);
    }

    public List<AttendanceRecord> getAttendanceByClassAndDateRange(
            Long classRoomId, LocalDate startDate, LocalDate endDate) {
        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));
        return attendanceRepository.findByClassRoomAndDateBetween(
                classRoom, startDate, endDate);
    }

    public Double getStudentAttendancePercentage(
            Long studentId, Long classRoomId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));
        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));
        return attendanceRepository.calculateAttendancePercentage(
                student, classRoom);
    }

    @Transactional
    public void manualOverride(
            Long studentId,
            Long classRoomId,
            LocalDate date,
            String status,
            String markedBy) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));
        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));

        AttendanceRecord record = attendanceRepository
                .findByStudentAndClassRoomAndDate(student, classRoom, date)
                .orElse(new AttendanceRecord());

        record.setStudent(student);
        record.setClassRoom(classRoom);
        record.setDate(date);
        record.setStatus(AttendanceRecord.AttendanceStatus.valueOf(status));
        record.setMethod(AttendanceRecord.AttendanceMethod.MANUAL);
        record.setMarkedBy(markedBy);
        record.setManualOverride(true);
        attendanceRepository.save(record);
    }
}