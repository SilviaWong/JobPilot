package com.jobpilot.jobpilotserver.controller;

import com.jobpilot.jobpilotserver.common.result.Result;
import com.jobpilot.jobpilotserver.model.dto.CompanyBlacklistRequest;
import com.jobpilot.jobpilotserver.model.dto.CompanyMergeRequest;
import com.jobpilot.jobpilotserver.model.entity.BlacklistedCompany;
import com.jobpilot.jobpilotserver.model.entity.Company;
import com.jobpilot.jobpilotserver.service.CompanyNoteService;
import com.jobpilot.jobpilotserver.service.CompanyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;
    private final CompanyNoteService companyNoteService;

    public CompanyController(CompanyService companyService) {
        this(companyService, null);
    }

    @Autowired
    public CompanyController(CompanyService companyService,
                             @Autowired(required = false) CompanyNoteService companyNoteService) {
        this.companyService = companyService;
        this.companyNoteService = companyNoteService;
    }

    @GetMapping
    public Result<List<Object>> getCompanies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String query,
            @RequestParam(required = false, defaultValue = "normal") String status,
            @RequestParam(required = false, defaultValue = "direct") String agencyFilter,
            @RequestParam(required = false, defaultValue = "all") String platformFilter,
            @RequestParam(required = false, defaultValue = "all") String city,
            @RequestParam(required = false) String cityFilter,
            @RequestParam(required = false, defaultValue = "") String viewTab,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "false") boolean showBlacklisted,
            @RequestParam(required = false, defaultValue = "false") boolean includeTabCounts,
            @RequestParam(required = false, defaultValue = "false") boolean refresh) {

        if (refresh) {
            companyService.invalidatePanoramaCache();
        }
        int safePage = Math.max(1, page);
        int safePageSize = Math.min(200, Math.max(1, pageSize));
        String effectiveCity = (cityFilter != null && !cityFilter.isEmpty() && !"all".equalsIgnoreCase(cityFilter)) ? cityFilter : city;
        String effectiveSortBy = (sortBy != null && !sortBy.isBlank())
                ? sortBy
                : ("recommended".equalsIgnoreCase(viewTab) ? "maxAiScore"
                    : ("active".equalsIgnoreCase(viewTab) ? "activeJobs" : "totalJobs"));

        Map<String, Object> res = companyService.getCompanies(safePage, safePageSize, query, status, agencyFilter,
                platformFilter, effectiveCity, viewTab, effectiveSortBy, showBlacklisted, includeTabCounts);
        List<Object> data = (List<Object>) res.get("data");
        Integer total = (Integer) res.get("total");
        Result<List<Object>> result = Result.success(data, total != null ? total.longValue() : 0L, (Boolean) res.get("hasMore"));
        if (res.containsKey("tabCounts")) {
            result.setTabCounts(res.get("tabCounts"));
        }
        return result;
    }

    @PutMapping("/agency")
    public Result<Boolean> putAgency(@RequestBody Map<String, Object> body) {
        String companyName = body != null ? (String) body.get("companyName") : null;
        Boolean isAgency = body != null && body.get("isAgency") != null ? (Boolean) body.get("isAgency") : false;
        boolean success = companyService.putAgency(companyName, isAgency);
        return Result.success(success);
    }

    @GetMapping("/all")
    public Result<List<Company>> getAllCompanies() {
        return Result.success(companyService.getAllCompanies());
    }

    @GetMapping("/blacklist")
    public Result<List<BlacklistedCompany>> getBlacklist() {
        return Result.success(companyService.getBlacklist());
    }

    @PostMapping("/blacklist")
    public Result<Boolean> addBlacklist(@RequestBody CompanyBlacklistRequest request) {
        String companyName = request != null ? request.getCompanyName() : null;
        String reason = request != null ? request.getReason() : null;
        return Result.success(companyService.addBlacklist(companyName, reason));
    }

    @DeleteMapping("/blacklist/{companyName}")
    public Result<Boolean> removeBlacklist(@PathVariable String companyName) {
        return Result.success(companyService.removeBlacklist(companyName));
    }

    @PostMapping("/merge")
    public Result<Boolean> mergeCompanies(@RequestBody CompanyMergeRequest request) {
        String targetName = request != null ? request.getTargetName() : null;
        List<String> sourceNames = request != null ? request.getSourceNames() : null;
        return Result.success(companyService.mergeCompanies(targetName, sourceNames));
    }

    @GetMapping("/note")
    public Result<Map<String, Object>> getCompanyNote(@RequestParam String companyName) {
        return Result.success(companyNoteService.getCompanyNote(companyName));
    }

    @PutMapping("/note")
    public Result<Map<String, Object>> saveCompanyNote(@RequestBody Map<String, Object> body) {
        return Result.success(companyNoteService.saveCompanyNote(body));
    }

    @PostMapping("/ai-brief")
    public Result<Map<String, Object>> generateCompanyAiBrief(@RequestBody Map<String, Object> body) {
        return Result.success(companyNoteService.generateCompanyAiBrief(body));
    }
}
