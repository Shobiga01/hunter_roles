package com.hunter.workspace;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import com.hunter.common.exception.GlobalExceptionHandler;
import com.hunter.security.SecurityConfig;
import com.hunter.security.WorkspaceAccess;
import com.hunter.user.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WorkspaceController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        WorkspaceService.class,
        WorkspaceAccess.class
})
@TestPropertySource(properties = "hunter.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class WorkspaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompanyRepository companies;

    @MockitoBean
    private UserAccountRepository users;

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/workspaces/10"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value(
                        "Authentication required: missing, expired, or invalid access token"));
    }

    @Test
    void authorizedUserCanFetchOwnWorkspace() throws Exception {
        Company company = new Company("Acme Corp", "acme.com");
        ReflectionTestUtils.setField(company, "id", 10);
        when(users.canAccessWorkspace(77, 10)).thenReturn(true);
        when(companies.findById(10)).thenReturn(Optional.of(company));

        mockMvc.perform(get("/workspaces/10").with(jwt().jwt(j -> j.subject("77"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Acme Corp"))
                .andExpect(jsonPath("$.domain").value("acme.com"));
    }

    @Test
    void userCannotAccessAnotherWorkspace() throws Exception {
        when(users.canAccessWorkspace(77, 20)).thenReturn(false);

        mockMvc.perform(get("/workspaces/20").with(jwt().jwt(j -> j.subject("77"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value(
                        "Access denied: you do not have permission to access this workspace or perform this action"));
    }

    @Test
    void returnsNotFoundWhenAuthorizedWorkspaceDoesNotExist() throws Exception {
        when(users.canAccessWorkspace(1, 999)).thenReturn(true);
        when(companies.findById(999)).thenReturn(Optional.empty());

        mockMvc.perform(get("/workspaces/999").with(jwt().jwt(j -> j.subject("1"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Workspace not found: 999"));
    }

    @Test
    void returnsClearBadRequestForInvalidWorkspaceIdType() throws Exception {
        mockMvc.perform(get("/workspaces/not-a-number").with(jwt().jwt(j -> j.subject("1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid parameter 'companyId': expected a valid int"));
    }
}
