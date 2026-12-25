package com.knowledgejourney.identity.controller;

import com.knowledgejourney.common.api.ApiResponse;
import com.knowledgejourney.identity.dto.UserDto;
import com.knowledgejourney.identity.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserDto.ProfileResponse>> me() {
        return ResponseEntity.ok(ApiResponse.success("Profile fetched", userService.getCurrentProfile()));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserDto.ProfileResponse>> updateMe(
            @Valid @RequestBody UserDto.UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated", userService.updateCurrentProfile(request)));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody UserDto.ChangePasswordRequest request
    ) {
        userService.changeCurrentPassword(request);
        return ResponseEntity.noContent().build();
    }
}
