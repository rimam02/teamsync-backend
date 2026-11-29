package com.teamsync.service;

import com.teamsync.dto.AuthDto.*;
import com.teamsync.entity.User;
import com.teamsync.exception.BadRequestException;
import com.teamsync.exception.ConflictException;
import com.teamsync.repository.UserRepository;
import com.teamsync.security.JwtUtil;
import com.teamsync.util.SecurityUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final SecurityUtil securityUtil;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            AuthenticationManager authenticationManager,
            SecurityUtil securityUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.securityUtil = securityUtil;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setCourse(trimToNull(req.getCourse()));
        user.setSemester(req.getSemester());
        user.setDepartment(trimToNull(req.getDepartment()));

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getUserId(), saved.getEmail());
        return new AuthResponse(token, toUserDto(saved));
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, req.getPassword())
        );
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));
        String token = jwtUtil.generateToken(user.getUserId(), user.getEmail());
        return new AuthResponse(token, toUserDto(user));
    }

    public UserDto getCurrentProfile() {
        return toUserDto(securityUtil.getCurrentUser());
    }

    @Transactional
    public UserDto updateProfile(UpdateProfileRequest req) {
        User user = securityUtil.getCurrentUser();
        user.setFullName(req.getFullName().trim());
        user.setCourse(trimToNull(req.getCourse()));
        user.setSemester(req.getSemester());
        user.setDepartment(trimToNull(req.getDepartment()));
        return toUserDto(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        User user = securityUtil.getCurrentUser();
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (req.getCurrentPassword().equals(req.getNewPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }

    public List<UserDto> searchUsers(String query) {
        if (query == null || query.trim().isEmpty()) {
            return userRepository.findAll().stream().limit(20).map(this::toUserDto).toList();
        }
        String q = query.trim();
        return userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(q, q)
                .stream()
                .limit(20)
                .map(this::toUserDto)
                .toList();
    }

    public UserDto toUserDto(User user) {
        UserDto dto = new UserDto();
        dto.setUserId(user.getUserId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setCourse(user.getCourse());
        dto.setSemester(user.getSemester());
        dto.setDepartment(user.getDepartment());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
