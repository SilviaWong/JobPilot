package com.jobpilot.jobpilotserver.service;

import java.util.Map;

public interface CompanyNoteService {
    Map<String, Object> getCompanyNote(String companyName);
    Map<String, Object> saveCompanyNote(Map<String, Object> body);
    Map<String, Object> generateCompanyAiBrief(Map<String, Object> body);
}
