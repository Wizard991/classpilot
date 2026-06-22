package com.classpilot.backend.service;

import com.classpilot.backend.entity.AlertLog;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.repository.AlertLogRepository;
import com.classpilot.backend.repository.AttendanceRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final JavaMailSender mailSender;
    private final AlertLogRepository alertLogRepository;
    private final AttendanceRecordRepository attendanceRepository;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${twilio.account.sid}")
    private String twilioSid;

    @Value("${twilio.auth.token}")
    private String twilioToken;

    @Value("${twilio.whatsapp.from}")
    private String twilioFrom;

    // ── Check and Send Alerts ─────────────────────────────────────────────────
    public void checkAndSendAlerts(Student student, ClassRoom classRoom) {
        Double percentage = attendanceRepository
                .calculateAttendancePercentage(student, classRoom);

        if (percentage == null) return;

        // Subject below 75% → Email to student (teacher initiated)
        if (percentage <= 75.0) {
            boolean alreadySent = alertLogRepository
                    .existsByStudentAndAlertType(
                            student,
                            AlertLog.AlertType.SUBJECT_BELOW_75);

            if (!alreadySent) {
                sendSubjectAlertEmail(student, classRoom, percentage);
            }
        }
    }

    public void checkAndSendOverallAlerts(Student student) {
        // Calculate overall attendance across all classes
        double totalPresent = 0;
        double totalClasses = 0;

        for (ClassRoom classRoom : student.getClassRooms()) {
            Long present = attendanceRepository
                    .countPresentByStudentAndClassRoom(student, classRoom);
            Long total = attendanceRepository
                    .countTotalByStudentAndClassRoom(student, classRoom);
            totalPresent += present;
            totalClasses += total;
        }

        if (totalClasses == 0) return;

        double overallPercentage = (totalPresent / totalClasses) * 100;

        if (overallPercentage <= 75.0) {
            boolean alreadySent = alertLogRepository
                    .existsByStudentAndAlertType(
                            student,
                            AlertLog.AlertType.OVERALL_BELOW_75);

            if (!alreadySent) {
                // Email to student
                sendOverallAlertEmail(
                        student,
                        student.getStudentEmail(),
                        "student",
                        overallPercentage);

                // Email to parent
                sendOverallAlertEmail(
                        student,
                        student.getParentEmail(),
                        "parent",
                        overallPercentage);

                // WhatsApp to parent
                sendWhatsAppAlert(student, overallPercentage);
            }
        }
    }

    // ── Email Alerts ──────────────────────────────────────────────────────────
    private void sendSubjectAlertEmail(
            Student student,
            ClassRoom classRoom,
            Double percentage) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true);

            helper.setFrom(fromEmail);
            helper.setTo(student.getStudentEmail());
            helper.setSubject("⚠️ Low Attendance Warning - " +
                    classRoom.getSubject());

            String content = buildSubjectEmailContent(
                    student, classRoom, percentage);
            helper.setText(content, true);

            mailSender.send(message);

            // Save alert log
            saveAlertLog(
                    student,
                    classRoom,
                    AlertLog.AlertType.SUBJECT_BELOW_75,
                    AlertLog.AlertMethod.EMAIL,
                    student.getStudentEmail(),
                    percentage,
                    AlertLog.AlertStatus.SENT,
                    null);

            log.info("Subject alert email sent to: {}",
                    student.getStudentEmail());

        } catch (Exception e) {
            log.error("Failed to send subject alert email: {}",
                    e.getMessage());
            saveAlertLog(
                    student,
                    classRoom,
                    AlertLog.AlertType.SUBJECT_BELOW_75,
                    AlertLog.AlertMethod.EMAIL,
                    student.getStudentEmail(),
                    percentage,
                    AlertLog.AlertStatus.FAILED,
                    e.getMessage());
        }
    }

    private void sendOverallAlertEmail(
            Student student,
            String toEmail,
            String recipientType,
            Double percentage) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true);

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("⚠️ Overall Attendance Warning - " +
                    student.getFullName());

            String content = buildOverallEmailContent(
                    student, recipientType, percentage);
            helper.setText(content, true);

            mailSender.send(message);

            saveAlertLog(
                    student,
                    null,
                    AlertLog.AlertType.OVERALL_BELOW_75,
                    AlertLog.AlertMethod.EMAIL,
                    toEmail,
                    percentage,
                    AlertLog.AlertStatus.SENT,
                    null);

            log.info("Overall alert email sent to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send overall alert email: {}",
                    e.getMessage());
            saveAlertLog(
                    student,
                    null,
                    AlertLog.AlertType.OVERALL_BELOW_75,
                    AlertLog.AlertMethod.EMAIL,
                    toEmail,
                    percentage,
                    AlertLog.AlertStatus.FAILED,
                    e.getMessage());
        }
    }

    // ── WhatsApp Alert ────────────────────────────────────────────────────────
    private void sendWhatsAppAlert(Student student, Double percentage) {
        try {
            com.twilio.Twilio.init(twilioSid, twilioToken);

            String message = buildWhatsAppMessage(student, percentage);

            com.twilio.rest.api.v2010.account.Message.creator(
                    new com.twilio.type.PhoneNumber(
                            "whatsapp:" + student.getParentPhone()),
                    new com.twilio.type.PhoneNumber(twilioFrom),
                    message
            ).create();

            saveAlertLog(
                    student,
                    null,
                    AlertLog.AlertType.OVERALL_BELOW_75,
                    AlertLog.AlertMethod.WHATSAPP,
                    student.getParentPhone(),
                    percentage,
                    AlertLog.AlertStatus.SENT,
                    null);

            log.info("WhatsApp alert sent to: {}",
                    student.getParentPhone());

        } catch (Exception e) {
            log.error("Failed to send WhatsApp alert: {}",
                    e.getMessage());
            saveAlertLog(
                    student,
                    null,
                    AlertLog.AlertType.OVERALL_BELOW_75,
                    AlertLog.AlertMethod.WHATSAPP,
                    student.getParentPhone(),
                    percentage,
                    AlertLog.AlertStatus.FAILED,
                    e.getMessage());
        }
    }

    // ── Email Content Builders ────────────────────────────────────────────────
    private String buildSubjectEmailContent(
            Student student,
            ClassRoom classRoom,
            Double percentage) {
        return "<html><body style='font-family: Arial, sans-serif;'>" +
                "<div style='max-width: 600px; margin: 0 auto;" +
                "padding: 20px; border: 1px solid #e0e0e0;" +
                "border-radius: 10px;'>" +
                "<h2 style='color: #f59e0b;'>⚠️ Attendance Warning</h2>" +
                "<p>Dear <strong>" + student.getFullName() + "</strong>,</p>" +
                "<p>Your attendance in <strong>" +
                classRoom.getSubject() + "</strong> has dropped to " +
                "<strong style='color: red;'>" +
                String.format("%.1f", percentage) + "%</strong>" +
                " which is below the required <strong>75%</strong>.</p>" +
                "<div style='background: #fef3c7; padding: 15px;" +
                "border-radius: 8px; margin: 20px 0;'>" +
                "<p><strong>Subject:</strong> " +
                classRoom.getSubject() + "</p>" +
                "<p><strong>Current Attendance:</strong> " +
                String.format("%.1f", percentage) + "%</p>" +
                "<p><strong>Required:</strong> 75%</p>" +
                "</div>" +
                "<p>Please attend classes regularly to avoid " +
                "academic issues.</p>" +
                "<p>Regards,<br><strong>ClassPilot</strong></p>" +
                "</div></body></html>";
    }

    private String buildOverallEmailContent(
            Student student,
            String recipientType,
            Double percentage) {
        String greeting = recipientType.equals("parent")
                ? "Dear Parent/Guardian,"
                : "Dear " + student.getFullName() + ",";

        String body = recipientType.equals("parent")
                ? "Your child <strong>" + student.getFullName() +
                "</strong> overall attendance has dropped to "
                : "Your overall attendance has dropped to ";

        return "<html><body style='font-family: Arial, sans-serif;'>" +
                "<div style='max-width: 600px; margin: 0 auto;" +
                "padding: 20px; border: 1px solid #e0e0e0;" +
                "border-radius: 10px;'>" +
                "<h2 style='color: #ef4444;'>🚨 Overall Attendance Warning</h2>" +
                "<p>" + greeting + "</p>" +
                "<p>" + body +
                "<strong style='color: red;'>" +
                String.format("%.1f", percentage) + "%</strong>" +
                " which is below the required <strong>75%</strong>.</p>" +
                "<div style='background: #fee2e2; padding: 15px;" +
                "border-radius: 8px; margin: 20px 0;'>" +
                "<p><strong>Student:</strong> " +
                student.getFullName() + "</p>" +
                "<p><strong>Roll Number:</strong> " +
                student.getRollNumber() + "</p>" +
                "<p><strong>Overall Attendance:</strong> " +
                String.format("%.1f", percentage) + "%</p>" +
                "<p><strong>Required:</strong> 75%</p>" +
                "</div>" +
                "<p>Please ensure regular attendance immediately.</p>" +
                "<p>Regards,<br><strong>ClassPilot</strong></p>" +
                "</div></body></html>";
    }

    private String buildWhatsAppMessage(
            Student student,
            Double percentage) {
        return "🚨 *Attendance Alert - ClassPilot*\n\n" +
                "Dear Parent,\n" +
                "Your child *" + student.getFullName() +
                "* overall attendance has dropped to *" +
                String.format("%.1f", percentage) + "%*\n\n" +
                "Required: 75%\n" +
                "Current: " + String.format("%.1f", percentage) + "%\n\n" +
                "Please contact school immediately.\n\n" +
                "- ClassPilot Smart Attendance";
    }

    // ── Save Alert Log ────────────────────────────────────────────────────────
    private void saveAlertLog(
            Student student,
            ClassRoom classRoom,
            AlertLog.AlertType alertType,
            AlertLog.AlertMethod alertMethod,
            String sentTo,
            Double percentage,
            AlertLog.AlertStatus status,
            String errorMessage) {

        AlertLog log = new AlertLog();
        log.setStudent(student);
        log.setClassRoom(classRoom);
        log.setAlertType(alertType);
        log.setAlertMethod(alertMethod);
        log.setSentTo(sentTo);
        log.setAttendancePercentage(percentage);
        log.setAlertStatus(status);
        log.setErrorMessage(errorMessage);
        alertLogRepository.save(log);
    }
}