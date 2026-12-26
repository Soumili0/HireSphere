package com.hiresphere.cv.repository;

import com.hiresphere.cv.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByStudentId(Long studentId);

    Optional<Resume> findTopByStudentIdOrderByUploadedAtDesc(Long studentId);
}
