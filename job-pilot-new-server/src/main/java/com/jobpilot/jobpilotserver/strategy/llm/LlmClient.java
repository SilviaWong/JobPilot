package com.jobpilot.jobpilotserver.strategy.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.jobpilotserver.common.exception.BusinessException;
import com.jobpilot.jobpilotserver.common.result.ResultCode;
import com.jobpilot.jobpilotserver.util.AiResponseParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class LlmClient {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public LlmClient() {
        this(new ObjectMapper());
    }

    @Autowired
    public LlmClient(ObjectMapper objectMapper) {
        org.springframework.http.client.SimpleClientHttpRequestFactory factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(90000);
        this.restTemplate = new RestTemplate(factory);
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public AiResponseParser.ExtractedAiResponse callAiWithReasoning(String systemPrompt, String userPrompt, String apiUrl, String apiKey, String model) throws Exception {
        String finalUrl = apiUrl.trim();
        String lowerModel = model.toLowerCase();
        boolean isClaude = lowerModel.contains("claude") || finalUrl.contains("anthropic");
        boolean isGemini = lowerModel.contains("gemini");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> reqBody = new HashMap<>();

        if (isClaude && !finalUrl.contains("chat/completions")) {
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", "2023-06-01");
            reqBody.put("model", model);
            reqBody.put("max_tokens", 2500);
            reqBody.put("system", systemPrompt);
            reqBody.put("messages", List.of(Map.of("role", "user", "content", userPrompt)));
        } else if (isGemini && !finalUrl.contains("chat/completions")) {
            if (!finalUrl.contains(":generateContent")) {
                finalUrl = finalUrl.replaceAll("/$", "") + "/v1beta/models/" + model + ":generateContent";
            }
            headers.set("x-goog-api-key", apiKey);
            reqBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
            reqBody.put("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt)))));
        } else {
            if (!finalUrl.contains("chat/completions")) {
                finalUrl = finalUrl.replaceAll("/+$", "") + "/chat/completions";
            }
            headers.setBearerAuth(apiKey);
            reqBody.put("model", model);
            reqBody.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userPrompt)
            ));
            reqBody.put("stream", false);
        }

        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(reqBody), headers);
        ResponseEntity<String> response;
        try {
            response = restTemplate.postForEntity(finalUrl, entity, String.class);
        } catch (RestClientResponseException e) {
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                    "AI Gateway error (" + e.getStatusCode().value() + "): " + e.getResponseBodyAsString());
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        AiResponseParser.ExtractedAiResponse extracted = AiResponseParser.extractAiResponse(root);

        if (extracted.content().isEmpty() && extracted.thinking().isEmpty()) {
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "AI API 返回内容为空");
        }

        return extracted;
    }

    public String callAI(String systemPrompt, String userPrompt, String apiUrl, String apiKey, String model) throws Exception {
        return callAiWithReasoning(systemPrompt, userPrompt, apiUrl, apiKey, model).content();
    }
}