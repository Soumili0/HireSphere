package com.hiresphere.ai.repository;

import com.hiresphere.ai.entity.ChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatHistoryRepository extends JpaRepository<ChatHistory, Long> {
    List<ChatHistory> findByUserIdOrderByCreatedAtAsc(Long userId);
    List<ChatHistory> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
