package com.booklobby.backend.service;

import com.booklobby.backend.model.OtpRecord;
import com.booklobby.backend.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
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
    public void sendOtp(String email) {
        otpRepository.deleteAllByEmail(email);

        String otp = String.format("%06d",
                new SecureRandom().nextInt(999999));

        otpRepository.save(OtpRecord.builder()
                .email(email)
                .otpCode(otp)
                .expiresAt(LocalDateTime.now().plusMinutes(otpExpiryMinutes))
                .isUsed(false)
                .build());

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("noreply@booklobby.com");
        message.setTo(email);
        message.setSubject("Book Lobby — Your Verification Code");
        message.setText(
                "Hello!\n\n" +
                        "Your Book Lobby verification code is:\n\n" +
                        "        " + otp + "\n\n" +
                        "This code expires in " + otpExpiryMinutes + " minutes.\n\n" +
                        "If you did not request this, please ignore this email.\n\n" +
                        "— The Book Lobby Team"
        );
        mailSender.send(message);
    }

    @Transactional
    public boolean verifyOtp(String email, String code) {
        OtpRecord record = otpRepository
                .findTopByEmailAndIsUsedFalseOrderByExpiresAtDesc(email)
                .orElseThrow(() ->
                        new RuntimeException("No OTP found. Please request a new one.")
                );

        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired. Please request a new one.");
        }

        if (!record.getOtpCode().equals(code)) {
            throw new RuntimeException("Incorrect OTP. Please try again.");
        }

        record.setUsed(true);
        otpRepository.save(record);
        return true;
    }
}