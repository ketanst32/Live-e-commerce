package com.liveshop.service;

import com.liveshop.common.ApiExceptions.ConflictException;
import com.liveshop.common.ApiExceptions.NotFoundException;
import com.liveshop.dto.StreamerDtos.CreateStreamerRequest;
import com.liveshop.dto.StreamerDtos.StreamerResponse;
import com.liveshop.entity.Role;
import com.liveshop.entity.Streamer;
import com.liveshop.entity.User;
import com.liveshop.repository.StreamerRepository;
import com.liveshop.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Admin-managed streamer lifecycle: add, approve, list, remove. */
@Service
public class StreamerService {

    private final StreamerRepository streamerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public StreamerService(StreamerRepository streamerRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.streamerRepository = streamerRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<StreamerResponse> listAll() {
        return streamerRepository.findAll().stream().map(StreamerResponse::from).toList();
    }

    public Streamer getEntity(Long id) {
        return streamerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Streamer " + id + " not found"));
    }

    public Streamer getByUserEmail(String email) {
        return streamerRepository.findByUserEmail(email)
                .orElseThrow(() -> new NotFoundException("No streamer profile for " + email));
    }

    /** Creates the underlying STREAMER user account plus the profile. */
    @Transactional
    public StreamerResponse create(CreateStreamerRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new ConflictException("Email already registered");
        }
        User user = new User();
        user.setEmail(req.email());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setRole(Role.STREAMER);
        user.setEnabled(true);
        userRepository.save(user);

        Streamer streamer = new Streamer();
        streamer.setUser(user);
        streamer.setDisplayName(req.displayName());
        streamer.setBio(req.bio());
        streamer.setAvatarUrl(req.avatarUrl());
        streamer.setApproved(req.approved() != null && req.approved());
        return StreamerResponse.from(streamerRepository.save(streamer));
    }

    @Transactional
    public StreamerResponse setApproved(Long id, boolean approved) {
        Streamer streamer = getEntity(id);
        streamer.setApproved(approved);
        return StreamerResponse.from(streamerRepository.save(streamer));
    }

    /** Removes the streamer profile and disables the underlying account. */
    @Transactional
    public void remove(Long id) {
        Streamer streamer = getEntity(id);
        User user = streamer.getUser();
        streamerRepository.delete(streamer);
        user.setEnabled(false);
        userRepository.save(user);
    }
}
