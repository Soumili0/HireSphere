package com.hiresphere.asynctasks.repository;

import com.hiresphere.asynctasks.entity.AsyncTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AsyncTaskRepository extends JpaRepository<AsyncTask, Long> {

    Optional<AsyncTask> findByIdAndUserId(Long taskId, Long userId);
}
