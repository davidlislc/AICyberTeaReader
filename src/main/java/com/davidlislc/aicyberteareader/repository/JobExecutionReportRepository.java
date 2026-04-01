package com.davidlislc.aicyberteareader.repository;

import com.davidlislc.aicyberteareader.model.JobExecutionReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JobExecutionReportRepository extends JpaRepository<JobExecutionReport, Long> {
}
