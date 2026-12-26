package com.hiresphere.notification.service;

import com.hiresphere.auth.entity.User;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.notification.dto.NotificationResponse;
import com.hiresphere.notification.entity.*;
import com.hiresphere.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Creates and manages in-app notifications (FR-NOT-01, FR-NOT-02).
 *
 * <p>Called by other services when events occur:
 * <ul>
 *   <li>ApplicationService → application status changes</li>
 *   <li>AdminService       → company verified / rejected / suspended</li>
 *   <li>JobService         → job approved / removed</li>
 * </ul>
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                                UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // -------------------------------------------------------------------------
    // Factory methods — called from other services
    // -------------------------------------------------------------------------

    /** Application status changed — notify the student (FR-APP-07). */
    @Transactional
    public void notifyApplicationStatusChange(Long studentUserId,
                                               String jobTitle,
                                               String newStatus,
                                               Long applicationId) {
        create(studentUserId,
               "Your application for \"" + jobTitle + "\" has been updated to: " + newStatus,
               NotificationType.APPLICATION_STATUS_CHANGE,
               NotificationPriority.NORMAL,
               applicationId);
    }

    /** Company verified — notify the company user (FR-NOT-01). */
    @Transactional
    public void notifyCompanyVerified(Long companyUserId) {
        create(companyUserId,
               "Your company has been verified! You can now post jobs.",
               NotificationType.COMPANY_VERIFIED,
               NotificationPriority.NORMAL,
               null);
    }

    /** Company rejected — notify the company user. */
    @Transactional
    public void notifyCompanyRejected(Long companyUserId, String reason) {
        create(companyUserId,
               "Your company registration was rejected. Reason: " + reason,
               NotificationType.COMPANY_REJECTED,
               NotificationPriority.NORMAL,
               null);
    }

    /** Company suspended — notify the company user (FR-ADM-12). */
    @Transactional
    public void notifyCompanySuspended(Long companyUserId) {
        create(companyUserId,
               "Your company account has been suspended. All your job postings are now hidden.",
               NotificationType.COMPANY_SUSPENDED,
               NotificationPriority.NORMAL,
               null);
    }

    /** Job approved by admin — notify the company user (FR-NOT-01). */
    @Transactional
    public void notifyJobApproved(Long companyUserId, String jobTitle, Long jobId) {
        create(companyUserId,
               "Your job \"" + jobTitle + "\" has been approved and is now visible to students.",
               NotificationType.JOB_APPROVED,
               NotificationPriority.NORMAL,
               jobId);
    }

    /** Job removed by admin — notify the company user (FR-NOT-01). */
    @Transactional
    public void notifyJobRemoved(Long companyUserId, String jobTitle, Long jobId) {
        create(companyUserId,
               "Your job \"" + jobTitle + "\" has been removed by an administrator.",
               NotificationType.JOB_REMOVED,
               NotificationPriority.NORMAL,
               jobId);
    }

    /** New matching job published — notify a student (FR-REC-01). */
    @Transactional
    public void notifyNewMatchingJob(Long studentUserId, String jobTitle, Long jobId) {
        create(studentUserId,
               "New job matching your preferences: \"" + jobTitle + "\"",
               NotificationType.NEW_MATCHING_JOB,
               NotificationPriority.NORMAL,
               jobId);
    }

    /** Followed company published a job (FR-NOT-05). Priority flag for High follows. */
    @Transactional
    public void notifyFollowedCompanyNewJob(Long studentUserId, String companyName,
                                             String jobTitle, Long jobId, boolean highPriority) {
        NotificationPriority priority = highPriority
                ? NotificationPriority.HIGH : NotificationPriority.NORMAL;
        String msg = highPriority
                ? "⭐ Priority: " + companyName + " posted a new job: \"" + jobTitle + "\""
                : companyName + " posted a new job: \"" + jobTitle + "\"";
        create(studentUserId, msg, NotificationType.FOLLOWED_COMPANY_NEW_JOB, priority, jobId);
    }

    // -------------------------------------------------------------------------
    // User-facing: list and mark read
    // -------------------------------------------------------------------------

    /** All notifications for the authenticated user, newest first (FR-NOT-02). */
    public List<NotificationResponse> getUserNotifications(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Unread notification count. */
    public long getUnreadCount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return notificationRepository.countByUserIdAndReadFalse(user.getId());
    }

    /** Mark a single notification as read (FR-NOT-02). */
    @Transactional
    public void markRead(String email, Long notificationId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getUser().getId().equals(user.getId())) {
            throw new com.hiresphere.common.exception.BadRequestException(
                    "You do not own this notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    /** Mark all notifications as read for the user. */
    @Transactional
    public void markAllRead(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .forEach(n -> n.setRead(true));
    }

    // -------------------------------------------------------------------------
    // Internal
    // -------------------------------------------------------------------------

    private void create(Long userId, String message, NotificationType type,
                        NotificationPriority priority, Long referenceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        n.setType(type);
        n.setPriority(priority);
        n.setReferenceId(referenceId);
        notificationRepository.save(n);
    }

    private NotificationResponse toResponse(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.setId(n.getId());
        r.setMessage(n.getMessage());
        r.setType(n.getType().name());
        r.setPriority(n.getPriority().name());
        r.setRead(n.isRead());
        r.setReferenceId(n.getReferenceId());
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
