package com.hunter.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

class AccountProvisioningTest {
    private UserAccountRepository users;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        users = mock(UserAccountRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-hash");
    }

    @Test
    void provisionsAdminWithoutCompany() {
        ProvisioningProperties props = validProps("ADMIN", null);
        when(users.provision(isNull(), eq("Admin"), eq("admin@hunter.io"), eq("ADMIN"), eq("encoded-hash")))
                .thenReturn(1);

        new AccountProvisioning(props, users, passwordEncoder).run(new DefaultApplicationArguments());

        verify(users).provision(null, "Admin", "admin@hunter.io", "ADMIN", "encoded-hash");
    }

    @Test
    void provisionsUserWithCompany() {
        ProvisioningProperties props = validProps("USER", 42);
        when(users.provision(eq(42), eq("Admin"), eq("admin@hunter.io"), eq("USER"), eq("encoded-hash")))
                .thenReturn(1);

        new AccountProvisioning(props, users, passwordEncoder).run(new DefaultApplicationArguments());

        verify(users).provision(42, "Admin", "admin@hunter.io", "USER", "encoded-hash");
    }

    @Test
    void rejectsAdminWithCompanyOrUserWithoutCompany() {
        assertThatThrownBy(() -> new AccountProvisioning(validProps("ADMIN", 1), users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new AccountProvisioning(validProps("USER", null), users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMalformedEmailOrMissingName() {
        ProvisioningProperties badEmail = validProps("ADMIN", null);
        badEmail.setEmail("@");

        assertThatThrownBy(() -> new AccountProvisioning(badEmail, users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalArgumentException.class);

        ProvisioningProperties nullName = validProps("ADMIN", null);
        nullName.setName(null);

        assertThatThrownBy(() -> new AccountProvisioning(nullName, users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void throwsWhenAccountConflictsWithExistingRoleOrCompany() {
        ProvisioningProperties props = validProps("ADMIN", null);
        when(users.provision(isNull(), eq("Admin"), eq("admin@hunter.io"), eq("ADMIN"), eq("encoded-hash")))
                .thenReturn(0);

        assertThatThrownBy(() -> new AccountProvisioning(props, users, passwordEncoder)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
    }

    private static ProvisioningProperties validProps(String role, Integer companyId) {
        ProvisioningProperties props = new ProvisioningProperties();
        props.setEnabled(true);
        props.setRole(role);
        props.setCompanyId(companyId);
        props.setName("Admin");
        props.setEmail("admin@hunter.io");
        props.setPassword("correct-horse-battery-staple");
        return props;
    }
}
