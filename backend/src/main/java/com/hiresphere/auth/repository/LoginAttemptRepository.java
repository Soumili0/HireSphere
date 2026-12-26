package com.hiresphere.auth.repository;

import com.hiresphere.auth.entity.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    /** Count failed attempts for an email within the given window (NFR-SEC-09). */
    long countByEmailAndAttemptedAtAfterAndSuccessFalse(String email, LocalDateTime after);

    /** Count failed attempts for an IP address within the given window (NFR-SEC-09). */
    long countByIpAddressAndAttemptedAtAfterAndSuccessFalse(String ipAddress, LocalDateTime after);
}
