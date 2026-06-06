package com.liveshop.service;

import com.liveshop.common.ApiExceptions.ConflictException;
import com.liveshop.dto.AuthDtos.*;
import com.liveshop.entity.Role;
import com.liveshop.entity.Streamer;
import com.liveshop.entity.User;
import com.liveshop.repository.StreamerRepository;
import com.liveshop.repository.UserRepository;
import com.liveshop.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration, login, and JWT issuance. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StreamerRepository streamerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       StreamerRepository streamerRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.streamerRepository = streamerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    /** Public self-registration -> always a USER (buyer/viewer). */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new ConflictException("Email already registered");
        }
        User user = new User();
        user.setEmail(req.email());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setRole(Role.USER);
        user.setEnabled(true);
        userRepository.save(user);
        return buildResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        } catch (BadCredentialsException e) {
            throw new BadCredentialsException("Invalid email or password");
        }
        User user = userRepository.findByEmail(req.email()).orElseThrow();
        return buildResponse(user);
    }

    private AuthResponse buildResponse(User user) {
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        Long streamerId = null;
        if (user.getRole() == Role.STREAMER) {
            streamerId = streamerRepository.findByUserId(user.getId())
                    .map(Streamer::getId).orElse(null);
        }
        return new AuthResponse(token, user.getId(), user.getEmail(),
                user.getFullName(), user.getRole(), streamerId);
    }
}
