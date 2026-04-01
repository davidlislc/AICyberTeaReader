package com.davidlislc.aicyberteareader.service;

import com.davidlislc.aicyberteareader.dto.LlmMessage;
import com.davidlislc.aicyberteareader.model.JobExecutionReport;
import com.davidlislc.aicyberteareader.model.JobRequest;
import com.davidlislc.aicyberteareader.repository.JobExecutionReportRepository;
import com.davidlislc.aicyberteareader.repository.JobRequestRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Orchestrates the end-to-end processing of an LLM message received from the
 * {@code llm_in} Kafka topic:
 * <ol>
 *   <li>Deserialises the raw JSON payload into an {@link LlmMessage}.</li>
 *   <li>Logs each processing step to {@code job_execution_report}.</li>
 *   <li>Calls the LLM to generate a comprehensive cybersecurity report.</li>
 *   <li>Persists the report and updates {@code job_request.status} to COMPLETED.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CyberReportService {

    private static final String STATUS_PROCESSING = "PROCESSING";
    private static final String STATUS_COMPLETED  = "COMPLETED";
    private static final String STATUS_FAILED     = "FAILED";

    private final ChatClient chatClient;
    private final JobRequestRepository jobRequestRepository;
    private final JobExecutionReportRepository jobExecutionReportRepository;
    private final ObjectMapper objectMapper;

    @Value("${spring.application.name:ai-cyber-tea-reader}")
    private String executionNode;

    /**
     * Main entry-point called by the Kafka listener.
     *
     * @param rawJson the raw JSON string from the {@code llm_in} topic
     */
    @Transactional
    public void processLlmMessage(String rawJson) {
        log.info("Received LLM message from llm_in topic");

        LlmMessage message;
        try {
            message = objectMapper.readValue(rawJson, LlmMessage.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialise LLM message: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid LLM message JSON", e);
        }

        Long jobRequestId = message.getJobRequestId();
        Long userId = message.getUserId();

        // Step 1 – Record that processing has started
        JobExecutionReport processingLog = createLog(jobRequestId, userId,
                STATUS_PROCESSING, "LLM processing started for job " + jobRequestId);
        log.info("Step 1 – Processing started for jobRequestId={}", jobRequestId);

        try {
            // Step 2 – Look up the job request
            JobRequest jobRequest = jobRequestRepository.findById(jobRequestId)
                    .orElseThrow(() -> new RuntimeException(
                            "JobRequest not found: " + jobRequestId));

            createLog(jobRequestId, userId, STATUS_PROCESSING,
                    "JobRequest retrieved, invoking LLM analysis");
            log.info("Step 2 – JobRequest {} retrieved, calling LLM", jobRequestId);

            // Step 3 – Call the LLM
            String userPrompt = buildUserPrompt(message, rawJson);
            String report = chatClient.prompt()
                    .user(userPrompt)
                    .call()
                    .content();
            log.info("Step 3 – LLM returned report for jobRequestId={}", jobRequestId);

            createLog(jobRequestId, userId, STATUS_PROCESSING,
                    "LLM report generated successfully");

            // Step 4 – Persist the score if provided
            if (message.getScore() != null) {
                jobRequest.setScore(message.getScore());
            }

            // Step 5 – Mark job request as COMPLETED
            jobRequest.setStatus(STATUS_COMPLETED);
            jobRequestRepository.save(jobRequest);
            log.info("Step 4 – JobRequest {} status updated to COMPLETED", jobRequestId);

            // Step 6 – Close the initial execution report with the generated report
            processingLog.setEndTime(LocalDateTime.now());
            processingLog.setStatus(STATUS_COMPLETED);
            processingLog.setExecutionLog(report);
            jobExecutionReportRepository.save(processingLog);

            createLog(jobRequestId, userId, STATUS_COMPLETED,
                    "Cyber-security report persisted and job marked as COMPLETED");
            log.info("Step 5 – Execution report finalised for jobRequestId={}", jobRequestId);

        } catch (Exception e) {
            log.error("Error processing LLM message for jobRequestId={}: {}",
                    jobRequestId, e.getMessage(), e);

            // Fail the execution log
            processingLog.setEndTime(LocalDateTime.now());
            processingLog.setStatus(STATUS_FAILED);
            processingLog.setExecutionLog("Processing failed: " + e.getMessage());
            jobExecutionReportRepository.save(processingLog);

            // Mark the job request as FAILED
            jobRequestRepository.findById(jobRequestId).ifPresent(jr -> {
                jr.setStatus(STATUS_FAILED);
                jobRequestRepository.save(jr);
            });

            throw new RuntimeException("Failed to process LLM message for jobRequestId=" + jobRequestId, e);
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Builds the user prompt sent to the LLM, embedding the analysis results.
     */
    private String buildUserPrompt(LlmMessage message, String rawJson) {
        return """
                Please analyse the following cybersecurity findings and generate a comprehensive report.

                Job Request ID : %d
                File Name      : %s
                Request Type   : %s
                Risk Score     : %s / 100

                === ML/DL Analysis Results (JSON) ===
                %s

                Based on the above data, produce the full cybersecurity report with all required sections.
                """.formatted(
                message.getJobRequestId(),
                message.getFileName() != null ? message.getFileName() : "N/A",
                message.getRequestType() != null ? message.getRequestType() : "N/A",
                message.getScore() != null ? message.getScore().toString() : "N/A",
                rawJson
        );
    }

    /**
     * Creates and persists a {@link JobExecutionReport} entry for the given step.
     */
    private JobExecutionReport createLog(Long jobRequestId, Long userId,
                                         String status, String logMessage) {
        JobExecutionReport report = new JobExecutionReport();
        report.setJobRequestId(jobRequestId);
        report.setUserId(userId);
        report.setStatus(status);
        report.setExecutionLog(logMessage);
        report.setStartTime(LocalDateTime.now());
        report.setExecutionNode(executionNode);
        return jobExecutionReportRepository.save(report);
    }
}
