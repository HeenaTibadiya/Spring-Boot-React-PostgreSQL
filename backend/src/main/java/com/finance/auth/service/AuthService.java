package com.finance.auth.service;

import com.finance.auth.dto.AuthResponse;
import com.finance.auth.dto.LoginRequest;
import com.finance.auth.dto.RegisterRequest;
import com.finance.auth.exception.DuplicateEmailException;
import com.finance.auth.exception.InvalidTokenException;
import com.finance.auth.model.RefreshToken;
import com.finance.auth.model.User;
import com.finance.auth.repository.RefreshTokenRepository;
import com.finance.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    public AuthResult register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already registered");
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role("USER")
                .build();

        User savedUser = userRepository.save(user);
        String accessToken = jwtService.generateAccessToken(savedUser);
        String refreshToken = jwtService.generateRefreshToken(savedUser);

        saveRefreshToken(savedUser, refreshToken);

        return new AuthResult(
                AuthResponse.builder()
                        .accessToken(accessToken)
                        .name(savedUser.getName())
                        .email(savedUser.getEmail())
                        .build(),
                refreshToken
        );
    }

    public AuthResult login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        saveRefreshToken(user, refreshToken);

        return new AuthResult(
                AuthResponse.builder()
                        .accessToken(accessToken)
                        .name(user.getName())
                        .email(user.getEmail())
                        .build(),
                refreshToken
        );
    }

    public RefreshResult refresh(String incomingRefreshToken) {
        if (incomingRefreshToken == null || incomingRefreshToken.isBlank() || !jwtService.isValid(incomingRefreshToken)) {
            throw new InvalidTokenException("Invalid refresh token");
        }

        RefreshToken existingToken = refreshTokenRepository.findByToken(incomingRefreshToken)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (existingToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(existingToken);
            throw new InvalidTokenException("Refresh token expired");
        }

        User user = existingToken.getUser();
        refreshTokenRepository.delete(existingToken);

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        saveRefreshToken(user, newRefreshToken);

        return new RefreshResult(Map.of("accessToken", newAccessToken), newRefreshToken);
    }

    public void logout(String incomingRefreshToken) {
        if (incomingRefreshToken != null && !incomingRefreshToken.isBlank()) {
            refreshTokenRepository.deleteByToken(incomingRefreshToken);
        }
    }

    public Map<String, String> me(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        return Map.of(
                "name", user.getName(),
                "email", user.getEmail()
        );
    }

    private void saveRefreshToken(User user, String token) {
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(token)
                .expiresAt(LocalDateTime.now().plusSeconds(jwtService.getRefreshExpiry() / 1000))
                .build();
        refreshTokenRepository.save(refreshToken);
    }

    public record AuthResult(AuthResponse response, String refreshToken) {
    }

    public record RefreshResult(Map<String, String> response, String refreshToken) {
    }
}
