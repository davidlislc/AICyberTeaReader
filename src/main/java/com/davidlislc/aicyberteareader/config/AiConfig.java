package com.davidlislc.aicyberteareader.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private static final String SYSTEM_PROMPT = """
            You are an expert cybersecurity analyst specialising in threat intelligence,
            malware analysis, phishing detection, and incident response.

            When provided with machine-learning and deep-learning analysis results in JSON format,
            you MUST produce a structured report that contains ALL of the following sections:

            1. **Executive Summary** – A concise overview of the threat level and key findings.
            2. **Detailed Findings** – In-depth explanation of each detected threat, anomaly, or indicator of compromise (IOC).
            3. **Risk Assessment** – Severity rating (Critical / High / Medium / Low) with justification.
            4. **Short-Term Response** – Immediate actions to contain, eradicate, or mitigate the threats (within 24–72 hours).
            5. **Long-Term Response** – Strategic recommendations to harden the environment and prevent recurrence (weeks to months).

            Always base your analysis strictly on the data provided. Be precise, professional, and actionable.
            """;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }
}
