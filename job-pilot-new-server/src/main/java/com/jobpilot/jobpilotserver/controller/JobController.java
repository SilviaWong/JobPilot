package com.jobpilot.jobpilotserver.controller;

import com.jobpilot.jobpilotserver.common.result.Result;
import com.jobpilot.jobpilotserver.model.dto.*;
import com.jobpilot.jobpilotserver.model.entity.Job;
import com.jobpilot.jobpilotserver.service.JobService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public Result<List<Object>> getJobs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "normal") String status,
            @RequestParam(required = false) Boolean filterFavoritesOnly,
            @RequestParam(required = false) Boolean filterShowHidden,
            @RequestParam(required = false) Boolean filterShowBlacklisted,
            @RequestParam(defaultValue = "all") String platform,
            @RequestParam(defaultValue = "all") String education,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "all") String aiDiagnosisFilter,
            @RequestParam(required = false, defaultValue = "all") String headhunterFilter,
            @RequestParam(required = false, defaultValue = "all") String city,
            @RequestParam(required = false) String cityCode,
            @RequestParam(required = false, defaultValue = "all") String salaryFilter,
            @RequestParam(required = false, defaultValue = "all") String lifecycleFilter,
            @RequestParam(required = false, defaultValue = "all") String hrActiveFilter,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "") String viewTab,
            @RequestParam(required = false) Integer minAiScore,
            @RequestParam(required = false, defaultValue = "false") boolean includeTabCounts,
            @RequestParam(required = false, defaultValue = "false") boolean filterMissingBossDetail) {

        int safePage = Math.max(1, page);
        int safePageSize = Math.min(200, Math.max(1, pageSize));
        String effectiveCity = (cityCode != null && !cityCode.isBlank() && !"all".equalsIgnoreCase(cityCode)) ? cityCode : city;
        String effectiveSortBy = (sortBy != null && !sortBy.isBlank())
                ? sortBy
                : ("recommended".equalsIgnoreCase(viewTab) ? "aiScoreDesc" : "updatedAt");

        Map<String, Object> res = jobService.getJobs(safePage, safePageSize, status, filterFavoritesOnly,
                filterShowHidden, filterShowBlacklisted, platform, education, keyword, aiDiagnosisFilter,
                headhunterFilter, effectiveCity, salaryFilter, lifecycleFilter, hrActiveFilter, effectiveSortBy,
                viewTab, minAiScore, includeTabCounts, filterMissingBossDetail);

        List<Object> data = (List<Object>) res.get("data");
        Long total = (Long) res.get("total");
        Boolean hasMore = (Boolean) res.get("hasMore");

        Result<List<Object>> result = Result.success(data, total, hasMore);
        if (res.containsKey("tabCounts")) {
            result.setTabCounts(res.get("tabCounts"));
        }
        return result;
    }

    @GetMapping("/refresh-queue")
    public Result<Map<String, Object>> getRefreshQueue(
            @RequestParam(defaultValue = "high_value") String scope,
            @RequestParam(defaultValue = "all") String platform,
            @RequestParam(defaultValue = "7") int staleDays,
            @RequestParam(defaultValue = "20") int limit) {
        return Result.success(jobService.getRefreshQueue(scope, platform, staleDays, limit));
    }

    @GetMapping("/kanban")
    public Result<List<com.jobpilot.jobpilotserver.model.vo.JobDetailVO>> getKanbanJobs() {
        return Result.success(jobService.getKanbanJobs());
    }

    @GetMapping("/{id}")
    public Result<Job> getJobById(@PathVariable String id) {
        Job job = jobService.getById(id);
        if (job == null) {
            job = jobService.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Job>().eq(Job::getJobId, id));
        }
        return Result.success(job);
    }

    @PutMapping("/{id}/status")
    public Result<Job> updateStatus(@PathVariable String id, @RequestBody JobStatusUpdateRequest request) {
        String status = request != null ? request.getStatus() : null;
        String note = request != null ? request.getNote() : null;
        Job updated = jobService.updateJobStatus(id, status, note);
        return Result.success(updated);
    }

    @PutMapping("/{id}")
    public Result<Job> updateAttributes(@PathVariable String id, @RequestBody JobAttributesUpdateRequest request) {
        Boolean isFavorited = request != null ? request.getIsFavorited() : null;
        Boolean isHidden = request != null ? request.getIsHidden() : null;
        List<String> tags = request != null ? request.getTags() : null;

        Job updated = jobService.updateJobAttributes(id, isFavorited, isHidden, tags);
        return Result.success(updated);
    }

    @PutMapping("/batch")
    public Result<Map<String, Object>> batchUpdate(@RequestBody JobBatchUpdateRequest request) {
        List<String> ids = request != null ? request.getIds() : null;
        Boolean isFavorited = request != null ? request.getIsFavorited() : null;
        Boolean isHidden = request != null ? request.getIsHidden() : null;
        List<String> tags = request != null ? request.getTags() : null;
        int count = jobService.batchUpdate(ids, isFavorited, isHidden, tags);
        return Result.success(Map.of("count", count));
    }

    @DeleteMapping("/batch")
    public Result<Map<String, Object>> batchDelete(@RequestBody BatchIdsRequest request) {
        List<String> ids = request != null ? request.getIds() : null;
        int count = jobService.batchDelete(ids);
        return Result.success(Map.of("count", count));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteJob(@PathVariable String id) {
        boolean ok = jobService.deleteJob(id);
        if (ok) {
            return Result.success(null);
        }
        return Result.error("删除失败，职位不存在");
    }

    @PostMapping("/analyze")
    public Result<Object> analyzeJob(@RequestBody JobAiAnalyzeRequest request) {
        String jobId = request != null ? request.getJobId() : null;
        String resumeProfileId = request != null ? request.getResumeProfileId() : null;
        Map<String, Object> res = jobService.analyzeJob(jobId, resumeProfileId);
        return Result.success(res.get("data"));
    }

    @PostMapping("/generate-greeting")
    public Result<Object> generateGreeting(@RequestBody JobAiAnalyzeRequest request) {
        String jobId = request != null ? request.getJobId() : null;
        String resumeProfileId = request != null ? request.getResumeProfileId() : null;
        Map<String, Object> res = jobService.generateGreeting(jobId, resumeProfileId);
        return Result.success(res.get("data"));
    }

    @PostMapping("/predict-questions")
    public Result<Object> predictQuestions(@RequestBody JobAiAnalyzeRequest request) {
        String jobId = request != null ? request.getJobId() : null;
        String resumeProfileId = request != null ? request.getResumeProfileId() : null;
        Map<String, Object> res = jobService.predictQuestions(jobId, resumeProfileId);
        return Result.success(res.get("data"));
    }

    @PostMapping("/gap-analysis")
    public Result<Object> gapAnalysis(@RequestBody JobAiAnalyzeRequest request) {
        String jobId = request != null ? request.getJobId() : null;
        String resumeProfileId = request != null ? request.getResumeProfileId() : null;
        Map<String, Object> res = jobService.gapAnalysis(jobId, resumeProfileId);
        return Result.success(res.get("data"));
    }
}