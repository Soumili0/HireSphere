package com.hiresphere.cv.repository;

import com.hiresphere.cv.entity.JobMatchResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobMatchResultRepository extends JpaRepository<JobMatchResult, Long> {

    List<JobMatchResult> findByResumeStudentIdOrderByCreatedAtDesc(Long studentId);
}
