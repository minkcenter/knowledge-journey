package com.knowledgejourney.identity.controller;

import com.knowledgejourney.common.api.ApiResponse;
import com.knowledgejourney.common.api.PageResponse;
import com.knowledgejourney.identity.dto.UserDto;
import com.knowledgejourney.identity.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<UserDto.ProfileResponse>>> listUsers(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<UserDto.ProfileResponse> result = userService.listAllUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success("Users fetched", PageResponse.of(result)));
    }
}
