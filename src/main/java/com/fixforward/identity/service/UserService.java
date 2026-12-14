package com.fixforward.identity.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        JwtService jwtService,
        PasswordEncoder passwordEncoder) {

    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.jwtService = jwtService;
    this.passwordEncoder = passwordEncoder;
}

    public RegisterResponse registerUser(RegisterRequest request) {
        return registerUser(request, "CUSTOMER", "User registered successfully");
    }

    public RegisterResponse registerProviderUser(RegisterRequest request) {
        return registerUser(
                request,
                "PROVIDER",
                "Provider account created successfully.");
    }

    private RegisterResponse registerUser(
            RegisterRequest request,
            String roleName,
            String message) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(
                    "Email is already registered");
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() ->
                        new IllegalStateException(
                                roleName + " role not found"));

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(role);

        userRepository.save(user);

        return new RegisterResponse(
                message,
                user.getEmail(),
                role.getName()
        );
    }

    public LoginResponse loginUser(LoginRequest request) {

    User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() ->
                    new InvalidCredentialsException(
                            "Invalid email or password"));

    if (!passwordEncoder.matches(
            request.getPassword(), user.getPassword())) {
        throw new InvalidCredentialsException(
                "Invalid email or password");
    }

    if (!user.isEnabled()) {
        throw new InvalidCredentialsException(
                "Invalid email or password");
    }

    String accessToken = jwtService.generateToken(user);

            return new LoginResponse(
                "Login successful",
                user.getEmail(),
                user.getRole().getName(),
                accessToken,
                jwtService.getExpirationSeconds()
        );
    }
}