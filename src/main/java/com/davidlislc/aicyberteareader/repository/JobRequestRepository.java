package com.davidlislc.aicyberteareader.repository;

import com.davidlislc.aicyberteareader.model.JobRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JobRequestRepository extends JpaRepository<JobRequest, Long> {
}
