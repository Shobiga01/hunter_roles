package com.hunter.auth;

import java.util.Locale;

import com.hunter.auth.dto.AdminRegistrationRequest;
import com.hunter.auth.dto.AdminRegistrationResponse;
import com.hunter.auth.dto.RegistrationRequest;
import com.hunter.auth.dto.RegistrationResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.common.validation.InputValidation;
import com.hunter.security.JwtTokenService;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.workspace.Company;
import com.hunter.workspace.CompanyRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private static final String INVALID_DETAILS_MSG = "Invalid registration details";
    private static final String CONFLICT_MSG = "Email or company domain already registered";

    private final CompanyRepository companies;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public RegistrationService(CompanyRepository companies, UserAccountRepository users,
            PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService) {
        this.companies = companies;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        if (request == null) {
            throw ApiException.badRequest(INVALID_DETAILS_MSG);
        }

        String name = InputValidation.requireText(request.name(), 255, INVALID_DETAILS_MSG);
        String email = InputValidation.requireText(request.email(), 255, INVALID_DETAILS_MSG);
        String companyName = InputValidation.requireText(request.companyName(), 255, INVALID_DETAILS_MSG);
        String domain = InputValidation.requireText(request.companyDomain(), 253, INVALID_DETAILS_MSG)
                .toLowerCase(Locale.ROOT);
        String password = request.password();
        if (!InputValidation.isValidEmail(email) || !InputValidation.isValidDomain(domain)
                || !InputValidation.isValidPassword(password, 12, 1024, false)) {
            throw ApiException.badRequest(INVALID_DETAILS_MSG);
        }

        if (companies.existsByDomainIgnoreCase(domain) || users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict(CONFLICT_MSG);
        }

        String passwordHash = passwordEncoder.encode(password);
        Company company = companies.save(new Company(companyName, domain));
        UserAccount user = users.save(UserAccount.workspaceUser(company.getId(), name, email, passwordHash));
        return new RegistrationResponse(user.getId(), company.getId());
    }

    @Transactional
    public AdminRegistrationResponse registerAdmin(AdminRegistrationRequest request) {
        if (request == null) {
            throw ApiException.badRequest(INVALID_DETAILS_MSG);
        }

        String name = InputValidation.requireText(request.name(), 255, INVALID_DETAILS_MSG);
        String email = InputValidation.requireText(request.email(), 255, INVALID_DETAILS_MSG);
        String password = request.password();
        if (!InputValidation.isValidEmail(email)
                || !InputValidation.isValidPassword(password, 12, 1024, false)) {
            throw ApiException.badRequest(INVALID_DETAILS_MSG);
        }

        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Email already registered");
        }

        String passwordHash = passwordEncoder.encode(password);
        UserAccount admin = users.save(UserAccount.admin(name, email, passwordHash));
        String accessToken = jwtTokenService.issueAccessToken(admin.getId());
        return new AdminRegistrationResponse(
                admin.getId(), accessToken, "Bearer", JwtTokenService.TOKEN_TTL_SECONDS);
    }
}
