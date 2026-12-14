package com.hunter.user;

import com.hunter.common.validation.InputValidation;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "hunter.auth.provision.enabled", havingValue = "true")
@EnableConfigurationProperties(ProvisioningProperties.class)
public class AccountProvisioning implements ApplicationRunner {
    private final ProvisioningProperties properties;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public AccountProvisioning(ProvisioningProperties properties, UserAccountRepository users,
            PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String role = properties.getRole();
        Integer companyId = properties.getCompanyId();
        if (!("ADMIN".equals(role) && companyId == null)
                && !("USER".equals(role) && companyId != null && companyId > 0)) {
            throw new IllegalArgumentException("Provisioning requires ADMIN with no company or USER with a company ID");
        }

        String name = properties.getName() == null ? "" : properties.getName().strip();
        String email = properties.getEmail() == null ? "" : properties.getEmail().strip();
        String password = properties.getPassword();
        if (name.isBlank() || name.length() > 255 || !InputValidation.isValidEmail(email)
                || !InputValidation.isValidPassword(password, 1, 1024, false)) {
            throw new IllegalArgumentException("Invalid provisioning name, email, or password");
        }

        int accounts = users.provision(companyId, name, email, role, passwordEncoder.encode(password));
        if (accounts == 0) {
            throw new IllegalStateException("The provisioning account already belongs to a different role or company");
        }
    }
}
