package com.hunter.auth;

import java.util.Locale;

import com.hunter.auth.dto.RegistrationRequest;
import com.hunter.auth.dto.RegistrationResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.common.validation.InputValidation;
import com.hunter.entity.UserRoleAssignment;
import com.hunter.entity.UserRoleAssignmentId;
import com.hunter.repository.UserRoleAssignmentRepository;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.workspace.Company;
import com.hunter.workspace.CompanyRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_LENGTH = 1024;
    private static final String CONFLICT_MSG = "Email or company domain already registered";

    private final CompanyRepository companies;
    private final UserAccountRepository users;
    private final UserRoleAssignmentRepository userRoleAssignments;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(CompanyRepository companies, UserAccountRepository users,
            UserRoleAssignmentRepository userRoleAssignments, PasswordEncoder passwordEncoder) {
        this.companies = companies;
        this.users = users;
        this.userRoleAssignments = userRoleAssignments;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Registration details are required");
        }

        ValidatedAccount account = validateAccountFields(request.name(), request.email(), request.password());
        String companyName = InputValidation.requireText(
                request.companyName(), 255, "Company name is required and must be at most 255 characters");
        String domain = InputValidation.requireText(
                        request.companyDomain(), 253, "Company domain is required and must be at most 253 characters")
                .toLowerCase(Locale.ROOT);
        if (!InputValidation.isValidDomain(domain)) {
            throw ApiException.badRequest("Company domain format is invalid");
        }

        if (companies.existsByDomainIgnoreCase(domain) || users.existsByEmailIgnoreCase(account.email())) {
            throw ApiException.conflict(CONFLICT_MSG);
        }

        String passwordHash = passwordEncoder.encode(account.password());
        Company company = companies.save(new Company(companyName, domain));
        UserAccount user = users.save(UserAccount.workspaceUser(company.getId(), account.name(), account.email(), passwordHash));
        userRoleAssignments.save(new UserRoleAssignment(new UserRoleAssignmentId(user.getId(), 2)));
        return new RegistrationResponse(user.getId(), company.getId());
    }

    private ValidatedAccount validateAccountFields(String rawName, String rawEmail, String password) {
        String name = InputValidation.requireText(
                rawName, 255, "Name is required and must be at most 255 characters");
        String email = InputValidation.requireText(
                rawEmail, 255, "Email is required and must be at most 255 characters");
        if (!InputValidation.isValidEmail(email)) {
            throw ApiException.badRequest("Email format is invalid");
        }
        if (!InputValidation.isValidPassword(password, MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH, false)) {
            throw ApiException.badRequest(
                    "Password must be between " + MIN_PASSWORD_LENGTH + " and " + MAX_PASSWORD_LENGTH + " characters and cannot be blank");
        }
        return new ValidatedAccount(name, email, password);
    }

    private record ValidatedAccount(String name, String email, String password) {}
}
