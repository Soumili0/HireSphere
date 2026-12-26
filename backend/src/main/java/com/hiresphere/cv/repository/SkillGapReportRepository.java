package com.hiresphere.cv.repository;

import com.hiresphere.cv.entity.SkillGapReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SkillGapReportRepository extends JpaRepository<SkillGapReport, Long> {

    Optional<SkillGapReport> findByMatchResultId(Long matchResultId);
}
