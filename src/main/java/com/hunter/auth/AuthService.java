package com.hunter.auth;

import com.hunter.auth.dto.LoginRequest;
import com.hunter.auth.dto.LoginResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.common.validation.InputValidation;
import com.hunter.security.JwtTokenService;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;
    private final String dummyHash;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.dummyHash = passwordEncoder.encode("unused-password");
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Login details are required");
        }
        InputValidation.requireText(request.email(), 255, "Email is required and must be at most 255 characters");
        if (!InputValidation.isValidPassword(request.password(), 1, 1024, true)) {
            throw ApiException.badRequest("Password is required and must be at most 1024 characters");
        }

        UserAccount user = users.findWithCredentials(request.email().strip()).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        if (!passwordEncoder.matches(request.password(), hash) || user == null) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        String token = tokenService.issueAccessToken(user.getId());
        return new LoginResponse(token, "Bearer", JwtTokenService.TOKEN_TTL_SECONDS);
    }
}
