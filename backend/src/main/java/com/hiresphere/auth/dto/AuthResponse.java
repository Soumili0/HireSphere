package com.hiresphere.auth.dto;

/**
 * Response returned on successful registration and login.
 *
 * <p>Contains the JWT token, the user's role, and role-specific information
 * (student name or company name and verification status).
 */
public class AuthResponse {

    private String token;
    private String role;
    private String email;
    private Long userId;
    private String message;

    // Student-specific
    private String fullName;

    // Company-specific
    private String companyName;
    private String verificationStatus;

    // --- getters / setters ---

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
