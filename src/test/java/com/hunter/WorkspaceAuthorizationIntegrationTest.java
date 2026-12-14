package com.hunter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.hunter.auth.dto.LoginRequest;
import com.hunter.auth.dto.LoginResponse;
import com.hunter.auth.dto.RegistrationRequest;
import com.hunter.auth.dto.RegistrationResponse;
import com.hunter.user.AccountProvisioning;
import com.hunter.user.ProvisioningProperties;
import com.hunter.user.UserAccountRepository;
import com.hunter.workspace.dto.WorkspaceResponse;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "hunter.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                "hunter.auth.provision.enabled=true",
                "hunter.auth.provision.role=ADMIN",
                "hunter.auth.provision.name=Global Admin",
                "hunter.auth.provision.email=admin@hunter.test",
                "hunter.auth.provision.password=admin-secret-password-123"
        })
class WorkspaceAuthorizationIntegrationTest {
    private static EmbeddedPostgres postgres;

    @LocalServerPort
    private int port;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeAll
    static void startPostgres() throws IOException {
        postgres = EmbeddedPostgres.builder().start();
    }

    @AfterAll
    static void stopPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
    }

    @Test
    void endToEndRegistrationLoginAndWorkspaceAuthorizationAgainstPostgres() throws Exception {
        RestClient client = RestClient.create("http://localhost:" + port);

        // 1. Verify provisioned ADMIN exists in PostgreSQL with NULL company_id
        try (Connection conn = postgres.getPostgresDatabase().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT role, company_id FROM users WHERE email = ?")) {
            ps.setString(1, "admin@hunter.test");
            try (ResultSet rs = ps.executeQuery()) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("role")).isEqualTo("ADMIN");
                assertThat(rs.getObject("company_id")).isNull();
            }
        }

        // 2. Register Workspace A + User A (defaults to USER)
        ResponseEntity<RegistrationResponse> regA = post(client, "/auth/register",
                new RegistrationRequest("User One", "one@alpha.test", "alpha-password-1234", "Alpha Inc", "ALPHA.TEST"),
                RegistrationResponse.class);
        assertThat(regA.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        RegistrationResponse bodyA = regA.getBody();
        assertThat(bodyA).isNotNull();

        try (Connection conn = postgres.getPostgresDatabase().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT role, company_id FROM users WHERE id = ?")) {
            ps.setInt(1, bodyA.userId());
            try (ResultSet rs = ps.executeQuery()) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("role")).isEqualTo("USER");
                assertThat(rs.getInt("company_id")).isEqualTo(bodyA.companyId());
            }
        }

        // 3. Register Workspace B + User B
        ResponseEntity<RegistrationResponse> regB = post(client, "/auth/register",
                new RegistrationRequest("User Two", "two@beta.test", "beta-password-1234", "Beta LLC", "beta.test"),
                RegistrationResponse.class);
        assertThat(regB.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        RegistrationResponse bodyB = regB.getBody();
        assertThat(bodyB).isNotNull();

        // 4. Case-insensitive duplicate email & domain conflicts return 409
        assertThat(postStatus(client, "/auth/register",
                new RegistrationRequest("Dup Email", "ONE@ALPHA.TEST", "another-password-123", "Gamma", "gamma.test")))
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(postStatus(client, "/auth/register",
                new RegistrationRequest("Dup Domain", "new@alpha.test", "another-password-123", "Alpha 2", "alpha.test")))
                .isEqualTo(HttpStatus.CONFLICT);

        // 5. Login as User A, User B, and Global Admin
        ResponseEntity<LoginResponse> loginA = post(client, "/auth/login",
                new LoginRequest("ONE@alpha.test", "alpha-password-1234"), LoginResponse.class);
        assertThat(loginA.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(loginA.getHeaders().getCacheControl()).isEqualTo("no-store");
        String tokenA = loginA.getBody().accessToken();

        String tokenB = post(client, "/auth/login",
                new LoginRequest("two@beta.test", "beta-password-1234"), LoginResponse.class)
                .getBody().accessToken();

        String adminToken = post(client, "/auth/login",
                new LoginRequest("admin@hunter.test", "admin-secret-password-123"), LoginResponse.class)
                .getBody().accessToken();

        assertThat(postStatus(client, "/auth/login",
                new LoginRequest("one@alpha.test", "wrong-password")))
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        // 6. Enforce workspace isolation and global ADMIN access
        assertThat(getWorkspaceStatus(client, bodyA.companyId(), null)).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(getWorkspaceStatus(client, bodyA.companyId(), "invalid.jwt.token")).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<WorkspaceResponse> userAOwn = getWorkspace(client, bodyA.companyId(), tokenA);
        assertThat(userAOwn.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(userAOwn.getBody().domain()).isEqualTo("alpha.test");

        assertThat(getWorkspaceStatus(client, bodyB.companyId(), tokenA)).isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(getWorkspace(client, bodyB.companyId(), tokenB).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWorkspaceStatus(client, bodyA.companyId(), tokenB)).isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(getWorkspace(client, bodyA.companyId(), adminToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWorkspace(client, bodyB.companyId(), adminToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getWorkspaceStatus(client, 99999, adminToken)).isEqualTo(HttpStatus.NOT_FOUND);

        // 7. Re-provisioning an existing USER email as ADMIN fails against Postgres ON CONFLICT guard
        ProvisioningProperties conflictingAdmin = new ProvisioningProperties();
        conflictingAdmin.setEnabled(true);
        conflictingAdmin.setRole("ADMIN");
        conflictingAdmin.setName("Conflict");
        conflictingAdmin.setEmail("one@alpha.test");
        conflictingAdmin.setPassword("conflict-password-123");

        assertThatThrownBy(() -> new AccountProvisioning(conflictingAdmin, users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
    }

    private static <T> ResponseEntity<T> post(RestClient client, String uri, Object body, Class<T> type) {
        return client.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(type);
    }

    private static HttpStatus postStatus(RestClient client, String uri, Object body) {
        return client.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange((req, res) -> HttpStatus.valueOf(res.getStatusCode().value()));
    }

    private static ResponseEntity<WorkspaceResponse> getWorkspace(RestClient client, int companyId, String token) {
        return client.get()
                .uri("/workspaces/{id}", companyId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .toEntity(WorkspaceResponse.class);
    }

    private static HttpStatus getWorkspaceStatus(RestClient client, int companyId, String token) {
        RestClient.RequestHeadersSpec<?> spec = client.get().uri("/workspaces/{id}", companyId);
        if (token != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return spec.exchange((req, res) -> HttpStatus.valueOf(res.getStatusCode().value()));
    }
}
