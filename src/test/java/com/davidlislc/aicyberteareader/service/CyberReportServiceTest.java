package com.davidlislc.aicyberteareader.service;

import com.davidlislc.aicyberteareader.dto.LlmMessage;
import com.davidlislc.aicyberteareader.model.JobExecutionReport;
import com.davidlislc.aicyberteareader.model.JobRequest;
import com.davidlislc.aicyberteareader.repository.JobExecutionReportRepository;
import com.davidlislc.aicyberteareader.repository.JobRequestRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CyberReportServiceTest {

    @Mock
    private ChatClient chatClient;
    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;
    @Mock
    private ChatClient.CallResponseSpec callResponseSpec;
    @Mock
    private JobRequestRepository jobRequestRepository;
    @Mock
    private JobExecutionReportRepository jobExecutionReportRepository;

    private CyberReportService service;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = new CyberReportService(
                chatClient,
                jobRequestRepository,
                jobExecutionReportRepository,
                objectMapper
        );
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private JobRequest buildJobRequest(Long id) {
        JobRequest jr = new JobRequest();
        jr.setId(id);
        jr.setStatus("PENDING");
        jr.setFileName("sample.exe");
        jr.setFileType("EXE");
        jr.setRequestType("MALWARE_SCAN");
        jr.setPriority("HIGH");
        jr.setFileContent(new byte[]{1, 2, 3});
        jr.setFileContentContentType("application/octet-stream");
        jr.setUserId(42L);
        return jr;
    }

    private String buildPayload(Long jobRequestId, Integer score) throws Exception {
        LlmMessage msg = new LlmMessage(
                jobRequestId,
                42L,
                "sample.exe",
                "MALWARE_SCAN",
                score,
                Map.of("threat", "trojan", "confidence", 0.97)
        );
        return objectMapper.writeValueAsString(msg);
    }

    private void stubChatClient(String reportText) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn(reportText);
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    @Test
    void processLlmMessage_happyPath_updatesJobRequestToCompleted() throws Exception {
        Long jobRequestId = 1L;
        JobRequest jobRequest = buildJobRequest(jobRequestId);

        when(jobRequestRepository.findById(jobRequestId)).thenReturn(Optional.of(jobRequest));
        when(jobExecutionReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        stubChatClient("## Executive Summary\nA trojan was detected with 97% confidence.");

        service.processLlmMessage(buildPayload(jobRequestId, 87));

        // Job request should be saved with COMPLETED status and score updated
        ArgumentCaptor<JobRequest> jrCaptor = ArgumentCaptor.forClass(JobRequest.class);
        verify(jobRequestRepository, atLeastOnce()).save(jrCaptor.capture());

        List<JobRequest> savedRequests = jrCaptor.getAllValues();
        JobRequest finalSave = savedRequests.get(savedRequests.size() - 1);
        assertThat(finalSave.getStatus()).isEqualTo("COMPLETED");
        assertThat(finalSave.getScore()).isEqualTo(87);
    }

    @Test
    void processLlmMessage_updatesScoreFromMessage() throws Exception {
        Long jobRequestId = 2L;
        JobRequest jobRequest = buildJobRequest(jobRequestId);

        when(jobRequestRepository.findById(jobRequestId)).thenReturn(Optional.of(jobRequest));
        when(jobExecutionReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        stubChatClient("Report content");

        service.processLlmMessage(buildPayload(jobRequestId, 95));

        ArgumentCaptor<JobRequest> captor = ArgumentCaptor.forClass(JobRequest.class);
        verify(jobRequestRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getScore()).isEqualTo(95);
    }

    @Test
    void processLlmMessage_createsMultipleExecutionLogEntries() throws Exception {
        Long jobRequestId = 3L;
        JobRequest jobRequest = buildJobRequest(jobRequestId);

        when(jobRequestRepository.findById(jobRequestId)).thenReturn(Optional.of(jobRequest));
        when(jobExecutionReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        stubChatClient("Report");

        service.processLlmMessage(buildPayload(jobRequestId, null));

        // At least 3 log entries should be created (start, LLM called, completed)
        verify(jobExecutionReportRepository, atLeast(3)).save(any(JobExecutionReport.class));
    }

    @Test
    void processLlmMessage_jobNotFound_setsStatusFailedAndThrows() throws Exception {
        Long jobRequestId = 99L;

        when(jobRequestRepository.findById(jobRequestId)).thenReturn(Optional.empty());
        when(jobExecutionReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String payload = buildPayload(jobRequestId, null);

        assertThatThrownBy(() -> service.processLlmMessage(payload))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining(String.valueOf(jobRequestId));

        ArgumentCaptor<JobExecutionReport> logCaptor =
                ArgumentCaptor.forClass(JobExecutionReport.class);
        verify(jobExecutionReportRepository, atLeastOnce()).save(logCaptor.capture());

        boolean hasFailedEntry = logCaptor.getAllValues().stream()
                .anyMatch(r -> "FAILED".equals(r.getStatus()));
        assertThat(hasFailedEntry).isTrue();
    }

    @Test
    void processLlmMessage_invalidJson_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> service.processLlmMessage("{invalid json}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid LLM message JSON");
    }

    @Test
    void processLlmMessage_nullScoreInMessage_doesNotOverwriteExistingScore() throws Exception {
        Long jobRequestId = 5L;
        JobRequest jobRequest = buildJobRequest(jobRequestId);
        jobRequest.setScore(50);

        when(jobRequestRepository.findById(jobRequestId)).thenReturn(Optional.of(jobRequest));
        when(jobExecutionReportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        stubChatClient("Report");

        // Payload with no score
        service.processLlmMessage(buildPayload(jobRequestId, null));

        ArgumentCaptor<JobRequest> captor = ArgumentCaptor.forClass(JobRequest.class);
        verify(jobRequestRepository, atLeastOnce()).save(captor.capture());
        // Score should remain at the original value since no score was provided
        assertThat(captor.getValue().getScore()).isEqualTo(50);
    }
}
