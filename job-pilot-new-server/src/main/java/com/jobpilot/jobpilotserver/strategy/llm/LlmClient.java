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
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class LlmClient {
    private static final Pattern VERSION_SEGMENT_PATTERN = Pattern.compile(".*/v\\d+(/.*)?$");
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

    public AiResponseParser.ExtractedAiResponse callAiWithReasoning(
            String systemPrompt, String userPrompt, String apiUrl, String apiKey, String model) throws Exception {
        return callAiWithReasoning(systemPrompt, userPrompt, apiUrl, apiKey, model, "auto");
    }

    public AiResponseParser.ExtractedAiResponse callAiWithReasoning(
            String systemPrompt, String userPrompt, String apiUrl, String apiKey, String model, String mode) throws Exception {
        String finalUrl = apiUrl.trim();
        String lowerModel = model != null ? model.toLowerCase(Locale.ROOT) : "";
        String requestedMode = mode != null ? mode.trim().toLowerCase(Locale.ROOT) : "auto";

        String resolvedMode;
        if ("gemini".equals(requestedMode) || "claude".equals(requestedMode) || "openai".equals(requestedMode)) {
            resolvedMode = requestedMode;
        } else {
            boolean isClaude = (lowerModel.contains("claude") || finalUrl.contains("anthropic")) && !finalUrl.contains("chat/completions");
            boolean isGemini = !isClaude && lowerModel.contains("gemini") && !finalUrl.contains("chat/completions");
            resolvedMode = isClaude ? "claude" : (isGemini ? "gemini" : "openai");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> reqBody = new HashMap<>();

        if ("claude".equals(resolvedMode)) {
            if (!finalUrl.contains("/messages") && !finalUrl.contains("chat/completions")) {
                finalUrl = finalUrl.replaceAll("/+$", "").replaceAll("/v1$", "") + "/v1/messages";
            }
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", "2023-06-01");
            reqBody.put("model", model);
            reqBody.put("max_tokens", 2500);
            if (systemPrompt != null && !systemPrompt.isEmpty()) {
                reqBody.put("system", systemPrompt);
            }
            reqBody.put("messages", List.of(Map.of("role", "user", "content", userPrompt)));
        } else if ("gemini".equals(resolvedMode)) {
            if (!finalUrl.contains(":generateContent") && !finalUrl.contains("chat/completions")) {
                finalUrl = finalUrl.replaceAll("/+$", "") + "/v1beta/models/" + model + ":generateContent";
            }
            headers.set("x-goog-api-key", apiKey);
            if (systemPrompt != null && !systemPrompt.isEmpty()) {
                reqBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
            }
            reqBody.put("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt)))));
        } else {
            finalUrl = finalUrl.replaceAll("/responses/?$", "");
            if (!finalUrl.contains("chat/completions")) {
                finalUrl = finalUrl.replaceAll("/+$", "");
                if (!VERSION_SEGMENT_PATTERN.matcher(finalUrl).matches()) {
                    finalUrl = finalUrl + "/v1";
                }
                finalUrl = finalUrl + "/chat/completions";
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
        return callAiWithReasoning(systemPrompt, userPrompt, apiUrl, apiKey, model, "auto").content();
    }

    public String callAI(String systemPrompt, String userPrompt, String apiUrl, String apiKey, String model, String mode) throws Exception {
        return callAiWithReasoning(systemPrompt, userPrompt, apiUrl, apiKey, model, mode).content();
    }
}
