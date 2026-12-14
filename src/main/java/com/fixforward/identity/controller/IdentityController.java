
package com.fixforward.identity.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fixforward.identity.dto.CustomerProfileResponse;
import com.fixforward.identity.dto.LoginRequest;
import com.fixforward.identity.dto.LoginResponse;
import com.fixforward.identity.dto.RegisterRequest;
import com.fixforward.identity.dto.RegisterResponse;
import com.fixforward.identity.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/identity")
public class IdentityController {

    private final UserService userService;

    public IdentityController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> registerUser(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = userService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/register/provider")
    public ResponseEntity<RegisterResponse> registerProviderUser(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = userService.registerProviderUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> loginUser(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = userService.loginUser(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/me")
    public ResponseEntity<CustomerProfileResponse> getCustomerProfile(
            Authentication authentication) {

        CustomerProfileResponse response =
                new CustomerProfileResponse(
                        authentication.getName(),
                        authentication.getAuthorities()
                                .stream()
                                .findFirst()
                                .map(authority -> authority.getAuthority())
                                .orElse("UNKNOWN")
                );

        return ResponseEntity.ok(response);
    }
}
