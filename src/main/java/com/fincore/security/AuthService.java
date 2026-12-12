package com.fincore.security;

import com.fincore.model.UserCredentials;
import com.fincore.repository.UserCredentialsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserCredentialsRepository credentialsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Transactional
    public String register(String email, String rawPassword) {
        if (credentialsRepository.findByEmail(email).isPresent())
            throw new IllegalStateException("Email already registered");
        String userId = UUID.randomUUID().toString();
        credentialsRepository.save(new UserCredentials(userId, email, rawPassword, "USER", passwordEncoder));
        return userId;
    }

    public String login(String email, String rawPassword) {
        UserCredentials creds = credentialsRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!creds.verifyPassword(rawPassword, passwordEncoder))
            throw new IllegalArgumentException("Invalid credentials");
        return jwtUtil.generate(creds.getUserId(), creds.getRole());
    }
}
