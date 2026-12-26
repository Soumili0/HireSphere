package com.hiresphere.auth.service;

import com.hiresphere.auth.dto.*;
import com.hiresphere.auth.entity.*;
import com.hiresphere.auth.repository.LoginAttemptRepository;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.DuplicateResourceException;
import com.hiresphere.common.exception.RateLimitExceededException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.common.security.JwtUtil;
import com.hiresphere.company.entity.CompanyProfile;
import com.hiresphere.company.entity.VerificationStatus;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.student.entity.StudentProfile;
import com.hiresphere.student.repository.StudentProfileRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Authentication and user management service (Phase 1).
 *
 * <p>Implements:
 * <ul>
 *   <li>Student registration (FR-AUTH-01)</li>
 *   <li>Company registration with PENDING status (FR-AUTH-02, FR-ADM-08)</li>
 *   <li>Login with JWT (FR-AUTH-03)</li>
 *   <li>BCrypt password hashing (FR-AUTH-04, NFR-SEC-01)</li>
 *   <li>Duplicate email rejection (FR-AUTH-06)</li>
 *   <li>Account status check — deactivated users cannot log in (FR-AUTH-08)</li>
 *   <li>Login rate limiting (NFR-SEC-09)</li>
 * </ul>
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /** NFR-SEC-09: after this many failed attempts, further logins are blocked. */
    private static final int MAX_FAILED_ATTEMPTS = 5;

    /** NFR-SEC-09: the rate-limit window and block duration in minutes. */
    private static final int RATE_LIMIT_WINDOW_MINUTES = 15;

    public AuthService(UserRepository userRepository,
                       StudentProfileRepository studentProfileRepository,
                       CompanyProfileRepository companyProfileRepository,
                       LoginAttemptRepository loginAttemptRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.loginAttemptRepository = loginAttemptRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * Register a new student (FR-AUTH-01).
     * Creates a User with role STUDENT and a linked StudentProfile.
     */
    @Transactional
    public AuthResponse registerStudent(RegisterStudentRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.STUDENT);
        user.setStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);
        user = userRepository.save(user);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setFullName(request.getFullName());
        profile.setCollege(request.getCollege());
        profile.setDegree(request.getDegree());
        profile.setGraduationYear(request.getGraduationYear());
        profile.setCgpa(request.getCgpa());
        studentProfileRepository.save(profile);

        return buildAuthResponse(user, profile, null, "Registration successful");
    }

    /**
     * Register a new company (FR-AUTH-02, FR-ADM-08).
     * Creates a User with role COMPANY and a linked CompanyProfile
     * with verification_status = PENDING. The account cannot post jobs
     * until an administrator verifies it (BR-01).
     */
    @Transactional
    public AuthResponse registerCompany(RegisterCompanyRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (companyProfileRepository.existsByRegistrationNo(request.getRegistrationNo())) {
            throw new DuplicateResourceException("Registration number is already in use");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.COMPANY);
        user.setStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);
        user = userRepository.save(user);

        CompanyProfile profile = new CompanyProfile();
        profile.setUser(user);
        profile.setCompanyName(request.getCompanyName());
        profile.setIndustry(request.getIndustry());
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setContactPerson(request.getContactPerson());
        profile.setContactPhone(request.getContactPhone());
        profile.setRegistrationNo(request.getRegistrationNo());
        profile.setWebsite(request.getWebsite());
        profile.setOfficialEmail(request.getOfficialEmail());
        companyProfileRepository.save(profile);

        return buildAuthResponse(user, null, profile,
                "Registration successful. Your account is pending verification.");
    }

    /**
     * Authenticate a user and return a JWT (FR-AUTH-03).
     *
     * <p>Applies login rate limiting (NFR-SEC-09) and blocks deactivated
     * accounts (FR-AUTH-08). A failed attempt is recorded for both unknown
     * emails and wrong passwords so the rate-limit count is accurate.
     */
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String email = request.getEmail();
        String ipAddress = getClientIp(httpRequest);

        checkRateLimit(email, ipAddress);

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            recordLoginAttempt(email, ipAddress, false);
            throw new BadCredentialsException("Invalid email or password");
        }

        if (user.getStatus() == AccountStatus.INACTIVE) {
            recordLoginAttempt(email, ipAddress, false);
            throw new BadRequestException(
                    "Your account has been deactivated. Please contact the administrator.");
        }

        recordLoginAttempt(email, ipAddress, true);

        StudentProfile studentProfile = null;
        CompanyProfile companyProfile = null;

        if (user.getRole() == Role.STUDENT) {
            studentProfile = studentProfileRepository.findByUserId(user.getId()).orElse(null);
        } else if (user.getRole() == Role.COMPANY) {
            companyProfile = companyProfileRepository.findByUserId(user.getId()).orElse(null);
        }

        return buildAuthResponse(user, studentProfile, companyProfile, "Login successful");
    }

    /**
     * Return the authenticated user's profile (FR-AUTH-05).
     */
    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserResponse response = new UserResponse();
        response.setUserId(user.getId());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole().name());
        response.setStatus(user.getStatus().name());
        response.setEmailVerified(user.isEmailVerified());

        if (user.getRole() == Role.STUDENT) {
            studentProfileRepository.findByUserId(user.getId()).ifPresent(profile -> {
                response.setFullName(profile.getFullName());
                response.setCollege(profile.getCollege());
                response.setDegree(profile.getDegree());
                response.setGraduationYear(profile.getGraduationYear());
                response.setCgpa(profile.getCgpa());
            });
        } else if (user.getRole() == Role.COMPANY) {
            companyProfileRepository.findByUserId(user.getId()).ifPresent(profile -> {
                response.setCompanyName(profile.getCompanyName());
                response.setIndustry(profile.getIndustry());
                response.setVerificationStatus(profile.getVerificationStatus().name());
                response.setContactPerson(profile.getContactPerson());
                response.setWebsite(profile.getWebsite());
            });
        }

        return response;
    }

    // --- rate limiting (NFR-SEC-09) ---

    private void checkRateLimit(String email, String ipAddress) {
        LocalDateTime windowStart = LocalDateTime.now().minusMinutes(RATE_LIMIT_WINDOW_MINUTES);

        long emailFailures = loginAttemptRepository
                .countByEmailAndAttemptedAtAfterAndSuccessFalse(email, windowStart);
        long ipFailures = loginAttemptRepository
                .countByIpAddressAndAttemptedAtAfterAndSuccessFalse(ipAddress, windowStart);

        if (emailFailures >= MAX_FAILED_ATTEMPTS || ipFailures >= MAX_FAILED_ATTEMPTS) {
            throw new RateLimitExceededException(
                    "Too many failed login attempts. Please try again after "
                            + RATE_LIMIT_WINDOW_MINUTES + " minutes.");
        }
    }

    private void recordLoginAttempt(String email, String ipAddress, boolean success) {
        LoginAttempt attempt = new LoginAttempt();
        attempt.setEmail(email);
        attempt.setIpAddress(ipAddress);
        attempt.setSuccess(success);
        loginAttemptRepository.save(attempt);
    }

    // --- helpers ---

    private AuthResponse buildAuthResponse(User user, StudentProfile studentProfile,
                                            CompanyProfile companyProfile, String message) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());

        AuthResponse response = new AuthResponse();
        response.setToken(token);
        response.setRole(user.getRole().name());
        response.setEmail(user.getEmail());
        response.setUserId(user.getId());
        response.setMessage(message);

        if (studentProfile != null) {
            response.setFullName(studentProfile.getFullName());
        }

        if (companyProfile != null) {
            response.setCompanyName(companyProfile.getCompanyName());
            response.setVerificationStatus(companyProfile.getVerificationStatus().name());
        }

        return response;
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null ? remoteAddr : "unknown";
    }
}
