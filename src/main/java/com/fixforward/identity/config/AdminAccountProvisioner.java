package com.fixforward.identity.config;

import com.fixforward.identity.entity.Role;
import com.fixforward.identity.entity.User;
import com.fixforward.identity.repository.RoleRepository;
import com.fixforward.identity.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminAccountProvisioner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String fullName;
    private final String password;

    public AdminAccountProvisioner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${FIXFORWARD_ADMIN_EMAIL:}") String email,
            @Value("${FIXFORWARD_ADMIN_FULL_NAME:FixForward Administrator}") String fullName,
            @Value("${FIXFORWARD_ADMIN_PASSWORD:}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.fullName = fullName;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role not found"));
        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role not found"));

        String targetEmail = email.trim();
        User target = userRepository.findAll().stream()
                .filter(user -> targetEmail.equalsIgnoreCase(user.getEmail()))
                .findFirst()
                .orElseGet(() -> {
                    User user = new User();
                    user.setFullName(fullName);
                    user.setEmail(targetEmail);
                    user.setPassword(passwordEncoder.encode(password));
                    user.setRole(adminRole);
                    user.setEnabled(true);
                    return userRepository.save(user);
                });

        target.setFullName(fullName);
        target.setPassword(passwordEncoder.encode(password));
        target.setRole(adminRole);
        target.setEnabled(true);
        userRepository.save(target);

        List<User> admins = userRepository.findAll().stream()
                .filter(user -> "ADMIN".equalsIgnoreCase(user.getRole().getName()))
                .filter(user -> !targetEmail.equalsIgnoreCase(user.getEmail()))
                .toList();

        for (User extraAdmin : admins) {
            extraAdmin.setRole(customerRole);
            extraAdmin.setEnabled(false);
            userRepository.save(extraAdmin);
        }
    }
}
