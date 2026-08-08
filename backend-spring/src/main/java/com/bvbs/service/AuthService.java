package com.bvbs.service;

import com.bvbs.dto.request.*;
import com.bvbs.dto.response.ApiResponse;
import com.bvbs.dto.response.AuthResponse;
import com.bvbs.dto.response.UserDto;
import com.bvbs.entity.Otp;
import com.bvbs.entity.User;
import com.bvbs.exception.ApiException;
import com.bvbs.repository.OtpRepository;
import com.bvbs.repository.UserRepository;
import com.bvbs.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       OtpRepository otpRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       EmailService emailService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse registerLocal(RegisterRequest request) {
        if (request.getName() == null || request.getEmail() == null || request.getPassword() == null) {
            Map<String, String> details = new HashMap<>();
            if (request.getName() == null) details.put("name", "Name is required");
            if (request.getEmail() == null) details.put("email", "Email is required");
            if (request.getPassword() == null) details.put("password", "Password is required");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing required fields", details);
        }

        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@bitsathy.ac.in")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid email format", "Email must end with @bitsathy.ac.in");
        }

        String role = request.getRole() != null ? request.getRole().toLowerCase() : "student";
        if ("admin".equals(role)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role", "Admin users cannot be created through registration");
        }

        if ("student".equals(role)) {
            if (request.getRegNumber() == null || request.getRegNumber().trim().isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Registration number is required for students", "Please provide your registration number");
            }
            if (!request.getRegNumber().trim().matches("^[0-9]{7}[A-Z]{2}[0-9]{3}$")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid registration number format", "Registration number must be in the format: 7376232IT286");
            }
        }

        if ("watchman".equals(role) && (request.getPhone() == null || request.getPhone().trim().isEmpty())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required for watchmen", "Please provide your phone number");
        }

        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "User already exists", "A user with this email already exists");
        }

        String status = "student".equals(role) ? "active" : "pending";

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus(status);
        if ("student".equals(role)) user.setRegNumber(request.getRegNumber().trim());
        if ("watchman".equals(role)) user.setPhone(request.getPhone().trim());

        user = userRepository.save(user);

        String token = tokenProvider.generateToken(user);
        return new AuthResponse(token, new UserDto(user));
    }

    @Transactional
    public AuthResponse registerGoogle(GoogleRegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@bitsathy.ac.in")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid email format", "Email must end with @bitsathy.ac.in");
        }

        if (!request.getRegNumber().trim().matches("^[0-9]{7}[A-Z]{2}[0-9]{3}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid registration number format", "Registration number must be in the format: 7376232IT286");
        }

        Optional<User> byGoogle = userRepository.findByGoogleId(request.getGoogleId());
        User user;
        if (byGoogle.isPresent()) {
            user = byGoogle.get();
            if (user.getRegNumber() == null) {
                user.setRegNumber(request.getRegNumber().trim());
                user = userRepository.save(user);
            }
        } else {
            Optional<User> byEmail = userRepository.findByEmail(email);
            if (byEmail.isPresent()) {
                user = byEmail.get();
                if (user.getGoogleId() != null && !user.getGoogleId().equals(request.getGoogleId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Email already registered", "This email is already registered with another Google account.");
                }
                user.setGoogleId(request.getGoogleId());
                user.setRegNumber(request.getRegNumber().trim());
                user = userRepository.save(user);
            } else {
                user = new User();
                user.setName(request.getName().trim());
                user.setEmail(email);
                user.setGoogleId(request.getGoogleId());
                user.setRegNumber(request.getRegNumber().trim());
                user.setRole("student");
                user.setStatus("active");
                user = userRepository.save(user);
            }
        }

        String token = tokenProvider.generateToken(user);
        return new AuthResponse(token, new UserDto(user));
    }

    @Transactional
    public AuthResponse loginLocal(LoginRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials", "No user found with this email"));

        if (user.getGoogleId() != null && user.getPassword() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid login method", "This account was created using Google. Please use Google Sign-In.");
        }

        if (!"active".equalsIgnoreCase(user.getStatus())) {
            auditLogService.logAudit("login_blocked_deactivated", user, null, user.getEmail(), user.getRole(),
                    "Login blocked - account status: " + user.getStatus(), null, ipAddress, userAgent, "failure", "Account deactivated");
            throw new ApiException(HttpStatus.FORBIDDEN, "Account deactivated", "Your account has been deactivated by the admin. Please contact the administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Incorrect password");
        }

        String token = tokenProvider.generateToken(user);
        auditLogService.logAudit("login_attempt", user, null, user.getEmail(), user.getRole(),
                "Successful login", null, ipAddress, userAgent, "success", null);

        return new AuthResponse(token, new UserDto(user));
    }

    @Transactional
    public ApiResponse forgotPassword(ForgotPasswordRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isEmpty()) {
            return new ApiResponse("OTP sent", "If this email is registered, you will receive an OTP shortly.");
        }

        User user = userOpt.get();
        if ("admin".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "OTP reset not available", "Admin accounts cannot use OTP-based password reset. Please contact the system administrator.");
        }

        String otpCode = String.format("%06d", new Random().nextInt(1000000));
        String otpHash = sha256(otpCode);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(10);

        otpRepository.deleteByEmail(email);

        Otp otp = new Otp(email, otpCode, otpHash, expiresAt);
        otpRepository.save(otp);

        emailService.sendOTPEmail(email, otpCode, 10);
        auditLogService.logAudit("otp_generated", null, null, email, user.getRole(),
                "OTP generated for password reset", null, ipAddress, userAgent, "success", null);

        return new ApiResponse("OTP sent", "Check your email for the OTP. It will expire in 10 minutes.");
    }

    @Transactional
    public Map<String, Object> verifyOtp(VerifyOtpRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();
        Otp otpRecord = otpRepository.findByEmail(email)
                .orElse(null);

        if (otpRecord == null || Boolean.TRUE.equals(otpRecord.getIsUsed()) || otpRecord.getExpiresAt().isBefore(LocalDateTime.now())) {
            auditLogService.logAudit("otp_verification_failed", null, null, email, null,
                    "OTP expired or not found", null, ipAddress, userAgent, "failure", "No OTP found or expired");
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP expired or not found", "Please request a new OTP");
        }

        String candidateHash = sha256(request.getOtp());
        if (!otpRecord.getOtpHash().equals(candidateHash)) {
            int newAttempts = otpRecord.getAttempts() + 1;
            otpRecord.setAttempts(newAttempts);
            if (newAttempts >= 3) {
                otpRepository.delete(otpRecord);
            } else {
                otpRepository.save(otpRecord);
            }
            auditLogService.logAudit("otp_verification_failed", null, null, email, null,
                    "Invalid OTP (attempt " + newAttempts + ")", null, ipAddress, userAgent, "failure", "Invalid OTP");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid OTP", (3 - newAttempts) + " attempts remaining");
        }

        otpRecord.setIsUsed(true);
        otpRepository.save(otpRecord);

        String resetToken = tokenProvider.generateResetToken(email);
        User user = userRepository.findByEmail(email).orElse(null);
        auditLogService.logAudit("otp_verified", user, null, email, user != null ? user.getRole() : null,
                "OTP verified successfully", null, ipAddress, userAgent, "success", null);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "OTP verified");
        result.put("details", "You can now reset your password");
        result.put("resetToken", resetToken);
        return result;
    }

    @Transactional
    public ApiResponse resetPassword(ResetPasswordRequest request, String ipAddress, String userAgent) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match", "Confirm password must match the new password");
        }

        if (request.getNewPassword().length() < 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Weak password", "Password must be at least 8 characters long");
        }

        if (!tokenProvider.validateToken(request.getResetToken())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token", "Please request a new password reset");
        }

        Claims claims = tokenProvider.getClaimsFromToken(request.getResetToken());
        if (!"password-reset".equals(claims.get("type"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid token", "This token cannot be used for password reset");
        }

        String email = claims.getSubject();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found", "No user found with this email"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditLogService.logAudit("password_reset_successful", user, null, email, user.getRole(),
                "Password reset successful", null, ipAddress, userAgent, "success", null);

        return new ApiResponse("Password reset successful", "Your password has been updated. Please log in with your new password.");
    }

    public UserDto getMe(User user) {
        return new UserDto(user);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}
