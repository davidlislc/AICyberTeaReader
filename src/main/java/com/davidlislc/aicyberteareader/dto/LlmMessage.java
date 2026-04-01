package com.davidlislc.aicyberteareader.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO representing the JSON payload published to the llm_in Kafka topic.
 * The payload is produced by upstream ML/DL analysis pipelines and carries
 * all findings that the LLM must analyse to produce the cyber-security report.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LlmMessage {

    /** Primary key of the associated job_request row. */
    private Long jobRequestId;

    /** Owner of the job. */
    private Long userId;

    /** Original file name that was submitted for analysis. */
    private String fileName;

    /** Type of analysis request (e.g. MALWARE_SCAN, PHISHING_DETECTION). */
    private String requestType;

    /**
     * Aggregate risk score (0–100) produced by the ML/DL pipeline.
     * When present, it is persisted to job_request.score.
     */
    private Integer score;

    /**
     * Flexible container for all ML/DL analysis findings.
     * Keys and value types vary depending on the upstream analysis pipeline.
     */
    private Map<String, Object> analysisResults;
}
