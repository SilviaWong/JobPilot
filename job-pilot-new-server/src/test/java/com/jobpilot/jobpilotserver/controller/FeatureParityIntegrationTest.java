package com.jobpilot.jobpilotserver.controller;

import com.jobpilot.jobpilotserver.common.result.Result;
import com.jobpilot.jobpilotserver.model.entity.AiSkill;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class FeatureParityIntegrationTest {

    @Autowired
    private CompanyController companyController;

    @Autowired
    private JobController jobController;

    @Autowired
    private SkillController skillController;

    @Test
    @SuppressWarnings("unchecked")
    public void testCompanyNoteReadAndUpsert() {
        String testComp = "测试背调企业科技有限公司";

        Result<Map<String, Object>> emptyRes = companyController.getCompanyNote(testComp);
        assertTrue(emptyRes.getSuccess());
        assertEquals(testComp, emptyRes.getData().get("companyName"));
        assertTrue(emptyRes.getData().get("riskChecklist") instanceof Map);

        Map<String, Object> savePayload = Map.of(
                "companyName", testComp,
                "businessModel", "核心 SaaS + AI 工作流平台",
                "riskChecklist", Map.of("salary_structure", true, "overtime_culture", true),
                "interviewPrep", "反问：团队 Q4 最核心的业务里程碑是什么？",
                "offerNotes", "15薪，公积金12%"
        );
        Result<Map<String, Object>> savedRes = companyController.saveCompanyNote(savePayload);
        assertTrue(savedRes.getSuccess());
        assertEquals("核心 SaaS + AI 工作流平台", savedRes.getData().get("businessModel"));

        Result<Map<String, Object>> reloaded = companyController.getCompanyNote(testComp);
        assertTrue(reloaded.getSuccess());
        Map<String, Boolean> checklist = (Map<String, Boolean>) reloaded.getData().get("riskChecklist");
        assertEquals(Boolean.TRUE, checklist.get("salary_structure"));
        assertEquals("15薪，公积金12%", reloaded.getData().get("offerNotes"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testJobsViewTabCountsAndRefreshQueue() {
        Result<List<Object>> jobsRes = jobController.getJobs(
                1, 20, "normal", null, null, null,
                "all", "all", "", "all", "all", "all", null,
                "all", "all", "all", null, "active", null, true, false
        );
        assertTrue(jobsRes.getSuccess());
        assertNotNull(jobsRes.getTabCounts());
        Map<String, Long> tabCounts = (Map<String, Long>) jobsRes.getTabCounts();
        assertTrue(tabCounts.containsKey("recommended"));
        assertTrue(tabCounts.containsKey("active"));
        assertTrue(tabCounts.containsKey("favorites"));
        assertTrue(tabCounts.containsKey("archived"));
        assertTrue(tabCounts.get("active") >= 1);

        Result<Map<String, Object>> refreshRes = jobController.getRefreshQueue("all_normal", "all", 0, 20);
        assertTrue(refreshRes.getSuccess());
        assertNotNull(refreshRes.getData());
        assertTrue(refreshRes.getData().containsKey("totalPending"));
        assertTrue(refreshRes.getData().containsKey("batchCount"));
        assertTrue(refreshRes.getData().containsKey("jobs"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testCompaniesViewTabCountsAndSort() {
        Result<List<Object>> compRes = companyController.getCompanies(
                1, 20, null, "normal", "direct", "all", "all", null,
                "all", "maxAiScore", false, true, true
        );
        assertTrue(compRes.getSuccess());
        assertNotNull(compRes.getTabCounts());
        Map<String, Integer> tabCounts = (Map<String, Integer>) compRes.getTabCounts();
        assertTrue(tabCounts.containsKey("recommended"));
        assertTrue(tabCounts.containsKey("active"));
        assertTrue(tabCounts.containsKey("all"));
        assertTrue(tabCounts.get("all") >= 1);
    }

    @Test
    public void testSkillCreateAndDelete() {
        AiSkill skill = new AiSkill();
        skill.setName("测试技能-Parity");
        skill.setDescription("校验 SkillController 创建与删除");
        skill.setSystemPrompt("You are a helpful assistant.");
        skill.setUserPrompt("Analyze {{jobTitle}}");
        skill.setIsActive(true);

        Result<AiSkill> created = skillController.createSkill(skill);
        assertTrue(created.getSuccess());
        assertNotNull(created.getData().getId());

        Result<Void> deleted = skillController.deleteSkill(created.getData().getId());
        assertTrue(deleted.getSuccess());
    }
}
