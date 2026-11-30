package com.virtualrun.platform.auth;

import com.virtualrun.platform.auth.dto.AuthResponse;
import com.virtualrun.platform.auth.dto.LoginRequest;
import com.virtualrun.platform.auth.dto.RegisterRequest;
import com.virtualrun.platform.auth.dto.UserProfileResponse;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.security.JwtService;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerParticipant(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setCity(request.city() != null ? request.city().trim() : null);
        user.setPassword(passwordEncoder.encode(request.password()));
        // Public registration strictly assigns PARTICIPANT role to prevent privilege escalation.
        user.setRole(Role.PARTICIPANT);

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserProfileResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = getByEmailOrThrow(normalizedEmail);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserProfileResponse.from(user));
    }

    @Transactional(readOnly = true)
    public User getByEmailOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }
}
