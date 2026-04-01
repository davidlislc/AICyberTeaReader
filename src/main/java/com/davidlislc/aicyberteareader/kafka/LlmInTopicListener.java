package com.davidlislc.aicyberteareader.kafka;

import com.davidlislc.aicyberteareader.service.CyberReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer that listens on the {@code llm_in} topic and delegates each
 * message to {@link CyberReportService} for LLM-based report generation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LlmInTopicListener {

    private final CyberReportService cyberReportService;

    /**
     * Consumes messages from the {@code llm_in} Kafka topic.
     * Each message is expected to be a UTF-8 JSON string produced by an upstream
     * ML/DL analysis pipeline.
     *
     * @param payload   the raw JSON message body
     * @param partition Kafka partition (logged for diagnostics)
     * @param offset    Kafka offset (logged for diagnostics)
     */
    @KafkaListener(
            topics = "${app.kafka.topic.llm-in:llm_in}",
            groupId = "${spring.kafka.consumer.group-id:cyber-tea-reader}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(
            @Payload String payload,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received message from llm_in – partition={}, offset={}", partition, offset);
        log.debug("Message payload: {}", payload);

        cyberReportService.processLlmMessage(payload);
    }
}
