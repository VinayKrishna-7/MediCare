package com.medicare.service;

import com.medicare.dto.AuthResponse;
import com.medicare.dto.LoginRequest;
import com.medicare.dto.RegisterPatientRequest;
import com.medicare.entity.Patient;
import com.medicare.entity.Role;
import com.medicare.entity.RoleName;
import com.medicare.entity.User;
import com.medicare.exception.ConflictException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.DoctorRepository;
import com.medicare.repository.PatientRepository;
import com.medicare.repository.RoleRepository;
import com.medicare.repository.UserRepository;
import com.medicare.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Spy private MediCareMapper mapper = new MediCareMapper();

    @InjectMocks
    private AuthService authService;

    @Test
    void registerPatient_success_returnsJwtToken() {
        RegisterPatientRequest request = new RegisterPatientRequest();
        request.setFullName("Asha Kulkarni");
        request.setEmail("asha@example.com");
        request.setPassword("secret123");
        request.setBloodGroup("A+");

        Role patientRole = new Role(RoleName.PATIENT, "Patient");
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.PATIENT)).thenReturn(Optional.of(patientRole));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(20L);
            return p;
        });
        when(jwtTokenProvider.generateToken("asha@example.com", "PATIENT")).thenReturn("jwt-token");

        AuthResponse response = authService.registerPatient(request);

        assertEquals("jwt-token", response.getToken());
        assertEquals("PATIENT", response.getRole());
        assertEquals(10L, response.getUserId());
        assertEquals(20L, response.getProfileId());
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    void registerPatient_duplicateEmail_throwsConflict() {
        RegisterPatientRequest request = new RegisterPatientRequest();
        request.setFullName("Duplicate User");
        request.setEmail("existing@example.com");
        request.setPassword("secret123");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.registerPatient(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsTokenAndProfileId() {
        LoginRequest request = new LoginRequest();
        request.setEmail("patient@medicare.com");
        request.setPassword("Patient@123");

        User user = new User();
        user.setId(5L);
        user.setFullName("Rahul Verma");
        user.setEmail("patient@medicare.com");
        user.setRole(new Role(RoleName.PATIENT, "Patient"));
        user.setActive(true);

        Patient patient = new Patient();
        patient.setId(99L);
        patient.setUser(user);

        when(userRepository.findByEmail("patient@medicare.com")).thenReturn(Optional.of(user));
        when(patientRepository.findByUserId(5L)).thenReturn(Optional.of(patient));
        when(jwtTokenProvider.generateToken("patient@medicare.com", "PATIENT")).thenReturn("login-jwt");

        AuthResponse response = authService.login(request);

        assertEquals("login-jwt", response.getToken());
        assertEquals(99L, response.getProfileId());
        verify(authenticationManager).authenticate(any());
    }
}
