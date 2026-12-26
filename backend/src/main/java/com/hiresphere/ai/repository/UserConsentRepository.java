package com.hiresphere.ai.repository;

import com.hiresphere.ai.entity.UserConsent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserConsentRepository extends JpaRepository<UserConsent, Long> {

    Optional<UserConsent> findByUserIdAndConsentType(Long userId, String consentType);
}
