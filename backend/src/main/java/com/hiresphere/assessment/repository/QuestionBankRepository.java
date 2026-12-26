package com.hiresphere.assessment.repository;

import com.hiresphere.assessment.entity.QuestionBank;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestionBankRepository extends JpaRepository<QuestionBank, Long> {
    List<QuestionBank> findByTopicIgnoreCaseAndDifficultyIgnoreCase(String topic, String difficulty);
    List<QuestionBank> findByTopic(String topic);
}
