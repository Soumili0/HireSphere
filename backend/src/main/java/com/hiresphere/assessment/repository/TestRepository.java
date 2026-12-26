package com.hiresphere.assessment.repository;

import com.hiresphere.assessment.entity.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TestRepository extends JpaRepository<Test, Long> {
    List<Test> findByJobId(Long jobId);
}
