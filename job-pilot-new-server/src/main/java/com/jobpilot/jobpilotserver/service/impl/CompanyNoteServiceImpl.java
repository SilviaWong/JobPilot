package com.jobpilot.jobpilotserver.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.jobpilotserver.common.exception.BusinessException;
import com.jobpilot.jobpilotserver.common.result.ResultCode;
import com.jobpilot.jobpilotserver.mapper.CompanyNoteMapper;
import com.jobpilot.jobpilotserver.model.entity.CompanyNote;
import com.jobpilot.jobpilotserver.service.AiSettingsService;
import com.jobpilot.jobpilotserver.service.CompanyNoteService;
import com.jobpilot.jobpilotserver.strategy.llm.LlmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CompanyNoteServiceImpl implements CompanyNoteService {

    private static final Logger log = LoggerFactory.getLogger(CompanyNoteServiceImpl.class);

    private static final String AI_BRIEF_SYSTEM_PROMPT = """
            你是一位资深职业顾问与企业背调分析师。请基于求职者提供的【企业工商/规模信息】和【该公司在招/历史职位汇总】，输出一份精炼、可直接用于面试准备的《企业全景调研简报》。

            请严格按以下 4 个部分输出（Markdown 格式，简洁有条理，不要空话套话）：
            1. **业务与团队用人意图推测**：结合它在招的多个岗位（职位名称、职责、技能栈），反推该公司/团队目前在推进什么重点项目、处于扩张还是补位阶段。
            2. **面试前必看调研重点**：建议候选人重点体验哪些产品模块、关注哪些行业竞品或技术方向。
            3. **潜在风险与避坑提示**：指出需要核实的风险点（如职位长期挂牌、外包/代招特征、技能要求过泛、薪资跨度过大等；若信息正常也给出常规核实建议）。
            4. **定制反问清单（3~5条）**：给出可以直接在面试末尾向面试官/HR 提问的高情商、有信息量的问题。
            """;

    private final CompanyNoteMapper companyNoteMapper;
    private final AiSettingsService aiSettingsService;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    public CompanyNoteServiceImpl(CompanyNoteMapper companyNoteMapper,
                                  AiSettingsService aiSettingsService,
                                  LlmClient llmClient,
                                  ObjectMapper objectMapper) {
        this.companyNoteMapper = companyNoteMapper;
        this.aiSettingsService = aiSettingsService;
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> getCompanyNote(String companyName) {
        String name = companyName != null ? companyName.trim() : "";
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "缺少 companyName");
        }

        CompanyNote note = companyNoteMapper.selectById(name);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("companyName", name);
        if (note != null) {
            result.put("businessModel", note.getBusinessModel() != null ? note.getBusinessModel() : "");
            result.put("riskChecklist", parseChecklist(note.getRiskChecklist()));
            result.put("interviewPrep", note.getInterviewPrep() != null ? note.getInterviewPrep() : "");
            result.put("offerNotes", note.getOfferNotes() != null ? note.getOfferNotes() : "");
            result.put("aiBrief", note.getAiBrief() != null ? note.getAiBrief() : "");
            result.put("createdAt", note.getCreatedAt());
            result.put("updatedAt", note.getUpdatedAt());
        } else {
            result.put("businessModel", "");
            result.put("riskChecklist", new HashMap<String, Boolean>());
            result.put("interviewPrep", "");
            result.put("offerNotes", "");
            result.put("aiBrief", "");
        }
        return result;
    }

    @Override
    public Map<String, Object> saveCompanyNote(Map<String, Object> body) {
        String name = body != null && body.get("companyName") != null
                ? String.valueOf(body.get("companyName")).trim()
                : "";
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "缺少 companyName");
        }

        String checklistJson = null;
        if (body.containsKey("riskChecklist")) {
            Object raw = body.get("riskChecklist");
            if (raw instanceof String s) {
                checklistJson = s;
            } else if (raw != null) {
                try {
                    checklistJson = objectMapper.writeValueAsString(raw);
                } catch (Exception e) {
                    checklistJson = "{}";
                }
            } else {
                checklistJson = "{}";
            }
        }

        CompanyNote existing = companyNoteMapper.selectById(name);
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            CompanyNote created = new CompanyNote();
            created.setCompanyName(name);
            created.setBusinessModel(body.get("businessModel") != null ? String.valueOf(body.get("businessModel")) : "");
            created.setRiskChecklist(checklistJson != null ? checklistJson : "{}");
            created.setInterviewPrep(body.get("interviewPrep") != null ? String.valueOf(body.get("interviewPrep")) : "");
            created.setOfferNotes(body.get("offerNotes") != null ? String.valueOf(body.get("offerNotes")) : "");
            created.setAiBrief(body.get("aiBrief") != null ? String.valueOf(body.get("aiBrief")) : "");
            created.setCreatedAt(now);
            created.setUpdatedAt(now);
            companyNoteMapper.insert(created);
            return getCompanyNote(name);
        }

        if (body.containsKey("businessModel")) {
            existing.setBusinessModel(body.get("businessModel") != null ? String.valueOf(body.get("businessModel")) : "");
        }
        if (checklistJson != null) {
            existing.setRiskChecklist(checklistJson);
        }
        if (body.containsKey("interviewPrep")) {
            existing.setInterviewPrep(body.get("interviewPrep") != null ? String.valueOf(body.get("interviewPrep")) : "");
        }
        if (body.containsKey("offerNotes")) {
            existing.setOfferNotes(body.get("offerNotes") != null ? String.valueOf(body.get("offerNotes")) : "");
        }
        if (body.containsKey("aiBrief")) {
            existing.setAiBrief(body.get("aiBrief") != null ? String.valueOf(body.get("aiBrief")) : "");
        }
        existing.setUpdatedAt(now);
        companyNoteMapper.updateById(existing);
        return getCompanyNote(name);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> generateCompanyAiBrief(Map<String, Object> body) {
        String name = body != null && body.get("companyName") != null
                ? String.valueOf(body.get("companyName")).trim()
                : "";
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "缺少 companyName");
        }

        Map<String, String> activeProfile = aiSettingsService.getActiveProfile();
        String url = activeProfile.getOrDefault("url", "");
        String key = activeProfile.getOrDefault("key", "");
        String model = activeProfile.getOrDefault("model", "");
        String mode = activeProfile.getOrDefault("mode", "auto");
        if (url.isBlank() || key.isBlank() || model.isBlank()) {
            throw new BusinessException(ResultCode.AI_CONFIG_MISSING, "当前激活的大模型配置不完整");
        }

        Map<String, Object> companyInfo = body.get("companyInfo") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : Collections.emptyMap();
        List<Map<String, Object>> jobs = new ArrayList<>();
        if (body.get("jobs") instanceof List<?> list) {
            for (int i = 0; i < Math.min(15, list.size()); i++) {
                if (list.get(i) instanceof Map<?, ?> jm) {
                    jobs.add((Map<String, Object>) jm);
                }
            }
        }

        StringBuilder jobLines = new StringBuilder();
        for (int i = 0; i < jobs.size(); i++) {
            Map<String, Object> j = jobs.get(i);
            Map<String, Object> norm = j.get("normalizedData") instanceof Map<?, ?> nm
                    ? (Map<String, Object>) nm
                    : Collections.emptyMap();
            String rawDesc = firstNonBlank(asString(j.get("jobDesc")), asString(norm.get("jobDesc")));
            String desc = rawDesc.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
            if (desc.length() > 260) {
                desc = desc.substring(0, 260);
            }
            String statusTag = "expired".equalsIgnoreCase(asString(j.get("status"))) ? "[已失效]" : "[在招]";
            String skills = formatSkills(norm.get("skills") != null ? norm.get("skills") : j.get("skills"));
            String title = firstNonBlank(asString(j.get("title")), asString(norm.get("jobName")));
            String salary = asString(j.get("salary"));
            String city = firstNonBlank(asString(j.get("city")), asString(norm.get("city")));

            jobLines.append(i + 1).append(". ").append(statusTag).append(" ")
                    .append(title).append(" | ").append(salary).append(" | ").append(city)
                    .append(" | 技能:").append(skills).append("\n   摘要: ")
                    .append(desc.isEmpty() ? "无" : desc).append("\n");
        }

        Object totalJobsCount = body.get("totalJobsCount") != null ? body.get("totalJobsCount") : jobs.size();
        String userPrompt = String.format("""
                === 目标企业基本信息 ===
                企业名称：%s
                所属行业：%s
                人员规模：%s
                融资阶段：%s
                企业性质：%s
                是否猎头/代招：%s

                === 该企业近期的岗位汇总（共 %s 岗，展示前 %d 岗） ===
                %s
                """,
                firstNonBlank(asString(companyInfo.get("companyFullName")), name),
                firstNonBlank(asString(companyInfo.get("industry")), "未知"),
                firstNonBlank(asString(companyInfo.get("scale")), "未知"),
                firstNonBlank(asString(companyInfo.get("stage")), "未知"),
                firstNonBlank(asString(companyInfo.get("companyType")), "未知"),
                Boolean.TRUE.equals(companyInfo.get("isAgency")) ? "是" : "否",
                totalJobsCount,
                jobs.size(),
                jobLines.length() > 0 ? jobLines.toString() : "暂无详细岗位信息"
        );

        String briefText;
        try {
            briefText = llmClient.callAI(AI_BRIEF_SYSTEM_PROMPT, userPrompt, url, key, model, mode);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to generate AI brief for company: {}", name, e);
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "生成企业调研简报失败: " + e.getMessage());
        }

        if (briefText == null || briefText.isBlank()) {
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "AI 返回内容为空");
        }

        Map<String, Object> savePayload = new HashMap<>();
        savePayload.put("companyName", name);
        savePayload.put("aiBrief", briefText);
        saveCompanyNote(savePayload);

        return Map.of("aiBrief", briefText);
    }

    private Map<String, Boolean> parseChecklist(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(rawJson, new TypeReference<Map<String, Boolean>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private String formatSkills(Object skillsObj) {
        if (skillsObj instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (int i = 0; i < Math.min(6, list.size()); i++) {
                if (list.get(i) != null) parts.add(String.valueOf(list.get(i)));
            }
            return String.join("/", parts);
        }
        return "";
    }

    private String asString(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String firstNonBlank(String a, String b) {
        return (a != null && !a.isBlank()) ? a : (b != null ? b : "");
    }
}
