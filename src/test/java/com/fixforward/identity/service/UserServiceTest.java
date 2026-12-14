
package com.fixforward.identity.service;

import com.fixforward.identity.dto.LoginRequest;
import com.fixforward.identity.dto.LoginResponse;
import com.fixforward.identity.dto.RegisterRequest;
import com.fixforward.identity.dto.RegisterResponse;
import com.fixforward.identity.entity.Role;
import com.fixforward.identity.entity.User;
import com.fixforward.identity.exception.DuplicateEmailException;
import com.fixforward.identity.exception.InvalidCredentialsException;
import com.fixforward.identity.repository.RoleRepository;
import com.fixforward.identity.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private Role customerRole;

    @BeforeEach
    void setUp() {
        customerRole = new Role("CUSTOMER");
}

    @Test
    void shouldRegisterCustomerSuccessfully() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Rahul Sharma");
        request.setEmail("rahul.test@example.com");
        request.setPassword("RahulTest123");
        request.setPhoneNumber("9876543210");

        // Add these two lines here
        when(passwordEncoder.encode(any(CharSequence.class)))
            .thenReturn("mock-hashed-password");

        when(userRepository.existsByEmail(request.getEmail()))
            .thenReturn(false);

        when(roleRepository.findByName("CUSTOMER"))
            .thenReturn(Optional.of(customerRole));

        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response =
            userService.registerUser(request);

        assertEquals(
            "User registered successfully",
            response.getMessage());

        assertEquals(
            "rahul.test@example.com",
            response.getEmail());

        assertEquals("CUSTOMER", response.getRole());

        verify(passwordEncoder).encode("RahulTest123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRegisterProviderWithProviderRole() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Provider Owner");
        request.setEmail("provider.test@example.com");
        request.setPassword("ProviderTest123");
        request.setPhoneNumber("9876543210");
        Role providerRole = new Role("PROVIDER");

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(roleRepository.findByName("PROVIDER")).thenReturn(Optional.of(providerRole));
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hashed-provider-password");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = userService.registerProviderUser(request);

        assertEquals("PROVIDER", response.getRole());
        assertEquals(request.getEmail(), response.getEmail());
        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals(providerRole, savedUser.getValue().getRole());
        verify(passwordEncoder).encode(request.getPassword());
    }

    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest();
        request.setEmail("rahul.test@example.com");

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        assertThrows(
                DuplicateEmailException.class,
                () -> userService.registerUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldLoginSuccessfullyAndGenerateJwt() {

        String rawPassword = "RahulTest123";

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(true);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword(rawPassword);

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                eq(rawPassword),
                eq("mock-hashed-password")))
                .thenReturn(true);        

        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        when(jwtService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response = userService.loginUser(request);

        assertEquals("Login successful", response.getMessage());
        assertEquals("rahul.test@example.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());
        assertEquals("mock-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(3600L, response.getExpiresIn());

        verify(passwordEncoder).matches(
                rawPassword,
                "mock-hashed-password");

        verify(jwtService).generateToken(user);
    }

    @Test
    void shouldRejectIncorrectPassword() {

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(true);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword("WrongPassword123");

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                eq("WrongPassword123"),
                eq("mock-hashed-password")))
                .thenReturn(false);        


        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(request)
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void shouldRejectDisabledUser() {

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(false);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword("RahulTest123");

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(request)
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }
}
