package com.knowledgejourney.identity;

import com.jayway.jsonpath.JsonPath;
import com.knowledgejourney.identity.entity.Role;
import com.knowledgejourney.identity.entity.RoleName;
import com.knowledgejourney.identity.entity.UserAccount;
import com.knowledgejourney.identity.repository.RoleRepository;
import com.knowledgejourney.identity.repository.UserAccountRepository;
import com.knowledgejourney.identity.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    private Role userRole;
    private Role adminRole;

    @BeforeEach
    void ensureRolesExist() {
        userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_USER)));
        adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN)));
    }

    @Test
    void registerAssignsOnlyUserRoleAndPreventsDuplicates() throws Exception {
        // Extra roles field in payload must be ignored — public registration never grants ADMIN.
        MvcResult registered = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "Learner@Example.com",
                                  "password": "Password123!",
                                  "displayName": "Test Learner",
                                  "roles": ["ROLE_ADMIN"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("learner@example.com"))
                .andExpect(jsonPath("$.data.user.roles", contains("ROLE_USER")))
                .andReturn();

        String accessToken = JsonPath.read(registered.getResponse().getContentAsString(), "$.data.accessToken");

        // Duplicate email (case-insensitive) -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "learner@example.com",
                                  "password": "AnotherPassword1!",
                                  "displayName": "Duplicate"
                                }
                                """))
                .andExpect(status().isConflict());

        // Weak/short password -> 400 Bad Request
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "short@example.com",
                                  "password": "short",
                                  "displayName": "Short"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // /api/users/me works with valid access token and never exposes passwordHash
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("learner@example.com"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        // Update profile works for authenticated caller
        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName": "Updated Learner"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("Updated Learner"));
    }

    @Test
    void loginRefreshRotationPasswordChangeAndLogoutFlow() throws Exception {
        UserAccount user = new UserAccount();
        user.setEmail("member@example.com");
        user.setPasswordHash(passwordEncoder.encode("InitialPass1!"));
        user.setDisplayName("Member");
        user.setEnabled(true);
        user.getRoles().add(userRole);
        userRepository.save(user);

        // Wrong password and unknown email share generic 401 message
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@example.com","password":"WrongPassword!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"missing@example.com","password":"WrongPassword!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));

        // Valid login
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@example.com","password":"InitialPass1!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String firstRefresh = JsonPath.read(loginRes.getResponse().getContentAsString(), "$.data.refreshToken");

        // Refresh rotates token
        MvcResult refreshRes = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(firstRefresh)))
                .andExpect(status().isOk())
                .andReturn();

        String secondAccess = JsonPath.read(refreshRes.getResponse().getContentAsString(), "$.data.accessToken");
        String secondRefresh = JsonPath.read(refreshRes.getResponse().getContentAsString(), "$.data.refreshToken");

        // Reusing rotated token fails -> 401
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(firstRefresh)))
                .andExpect(status().isUnauthorized());

        // Wrong current password rejected -> 400
        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secondAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"wrong","newPassword":"NewPassword2!"}
                                """))
                .andExpect(status().isBadRequest());

        // Valid password change revokes active refresh tokens
        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secondAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"InitialPass1!","newPassword":"NewPassword2!"}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(secondRefresh)))
                .andExpect(status().isUnauthorized());

        // Login with new password succeeds, then logout revokes token
        MvcResult reloginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@example.com","password":"NewPassword2!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String thirdRefresh = JsonPath.read(reloginRes.getResponse().getContentAsString(), "$.data.refreshToken");

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(thirdRefresh)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(thirdRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleBasedAuthorizationProtectsCatalogWritesAndAdminRoutes() throws Exception {
        UserAccount admin = new UserAccount();
        admin.setEmail("admin@example.com");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.setDisplayName("Admin");
        admin.setEnabled(true);
        admin.getRoles().add(adminRole);
        UserAccount savedAdmin = userRepository.save(admin);

        String userToken = jwtTokenService.issueAccessToken(999L, "user@example.com", List.of("ROLE_USER"));
        String adminToken = jwtTokenService.issueAccessToken(
                savedAdmin.getId(), savedAdmin.getEmail(), List.of("ROLE_ADMIN"));

        // Public catalog reads stay open
        mockMvc.perform(get("/api/resources")).andExpect(status().isOk());
        mockMvc.perform(get("/api/domains")).andExpect(status().isOk());

        // Unauthenticated requests to protected endpoints -> 401
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/domains")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Physics"}
                                """))
                .andExpect(status().isUnauthorized());

        // ROLE_USER cannot mutate catalog or read admin user list -> 403
        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/domains")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Physics"}
                                """))
                .andExpect(status().isForbidden());

        // Invalid token -> 401
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.value"))
                .andExpect(status().isUnauthorized());

        // ROLE_ADMIN can create catalog resources and list users
        mockMvc.perform(post("/api/domains")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Physics"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].email").value("admin@example.com"))
                .andExpect(jsonPath("$.data.items[0].passwordHash").doesNotExist());
    }
}
