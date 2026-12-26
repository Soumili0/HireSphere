package com.hiresphere.ai.repository;

import com.hiresphere.ai.entity.InterviewFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InterviewFeedbackRepository extends JpaRepository<InterviewFeedback, Long> {
    List<InterviewFeedback> findBySessionIdOrderByIdAsc(Long sessionId);
}
