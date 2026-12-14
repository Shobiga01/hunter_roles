package com.hunter.auth;

import java.sql.SQLException;

import com.hunter.auth.dto.AdminRegistrationRequest;
import com.hunter.auth.dto.AdminRegistrationResponse;
import com.hunter.auth.dto.LoginRequest;
import com.hunter.auth.dto.LoginResponse;
import com.hunter.auth.dto.RegistrationRequest;
import com.hunter.auth.dto.RegistrationResponse;
import com.hunter.common.exception.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final RegistrationService registrationService;

    public AuthController(AuthService authService, RegistrationService registrationService) {
        this.authService = authService;
        this.registrationService = registrationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@RequestBody RegistrationRequest request) {
        try {
            return registrationService.register(request);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw ApiException.conflict("Email or company domain already registered");
            }
            throw ex;
        }
    }

    @PostMapping("/register-admin")
    public ResponseEntity<AdminRegistrationResponse> registerAdmin(@RequestBody AdminRegistrationRequest request) {
        try {
            AdminRegistrationResponse response = registrationService.registerAdmin(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .cacheControl(CacheControl.noStore())
                    .body(response);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw ApiException.conflict("Email already registered");
            }
            throw ex;
        }
    }
}
