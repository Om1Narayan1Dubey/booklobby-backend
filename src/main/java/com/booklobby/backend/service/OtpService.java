package com.booklobby.backend.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.JavaMailSender;
import java.io.UnsupportedEncodingException;
import jakarta.mail.MessagingException;
import com.booklobby.backend.model.OtpRecord;
import com.booklobby.backend.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OtpService {

    private final OtpRepository otpRepository;
    private final JavaMailSender mailSender;

    @Value("${otp.expiry.minutes}")
    private int otpExpiryMinutes;

    @Transactional
    public void sendOtp(String email, String purpose) {
        otpRepository.deleteAllByEmail(email);

        // 1. Generate the OTP
        String otp = String.format("%06d", new SecureRandom().nextInt(999999));

        // 2. Save it to the database
        otpRepository.save(OtpRecord.builder()
                .email(email)
                .otpCode(otp)
                .expiresAt(LocalDateTime.now().plusMinutes(otpExpiryMinutes))
                .used(Boolean.FALSE)
                .build());

        // 3. Send the beautiful HTML Email
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("tata111dubey@gmail.com", "Book Lobby");
            helper.setTo(email);

            String subject = "RESET".equalsIgnoreCase(purpose)
                    ? "Book Lobby — Password Reset Code"
                    : "Book Lobby — Verify Your Account";
            helper.setSubject(subject);

            String htmlContent = buildHtmlEmail(otp, purpose);
            helper.setText(htmlContent, true); // true = HTML mode

            mailSender.send(message);

        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new RuntimeException("Failed to send HTML email", e);
        }
    }

    @Transactional
    public void verifyOtp(String email, String code) {
        OtpRecord record = otpRepository
                .findTopByEmailAndUsedFalseOrderByExpiresAtDesc(email)
                .orElseThrow(() ->
                        new RuntimeException("No OTP found. Please request a new one.")
                );

        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired. Please request a new one.");
        }

        if (!record.getOtpCode().equals(code)) {
            throw new RuntimeException("Incorrect OTP. Please try again.");
        }

        record.setUsed(Boolean.TRUE);
        otpRepository.save(record);
    }

    // ── THE HTML THEME BUILDER ──
    private String buildHtmlEmail(String otp, String purpose) {
        String title = "RESET".equalsIgnoreCase(purpose) ? "Reset Your Password" : "Verify Your Account";
        String description = "RESET".equalsIgnoreCase(purpose)
                ? "You requested a password reset. Use the code below to securely change your password."
                : "Welcome to Book Lobby! Use the code below to activate your new account.";

        return "<div style=\"font-family: Arial, sans-serif; max-width: 500px; margin: 0 auto; padding: 30px; border: 1px solid #e0e0e0; border-radius: 16px; background-color: #ffffff;\">" +
                "<div style=\"text-align: center; margin-bottom: 24px;\">" +
                "<h1 style=\"color: #6C5CE7; font-size: 28px; margin: 0;\">📚 Book Lobby</h1>" +
                "</div>" +
                "<h2 style=\"color: #1a1a1a; text-align: center; margin-bottom: 12px;\">" + title + "</h2>" +
                "<p style=\"color: #666666; font-size: 15px; text-align: center; line-height: 1.5;\">" + description + "</p>" +
                "<div style=\"background-color: #f8f9fa; padding: 20px; text-align: center; border-radius: 12px; margin: 30px 0; border: 1px dashed #cccccc;\">" +
                "<span style=\"font-size: 36px; font-weight: bold; color: #6C5CE7; letter-spacing: 8px;\">" + otp + "</span>" +
                "</div>" +
                "<p style=\"color: #999999; font-size: 12px; text-align: center;\">This code expires in " + otpExpiryMinutes + " minutes. If you didn't request this email, you can safely ignore it.</p>" +
                "</div>";
    }
}