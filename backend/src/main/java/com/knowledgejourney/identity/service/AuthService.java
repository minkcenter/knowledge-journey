package com.knowledgejourney.identity.service;

import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.UnauthorizedException;
import com.knowledgejourney.identity.dto.AuthDto;
import com.knowledgejourney.identity.entity.RefreshToken;
import com.knowledgejourney.identity.entity.Role;
import com.knowledgejourney.identity.entity.RoleName;
import com.knowledgejourney.identity.entity.UserAccount;
import com.knowledgejourney.identity.repository.RefreshTokenRepository;
import com.knowledgejourney.identity.repository.RoleRepository;
import com.knowledgejourney.identity.repository.UserAccountRepository;
import com.knowledgejourney.identity.security.JwtTokenService;
import com.knowledgejourney.identity.security.TokenHashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserAccountRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    @Transactional
    public AuthDto.TokenResponse register(AuthDto.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        // Public registration always assigns ROLE_USER; ADMIN roles cannot be self-assigned.
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("Required role ROLE_USER is missing from the database"));

        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setEnabled(true);
        user.getRoles().add(userRole);

        UserAccount saved = userRepository.save(user);
        return issueTokenPair(saved);
    }

    @Transactional
    public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserAccount user = userRepository.findWithRolesByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));

        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }

        return issueTokenPair(user);
    }

    @Transactional
    public AuthDto.TokenResponse refresh(AuthDto.RefreshRequest request) {
        String hash = TokenHashUtil.sha256Hex(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findWithUserByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired refresh token"));

        Instant now = Instant.now();
        if (existing.isRevoked() || existing.isExpired(now)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        UserAccount user = existing.getUser();
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }

        // Rotate refresh token on every successful refresh.
        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        return issueTokenPair(user);
    }

    @Transactional
    public void logout(AuthDto.LogoutRequest request) {
        if (request == null || request.refreshToken() == null || request.refreshToken().isBlank()) {
            return;
        }
        String hash = TokenHashUtil.sha256Hex(request.refreshToken().trim());
        refreshTokenRepository.findWithUserByTokenHash(hash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    private AuthDto.TokenResponse issueTokenPair(UserAccount user) {
        List<String> roleNames = user.getRoles().stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();

        String accessToken = jwtTokenService.issueAccessToken(user.getId(), user.getEmail(), roleNames);
        String rawRefreshToken = TokenHashUtil.generateOpaqueToken();

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(TokenHashUtil.sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(Instant.now().plusSeconds(jwtTokenService.refreshTokenTtlSeconds()));
        refreshTokenRepository.save(refreshEntity);

        return new AuthDto.TokenResponse(
                "Bearer",
                accessToken,
                jwtTokenService.accessTokenTtlSeconds(),
                rawRefreshToken,
                jwtTokenService.refreshTokenTtlSeconds(),
                new AuthDto.UserSummary(user.getId(), user.getEmail(), user.getDisplayName(), roleNames)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
