package com.hiresphere.notification.repository;

import com.hiresphere.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * All notifications for a user, newest first (FR-NOT-02).
     * HIGH priority notifications are sorted first on the frontend.
     */
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Unread count — useful for badge on the bell icon. */
    long countByUserIdAndReadFalse(Long userId);
}
