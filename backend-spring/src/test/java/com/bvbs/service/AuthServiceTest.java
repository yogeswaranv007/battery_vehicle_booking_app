package com.bvbs.service;

import com.bvbs.dto.request.LoginRequest;
import com.bvbs.dto.request.RegisterRequest;
import com.bvbs.dto.response.AuthResponse;
import com.bvbs.entity.User;
import com.bvbs.exception.ApiException;
import com.bvbs.repository.OtpRepository;
import com.bvbs.repository.UserRepository;
import com.bvbs.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpRepository otpRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private EmailService emailService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void registerLocal_Student_Success() {
        RegisterRequest request = new RegisterRequest();
        request.setName("John Doe");
        request.setEmail("john@bitsathy.ac.in");
        request.setPassword("password123");
        request.setRole("student");
        request.setRegNumber("7376232IT286");

        when(userRepository.existsByEmail("john@bitsathy.ac.in")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(tokenProvider.generateToken(any(User.class))).thenReturn("fake-jwt-token");

        User savedUser = new User();
        savedUser.setId(1L);
        savedUser.setName("John Doe");
        savedUser.setEmail("john@bitsathy.ac.in");
        savedUser.setRole("student");
        savedUser.setStatus("active");
        savedUser.setRegNumber("7376232IT286");

        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        AuthResponse response = authService.registerLocal(request);

        assertNotNull(response);
        assertEquals("fake-jwt-token", response.getToken());
        assertEquals("john@bitsathy.ac.in", response.getUser().getEmail());
        assertEquals("student", response.getUser().getRole());
        assertEquals("active", response.getUser().getStatus());
    }

    @Test
    void registerLocal_AdminRole_ThrowsException() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Hacker");
        request.setEmail("hacker@bitsathy.ac.in");
        request.setPassword("password123");
        request.setRole("admin");

        ApiException ex = assertThrows(ApiException.class, () -> authService.registerLocal(request));
        assertEquals("Admin users cannot be created through registration", ex.getDetails());
    }

    @Test
    void loginLocal_Success() {
        LoginRequest request = new LoginRequest();
        request.setEmail("john@bitsathy.ac.in");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setName("John Doe");
        user.setEmail("john@bitsathy.ac.in");
        user.setPassword("encodedPassword");
        user.setRole("student");
        user.setStatus("active");

        when(userRepository.findByEmail("john@bitsathy.ac.in")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encodedPassword")).thenReturn(true);
        when(tokenProvider.generateToken(user)).thenReturn("jwt-token-123");

        AuthResponse response = authService.loginLocal(request, "127.0.0.1", "JUnit");

        assertNotNull(response);
        assertEquals("jwt-token-123", response.getToken());
        assertEquals("john@bitsathy.ac.in", response.getUser().getEmail());
    }

    @Test
    void loginLocal_DeactivatedUser_ThrowsForbidden() {
        LoginRequest request = new LoginRequest();
        request.setEmail("inactive@bitsathy.ac.in");
        request.setPassword("password123");

        User user = new User();
        user.setId(2L);
        user.setEmail("inactive@bitsathy.ac.in");
        user.setStatus("inactive");

        when(userRepository.findByEmail("inactive@bitsathy.ac.in")).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class, () -> authService.loginLocal(request, "127.0.0.1", "JUnit"));
        assertEquals(403, ex.getStatus().value());
        assertEquals("Account deactivated", ex.getMessage());
    }
}
