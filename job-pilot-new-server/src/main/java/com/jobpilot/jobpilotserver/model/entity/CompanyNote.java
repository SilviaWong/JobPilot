package com.jobpilot.jobpilotserver.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("company_notes")
public class CompanyNote {

    @TableId(value = "companyName", type = IdType.INPUT)
    private String companyName;

    @TableField("businessModel")
    private String businessModel;

    @TableField("riskChecklist")
    private String riskChecklist;

    @TableField("interviewPrep")
    private String interviewPrep;

    @TableField("offerNotes")
    private String offerNotes;

    @TableField("aiBrief")
    private String aiBrief;

    @TableField("createdAt")
    private LocalDateTime createdAt;

    @TableField("updatedAt")
    private LocalDateTime updatedAt;

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getBusinessModel() { return businessModel; }
    public void setBusinessModel(String businessModel) { this.businessModel = businessModel; }

    public String getRiskChecklist() { return riskChecklist; }
    public void setRiskChecklist(String riskChecklist) { this.riskChecklist = riskChecklist; }

    public String getInterviewPrep() { return interviewPrep; }
    public void setInterviewPrep(String interviewPrep) { this.interviewPrep = interviewPrep; }

    public String getOfferNotes() { return offerNotes; }
    public void setOfferNotes(String offerNotes) { this.offerNotes = offerNotes; }

    public String getAiBrief() { return aiBrief; }
    public void setAiBrief(String aiBrief) { this.aiBrief = aiBrief; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
