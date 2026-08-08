package com.bvbs.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:your-gmail@gmail.com}")
    private String fromEmail;

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    private boolean isRealConfigured() {
        return fromEmail != null && !fromEmail.contains("your-") && !fromEmail.isEmpty();
    }

    public void sendOTPEmail(String email, String otp, int expiryMinutes) {
        String subject = "Password Reset OTP - Battery Vehicle Booking System";
        String html = "<div style=\"font-family: Arial, sans-serif; max-width: 500px; margin: 0 auto;\">"
                + "<h2 style=\"color: #333;\">Password Reset Request</h2>"
                + "<p>You have requested to reset your password for the Battery Vehicle Booking System.</p>"
                + "<div style=\"background-color: #f0f0f0; padding: 20px; border-radius: 5px; text-align: center; margin: 20px 0;\">"
                + "<p style=\"margin: 0; font-size: 12px; color: #666;\">Your OTP is:</p>"
                + "<p style=\"margin: 10px 0; font-size: 32px; font-weight: bold; letter-spacing: 5px; color: #0066cc;\">" + otp + "</p>"
                + "</div>"
                + "<p style=\"color: #666;\"><strong>This OTP will expire in " + expiryMinutes + " minutes.</strong></p>"
                + "<p style=\"color: #999; font-size: 12px;\">If you did not request a password reset, please ignore this email.</p>"
                + "<hr style=\"border: none; border-top: 1px solid #ddd; margin: 20px 0;\">"
                + "<p style=\"color: #999; font-size: 12px;\">Battery Vehicle Booking System - BITS Athy</p>"
                + "</div>";

        sendMailInternal(email, subject, html);
    }

    public void sendDeactivationEmail(String email, String userName) {
        String subject = "Account Deactivated - Battery Vehicle Booking System";
        String html = "<div style=\"font-family: Arial, sans-serif; max-width: 500px; margin: 0 auto;\">"
                + "<h2 style=\"color: #d32f2f;\">Account Deactivated</h2>"
                + "<p>Dear " + userName + ",</p>"
                + "<p style=\"color: #d32f2f; font-weight: bold;\">Your account has been deactivated by the administrator.</p>"
                + "<p>You will not be able to access the Battery Vehicle Booking System until your account is reactivated.</p>"
                + "<p>If you believe this is a mistake, please contact the administrator:</p>"
                + "<p><strong>admin@bitsathy.ac.in</strong></p>"
                + "<hr style=\"border: none; border-top: 1px solid #ddd; margin: 20px 0;\">"
                + "<p style=\"color: #999; font-size: 12px;\">Battery Vehicle Booking System - BITS Athy</p>"
                + "</div>";

        sendMailInternal(email, subject, html);
    }

    public void sendActivationEmail(String email, String userName) {
        String subject = "Account Reactivated - Battery Vehicle Booking System";
        String html = "<div style=\"font-family: Arial, sans-serif; max-width: 500px; margin: 0 auto;\">"
                + "<h2 style=\"color: #4caf50;\">Account Reactivated</h2>"
                + "<p>Dear " + userName + ",</p>"
                + "<p style=\"color: #4caf50; font-weight: bold;\">Your account has been reactivated!</p>"
                + "<p>You can now access the Battery Vehicle Booking System with your email and password.</p>"
                + "<p><strong>Login here:</strong> <a href=\"" + frontendUrl + "/login\">" + frontendUrl + "/login</a></p>"
                + "<hr style=\"border: none; border-top: 1px solid #ddd; margin: 20px 0;\">"
                + "<p style=\"color: #999; font-size: 12px;\">Battery Vehicle Booking System - BITS Athy</p>"
                + "</div>";

        sendMailInternal(email, subject, html);
    }

    private void sendMailInternal(String to, String subject, String html) {
        if (!isRealConfigured()) {
            logger.info("\n📧 [EMAIL SERVICE - DEVELOPMENT MODE]\nTo: {}\nSubject: {}\nBody: {}\n---", to, subject, html);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            logger.info("Email sent successfully to {}", to);
        } catch (Exception e) {
            logger.error("Failed to send email to {}", to, e);
        }
    }
}
