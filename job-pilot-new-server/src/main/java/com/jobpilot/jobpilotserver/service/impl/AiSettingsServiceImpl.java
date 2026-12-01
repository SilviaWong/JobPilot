package com.jobpilot.jobpilotserver.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.jobpilotserver.mapper.AiSettingsMapper;
import com.jobpilot.jobpilotserver.model.entity.AiSettings;
import com.jobpilot.jobpilotserver.service.AiSettingsService;
import com.jobpilot.jobpilotserver.strategy.llm.LlmClient;
import com.jobpilot.jobpilotserver.common.exception.BusinessException;
import com.jobpilot.jobpilotserver.common.result.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;

/**
 * AI 系统大模型设置业务实现类
 * 负责管理系统的大模型调用配置（API Key、接口地址、模型名称等），
 * 并提供与大模型接口的网络与鉴权连通性测试功能。
 */
@Service
public class AiSettingsServiceImpl extends ServiceImpl<AiSettingsMapper, AiSettings> implements AiSettingsService {

    private static final Logger log = LoggerFactory.getLogger(AiSettingsServiceImpl.class);

    private final AiSettingsMapper settingsMapper;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    public AiSettingsServiceImpl(AiSettingsMapper settingsMapper, LlmClient llmClient, ObjectMapper objectMapper) {
        this.settingsMapper = settingsMapper;
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
    }

    private String maskApiKey(String key) {
        if (key == null || key.isBlank()) return "";
        if (key.length() <= 8) {
            return "********";
        }
        return key.substring(0, 3) + "****" + key.substring(key.length() - 4);
    }

    private boolean isMaskedKey(String key) {
        return key != null && key.contains("****");
    }

    /**
     * 获取系统 AI 大模型配置（API Key 脱敏返回）
     * 若数据库中暂无配置记录（首次使用），则会自动初始化一条默认配置（默认集成 DeepSeek 模型配置）。
     *
     * @return 包含 activeProfileId、profiles 列表等的 Map 对象
     */
    @Override
    public Map<String, Object> getSettings() {
        // 查询主键为 "default" 的全局唯一配置项
        AiSettings settings = settingsMapper.selectById("default");
        if (settings == null) {
            // 首次启动未配置时，构造默认的 AI 设置记录
            settings = new AiSettings();
            settings.setId("default");
            settings.setActiveProfileId("1");
            try {
                // 默认提供 DeepSeek 模型的配置模板
                List<Map<String, String>> defaultProfiles = List.of(
                        Map.of("id", "1", "name", "DeepSeek", "mode", "openai", "url", "https://api.deepseek.com/v1", "model", "deepseek-chat", "key", "")
                );
                settings.setProfiles(objectMapper.writeValueAsString(defaultProfiles));
            } catch (Exception e) {
                // 序列化异常时 profiles 留空
            }
            settings.setCreatedAt(LocalDateTime.now());
            settings.setUpdatedAt(LocalDateTime.now());
            // 插入初始默认记录
            settingsMapper.insert(settings);
        }

        // 组装返回给前端的数据结构
        Map<String, Object> res = new HashMap<>();
        res.put("id", settings.getId());
        res.put("activeProfileId", settings.getActiveProfileId());
        res.put("createdAt", settings.getCreatedAt());
        res.put("updatedAt", settings.getUpdatedAt());
        try {
            // 将 JSON 字符串 profiles 反序列化，并将 key 脱敏
            List<Map<String, Object>> profileList = objectMapper.readValue(settings.getProfiles(), List.class);
            List<Map<String, Object>> maskedProfiles = new ArrayList<>();
            if (profileList != null) {
                for (Map<String, Object> p : profileList) {
                    Map<String, Object> copy = new HashMap<>(p);
                    String rawKey = (String) copy.get("key");
                    copy.put("key", maskApiKey(rawKey));
                    if (copy.get("mode") == null || String.valueOf(copy.get("mode")).isBlank()) {
                        String m = String.valueOf(copy.getOrDefault("model", "")).toLowerCase(Locale.ROOT);
                        copy.put("mode", m.contains("gemini") ? "gemini" : (m.contains("claude") ? "claude" : "openai"));
                    }
                    maskedProfiles.add(copy);
                }
            }
            res.put("profiles", maskedProfiles);
        } catch (Exception e) {
            res.put("profiles", new ArrayList<>());
        }
        return res;
    }

    /**
     * 获取当前系统激活的真实 AI 模型连接配置 (供后端服务直接调用，包含真实非脱敏 Key)
     */
    @Override
    public Map<String, String> getActiveProfile() {
        AiSettings settings = settingsMapper.selectById("default");
        if (settings == null) {
            throw new BusinessException(ResultCode.AI_CONFIG_MISSING, "未找到 AI 模型配置");
        }
        String activeId = settings.getActiveProfileId();
        try {
            JsonNode profiles = objectMapper.readTree(settings.getProfiles());
            if (profiles.isArray()) {
                for (JsonNode p : profiles) {
                    if (Objects.equals(p.path("id").asText(), activeId)) {
                        Map<String, String> res = new HashMap<>();
                        p.fields().forEachRemaining(entry -> res.put(entry.getKey(), entry.getValue().asText()));
                        return res;
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse AI profiles", e);
        }
        throw new BusinessException(ResultCode.AI_CONFIG_MISSING, "未找到激活的 AI Profile 配置");
    }

    /**
     * 更新系统 AI 大模型配置（智能合并已脱敏未变更的 Key）
     *
     * @param body 前端提交的待更新参数，支持更新 activeProfileId、profiles
     * @return 更新后的脱敏完整配置信息
     */
    @Override
    public Map<String, Object> updateSettings(Map<String, Object> body) {
        AiSettings settings = settingsMapper.selectById("default");
        if (settings == null) {
            settings = new AiSettings();
            settings.setId("default");
            settings.setCreatedAt(LocalDateTime.now());
        }

        // 按需更新当前激活的 Profile ID
        if (body.containsKey("activeProfileId")) {
            settings.setActiveProfileId((String) body.get("activeProfileId"));
        }
        // 按需更新模型配置列表（序列化为 JSON 存储）
        if (body.containsKey("profiles")) {
            try {
                // 读取原已有 profiles 的 key 映射表
                Map<String, String> existingKeysMap = new HashMap<>();
                if (settings.getProfiles() != null) {
                    try {
                        JsonNode oldProfiles = objectMapper.readTree(settings.getProfiles());
                        if (oldProfiles.isArray()) {
                            for (JsonNode op : oldProfiles) {
                                String id = op.path("id").asText();
                                String oldKey = op.path("key").asText("");
                                if (!id.isEmpty()) {
                                    existingKeysMap.put(id, oldKey);
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                }

                List<?> incomingProfiles = (List<?>) body.get("profiles");
                List<Map<String, Object>> normalizedProfiles = new ArrayList<>();
                if (incomingProfiles != null) {
                    for (Object item : incomingProfiles) {
                        if (item instanceof Map) {
                            Map<String, Object> pMap = new HashMap<>((Map<String, Object>) item);
                            String id = (String) pMap.get("id");
                            String key = (String) pMap.get("key");
                            if (isMaskedKey(key)) {
                                // 前端未修改 key，保留数据库已有真实 key
                                pMap.put("key", existingKeysMap.getOrDefault(id, ""));
                            }
                            normalizedProfiles.add(pMap);
                        }
                    }
                }
                settings.setProfiles(objectMapper.writeValueAsString(normalizedProfiles));
            } catch (Exception e) {
                log.error("Failed to serialize profiles in updateSettings", e);
            }
        }
        settings.setUpdatedAt(LocalDateTime.now());

        // 持久化到数据库（新增或更新）
        if (settingsMapper.selectById("default") == null) {
            settingsMapper.insert(settings);
        } else {
            settingsMapper.updateById(settings);
        }

        return getSettings();
    }

    /**
     * 测试大模型 (LLM) 接口的连通性
     * <p>
     * 支持使用前端临时传入的 url/key/model 进行测试；
     * 若传入了脱敏 key 或未传参则回退使用真实 Key / 当前系统激活的 Profile 配置进行测试。
     *
     * @param body 请求参数，可选包含 url、key、model
     * @return 连通成功信息及大模型的简短响应
     */
    @Override
    public String testAiConnection(Map<String, Object> body) {
        String url = body.get("url") != null ? String.valueOf(body.get("url")).trim() : "";
        String key = body.get("key") != null ? String.valueOf(body.get("key")).trim() : "";
        String model = body.get("model") != null ? String.valueOf(body.get("model")).trim() : "";
        String mode = body.get("mode") != null ? String.valueOf(body.get("mode")).trim() : "";
        String profileId = body.get("profileId") != null ? String.valueOf(body.get("profileId")).trim() : "";

        // 如果传入了脱敏 key，仅在目标 URL 与已保存配置完全一致时才恢复真实 key，防止向任意第三方 URL 泄露密钥
        if (isMaskedKey(key)) {
            boolean restored = false;
            AiSettings settings = settingsMapper.selectById("default");
            if (settings != null && settings.getProfiles() != null) {
                try {
                    JsonNode profiles = objectMapper.readTree(settings.getProfiles());
                    if (profiles.isArray()) {
                        for (JsonNode p : profiles) {
                            String pId = p.path("id").asText("");
                            String pKey = p.path("key").asText("");
                            String pUrl = p.path("url").asText("").trim();
                            boolean idMatches = !profileId.isEmpty() && profileId.equals(pId);
                            boolean urlMatches = !pUrl.isEmpty() && pUrl.equals(url);
                            boolean keyMatches = !pKey.isEmpty() && maskApiKey(pKey).equals(key);
                            if (urlMatches && (keyMatches || idMatches)) {
                                key = pKey;
                                restored = true;
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse saved AI profiles during connection test: {}", e.getMessage());
                }
            }
            if (!restored) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "脱敏密钥与已保存的接口地址不匹配，请重新输入完整 API Key");
            }
        }

        // 若前端没有显式传递参数，则从数据库中读取当前激活的配置项进行测试
        if (url.isEmpty() || key.isEmpty() || model.isEmpty() || mode.isEmpty()) {
            Map<String, String> activeProfile = getActiveProfile();
            if (url.isEmpty()) url = activeProfile.getOrDefault("url", "");
            if (key.isEmpty()) key = activeProfile.getOrDefault("key", "");
            if (model.isEmpty()) model = activeProfile.getOrDefault("model", "");
            if (mode.isEmpty()) mode = activeProfile.getOrDefault("mode", "auto");
        }

        // 校验三要素是否完备
        if (url.isEmpty() || key.isEmpty() || model.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "缺少必要参数 (url, key, model)");
        }

        validateLlmEndpointUrl(url);

        try {
            // 发送一条极简的 Hello 测试指令验证连通性
            String res = llmClient.callAI("You are a helpful assistant.", "Say 'Hello' in one word.", url, key, model, mode);
            return "AI 连接成功！模型响应: " + res;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "AI 测试连通失败: " + e.getMessage());
        }
    }

    private void validateLlmEndpointUrl(String rawUrl) {
        try {
            URI uri = URI.create(rawUrl);
            String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
            String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.ROOT) : "";
            if (host.isEmpty()) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "无效的接口地址: 缺少主机名");
            }
            boolean isLocalhost = "localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host);
            if (!"https".equals(scheme) && !("http".equals(scheme) && isLocalhost)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "接口地址仅支持 HTTPS（本地服务允许 http://localhost 或 http://127.0.0.1）");
            }
            if (host.startsWith("169.254.") || "metadata.google.internal".equals(host)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不允许访问云元数据或链路本地地址");
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "接口地址格式不合法: " + rawUrl);
        }
    }
}