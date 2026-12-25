package com.knowledgejourney.identity.service;

import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.NotFoundException;
import com.knowledgejourney.common.security.CurrentUser;
import com.knowledgejourney.identity.dto.UserDto;
import com.knowledgejourney.identity.entity.UserAccount;
import com.knowledgejourney.identity.repository.RefreshTokenRepository;
import com.knowledgejourney.identity.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserAccountRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserDto.ProfileResponse getCurrentProfile() {
        Long userId = CurrentUser.require().id();
        return UserDto.ProfileResponse.from(requireWithRoles(userId));
    }

    @Transactional
    public UserDto.ProfileResponse updateCurrentProfile(UserDto.UpdateProfileRequest request) {
        Long userId = CurrentUser.require().id();
        UserAccount user = requireWithRoles(userId);
        user.setDisplayName(request.displayName().trim());
        return UserDto.ProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changeCurrentPassword(UserDto.ChangePasswordRequest request) {
        Long userId = CurrentUser.require().id();
        UserAccount user = requireWithRoles(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public Page<UserDto.ProfileResponse> listAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserDto.ProfileResponse::from);
    }

    private UserAccount requireWithRoles(Long userId) {
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new NotFoundException("User", userId));
    }
}
