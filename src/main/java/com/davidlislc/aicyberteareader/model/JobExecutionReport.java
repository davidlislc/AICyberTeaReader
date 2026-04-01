package com.davidlislc.aicyberteareader.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "job_execution_report")
@Getter
@Setter
@NoArgsConstructor
public class JobExecutionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_time", columnDefinition = "datetime(6)")
    private LocalDateTime startTime;

    @Column(name = "end_time", columnDefinition = "datetime(6)")
    private LocalDateTime endTime;

    @Column(name = "execution_node")
    private String executionNode;

    @Lob
    @Column(name = "execution_log", columnDefinition = "longtext")
    private String executionLog;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "job_request_id")
    private Long jobRequestId;

    @Column(name = "user_id")
    private Long userId;
}
