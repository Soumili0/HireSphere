package com.hiresphere.auth.controller;

import com.hiresphere.auth.dto.*;
import com.hiresphere.auth.service.AuthService;
import com.hiresphere.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication and user management endpoints (Phase 1).
 *
 * <p>Public endpoints (no JWT required):
 * <ul>
 *   <li>POST /api/auth/register/student</li>
 *   <li>POST /api/auth/register/company</li>
 *   <li>POST /api/auth/login</li>
 * </ul>
 *
 * <p>Authenticated endpoints:
 * <ul>
 *   <li>GET /api/auth/me — returns the current user's profile</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login, and current user info")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/student")
    @Operation(summary = "Register a new student", description = "FR-AUTH-01")
    public ResponseEntity<ApiResponse<AuthResponse>> registerStudent(
            @Valid @RequestBody RegisterStudentRequest request) {
        AuthResponse response = authService.registerStudent(request);
        return ResponseEntity.ok(ApiResponse.ok("Student registered successfully", response));
    }

    @PostMapping("/register/company")
    @Operation(summary = "Register a new company",
            description = "FR-AUTH-02 — account is created with PENDING verification status")
    public ResponseEntity<ApiResponse<AuthResponse>> registerCompany(
            @Valid @RequestBody RegisterCompanyRequest request) {
        AuthResponse response = authService.registerCompany(request);
        return ResponseEntity.ok(ApiResponse.ok("Company registered successfully", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with email and password",
            description = "FR-AUTH-03 — returns a JWT. Rate limited per NFR-SEC-09.")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        AuthResponse response = authService.login(request, httpRequest);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current authenticated user's profile",
            description = "Returns role-specific profile information")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(Authentication authentication) {
        UserResponse response = authService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
