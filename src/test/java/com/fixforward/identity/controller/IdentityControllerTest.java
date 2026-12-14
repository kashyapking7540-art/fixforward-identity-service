package com.fixforward.identity.controller;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixforward.identity.dto.LoginRequest;
import com.fixforward.identity.dto.LoginResponse;
import com.fixforward.identity.dto.RegisterRequest;
import com.fixforward.identity.dto.RegisterResponse;
import com.fixforward.identity.exception.DuplicateEmailException;
import com.fixforward.identity.exception.InvalidCredentialsException;
import com.fixforward.identity.service.UserService;

@WebMvcTest(IdentityController.class)
@AutoConfigureMockMvc(addFilters = false)
class IdentityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void shouldRegisterCustomer() throws Exception {

        when(userService.registerUser(any(RegisterRequest.class)))
                .thenReturn(new RegisterResponse(
                        "User registered successfully",
                        "rahul.test@example.com",
                        "CUSTOMER"
                ));

        mockMvc.perform(post("/api/v1/identity/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Rahul Sharma",
                            "email": "rahul.test@example.com",
                            "password": "RahulTest123",
                            "phoneNumber": "9876543210"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("User registered successfully"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void shouldRegisterProviderAccount() throws Exception {
        when(userService.registerProviderUser(any(RegisterRequest.class)))
                .thenReturn(new RegisterResponse(
                        "Provider account created successfully.",
                        "provider.test@example.com",
                        "PROVIDER"
                ));

        mockMvc.perform(post("/api/v1/identity/register/provider")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Provider Owner",
                            "email": "provider.test@example.com",
                            "password": "ProviderTest123",
                            "phoneNumber": "9876543210"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PROVIDER"))
                .andExpect(jsonPath("$.email").value("provider.test@example.com"));
    }

    @Test
    void shouldRejectInvalidRegistrationData() throws Exception {

        mockMvc.perform(post("/api/v1/identity/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "",
                            "email": "invalid-email",
                            "password": "123",
                            "phoneNumber": "abc"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldLoginAndReturnJwt() throws Exception {

        when(userService.loginUser(any(LoginRequest.class)))
                .thenReturn(new LoginResponse(
                        "Login successful",
                        "rahul.test@example.com",
                        "CUSTOMER",
                        "mock-jwt-token",
                        3600
                ));

        mockMvc.perform(post("/api/v1/identity/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "rahul.test@example.com",
                            "password": "RahulTest123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Login successful"))
                .andExpect(jsonPath("$.accessToken")
                        .value("mock-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    void shouldReturnUnauthorizedForInvalidCredentials()
            throws Exception {

        when(userService.loginUser(any(LoginRequest.class)))
                .thenThrow(new InvalidCredentialsException(
                        "Invalid email or password"));

        mockMvc.perform(post("/api/v1/identity/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "rahul.test@example.com",
                            "password": "WrongPassword123"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"));
    }

    @Test
    void shouldReturnConflictForDuplicateEmail()
            throws Exception {

        when(userService.registerUser(any(RegisterRequest.class)))
                .thenThrow(new DuplicateEmailException(
                        "Email is already registered"));

        mockMvc.perform(post("/api/v1/identity/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Rahul Sharma",
                            "email": "rahul.test@example.com",
                            "password": "RahulTest123",
                            "phoneNumber": "9876543210"
                        }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Email is already registered"));
    }
}
