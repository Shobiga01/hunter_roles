package com.hunter.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hunter.common.exception.GlobalExceptionHandler;
import com.hunter.security.SecurityConfig;
import com.hunter.security.WorkspaceAccess;
import com.hunter.service.IcpService;
import com.hunter.user.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IcpController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        WorkspaceAccess.class
})
@TestPropertySource(properties = "hunter.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class IcpControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IcpService icpService;

    @MockitoBean
    private UserAccountRepository users;

    @Test
    void patchIcpInDifferentWorkspaceReturnsForbiddenWithMessage() throws Exception {
        when(users.canAccessWorkspace(77, 1)).thenReturn(false);

        mockMvc.perform(patch("/workspaces/1/icps/1")
                        .with(jwt().jwt(j -> j.subject("77")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Enterprise SaaS-1"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value(
                        "Access denied: you do not have permission to access this workspace or perform this action"));
    }

    @Test
    void deleteIcpWithoutAdminReturnsForbiddenWithMessage() throws Exception {
        when(users.isAdmin(77)).thenReturn(false);

        mockMvc.perform(delete("/workspaces/1/icps/1")
                        .with(jwt().jwt(j -> j.subject("77"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value(
                        "Access denied: you do not have permission to access this workspace or perform this action"));
    }

    @Test
    void createIcpWithMalformedJsonReturnsBadRequestWithMessage() throws Exception {
        when(users.canAccessWorkspace(77, 1)).thenReturn(true);

        mockMvc.perform(post("/workspaces/1/icps")
                        .with(jwt().jwt(j -> j.subject("77")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(
                        "Invalid request body: malformed JSON or invalid field value"));
    }
}
