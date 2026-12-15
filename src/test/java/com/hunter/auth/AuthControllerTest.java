package com.hunter.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLException;
import java.util.Optional;

import com.hunter.common.exception.GlobalExceptionHandler;
import com.hunter.security.JwtTokenService;
import com.hunter.security.SecurityConfig;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.workspace.Company;
import com.hunter.workspace.CompanyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        AuthService.class,
        RegistrationService.class,
        JwtTokenService.class
})
@TestPropertySource(properties = "hunter.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserAccountRepository users;

    @MockitoBean
    private CompanyRepository companies;

    @Test
    void registerCreatesCompanyAndUser() throws Exception {
        when(companies.existsByDomainIgnoreCase("acme.com")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("alice@acme.com")).thenReturn(false);
        when(companies.save(any(Company.class))).thenAnswer(inv -> {
            Company c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 10);
            return c;
        });
        when(users.save(any(UserAccount.class))).thenAnswer(inv -> {
            UserAccount u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 77);
            return u;
        });

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@acme.com",
                                  "password": "very-secure-password-123",
                                  "companyName": "Acme Corp",
                                  "companyDomain": "ACME.COM"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(77))
                .andExpect(jsonPath("$.companyId").value(10));
    }

    @Test
    void registerReturnsConflictWhenEmailAlreadyExists() throws Exception {
        when(companies.existsByDomainIgnoreCase("acme.com")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("alice@acme.com")).thenReturn(true);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@acme.com",
                                  "password": "very-secure-password-123",
                                  "companyName": "Acme Corp",
                                  "companyDomain": "acme.com"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registerTranslatesUniqueViolationToConflict() throws Exception {
        when(companies.existsByDomainIgnoreCase("acme.com")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("alice@acme.com")).thenReturn(false);
        when(companies.save(any(Company.class))).thenThrow(
                new DataIntegrityViolationException("dup", new SQLException("duplicate key", "23505")));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@acme.com",
                                  "password": "very-secure-password-123",
                                  "companyName": "Acme Corp",
                                  "companyDomain": "acme.com"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registerRejectsShortPassword() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@acme.com",
                                  "password": "short",
                                  "companyName": "Acme Corp",
                                  "companyDomain": "acme.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "Password must be between 12 and 1024 characters and cannot be blank"));
    }

    @Test
    void registerRejectsInvalidEmailWithClearMessage() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "invalid-email",
                                  "password": "very-secure-password-123",
                                  "companyName": "Acme Corp",
                                  "companyDomain": "acme.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Email format is invalid"));
    }

    @Test
    void registerAdminEndpointIsNotPubliclyAccessible() throws Exception {
        mockMvc.perform(post("/auth/register-admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "super_admin",
                                  "email": "superadmin@hunter.com",
                                  "password": "very-secure-password-123"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginIssuesBearerJwtForValidCredentials() throws Exception {
        String hash = passwordEncoder.encode("very-secure-password-123");
        UserAccount user = UserAccount.workspaceUser(10, "Alice", "alice@acme.com", hash);
        ReflectionTestUtils.setField(user, "id", 77);
        when(users.findWithCredentials("alice@acme.com")).thenReturn(Optional.of(user));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@acme.com",
                                  "password": "very-secure-password-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void loginReturnsUnauthorizedForInvalidPassword() throws Exception {
        String hash = passwordEncoder.encode("very-secure-password-123");
        UserAccount user = UserAccount.workspaceUser(10, "Alice", "alice@acme.com", hash);
        ReflectionTestUtils.setField(user, "id", 77);
        when(users.findWithCredentials("alice@acme.com")).thenReturn(Optional.of(user));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@acme.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }
}
