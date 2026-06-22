package com.classpilot.backend.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class QRCodeService {

    // Store active QR codes with expiry time
    private final Map<String, QRSession> activeQRSessions =
            new ConcurrentHashMap<>();

    private static final int QR_EXPIRY_MINUTES = 5;

    public QRResponse generateQRCode(Long classRoomId) throws Exception {
        // Generate unique token
        String token = UUID.randomUUID().toString();

        // Create QR content
        String qrContent = "classpilot://attendance?" +
                "classId=" + classRoomId +
                "&token=" + token +
                "&timestamp=" + System.currentTimeMillis();

        // Generate QR code image
        String qrBase64 = generateQRImage(qrContent);

        // Store session with expiry
        long expiryTime = System.currentTimeMillis() +
                (QR_EXPIRY_MINUTES * 60 * 1000L);

        QRSession session = new QRSession(
                token, classRoomId, expiryTime);
        activeQRSessions.put(token, session);

        // Clean expired sessions
        cleanExpiredSessions();

        return new QRResponse(
                token,
                qrBase64,
                classRoomId,
                expiryTime,
                QR_EXPIRY_MINUTES
        );
    }

    public QRValidationResult validateQRToken(
            String token, Long studentId) {

        QRSession session = activeQRSessions.get(token);

        if (session == null) {
            return new QRValidationResult(
                    false, null, "QR code not found or expired");
        }

        if (System.currentTimeMillis() > session.expiryTime()) {
            activeQRSessions.remove(token);
            return new QRValidationResult(
                    false, null, "QR code has expired");
        }

        if (session.scannedStudents().contains(studentId)) {
            return new QRValidationResult(
                    false, null, "Already marked attendance");
        }

        // Mark student as scanned
        session.scannedStudents().add(studentId);

        return new QRValidationResult(
                true, session.classRoomId(), "Attendance marked successfully");
    }

    public boolean isQRValid(String token) {
        QRSession session = activeQRSessions.get(token);
        if (session == null) return false;
        if (System.currentTimeMillis() > session.expiryTime()) {
            activeQRSessions.remove(token);
            return false;
        }
        return true;
    }

    public void invalidateQR(String token) {
        activeQRSessions.remove(token);
    }

    private String generateQRImage(String content) throws Exception {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();

        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION,
                ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.MARGIN, 1);

        BitMatrix bitMatrix = qrCodeWriter.encode(
                content,
                BarcodeFormat.QR_CODE,
                300, 300, hints);

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(
                bitMatrix, "PNG", outputStream);

        return Base64.getEncoder()
                .encodeToString(outputStream.toByteArray());
    }

    private void cleanExpiredSessions() {
        long now = System.currentTimeMillis();
        activeQRSessions.entrySet().removeIf(
                entry -> now > entry.getValue().expiryTime());
    }

    // ── Records ───────────────────────────────────────────────────────────────
    public record QRSession(
            String token,
            Long classRoomId,
            long expiryTime) {

        private final static java.util.Set<Long> scannedStudentsSet =
                new java.util.concurrent.CopyOnWriteArraySet<>();

        public java.util.Set<Long> scannedStudents() {
            return scannedStudentsSet;
        }
    }

    public record QRResponse(
            String token,
            String qrImageBase64,
            Long classRoomId,
            long expiryTime,
            int expiryMinutes) {}

    public record QRValidationResult(
            boolean valid,
            Long classRoomId,
            String message) {}
}