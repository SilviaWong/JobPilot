-- =================================================================
-- JobPilot 数据库 DDL 增量迁移脚本
-- 用于在已有 SQLite / H2 数据库中加入 Job 与 Company 表新增的页面展示字段
-- =================================================================

-- 1. Job 表增加页面展示字段
ALTER TABLE "Job" ADD COLUMN "experience" TEXT;
ALTER TABLE "Job" ADD COLUMN "city" TEXT;
ALTER TABLE "Job" ADD COLUMN "area" TEXT;
ALTER TABLE "Job" ADD COLUMN "businessDistrict" TEXT;
ALTER TABLE "Job" ADD COLUMN "jobUrl" TEXT;
ALTER TABLE "Job" ADD COLUMN "jobDesc" TEXT;
ALTER TABLE "Job" ADD COLUMN "skills" TEXT;
ALTER TABLE "Job" ADD COLUMN "welfareList" TEXT;
ALTER TABLE "Job" ADD COLUMN "hrName" TEXT;
ALTER TABLE "Job" ADD COLUMN "hrPosition" TEXT;
ALTER TABLE "Job" ADD COLUMN "platformPublishTime" TEXT;
ALTER TABLE "Job" ADD COLUMN "platformUpdateTime" TEXT;
ALTER TABLE "Job" ADD COLUMN "isHeadhunter" BOOLEAN DEFAULT false;
ALTER TABLE "Job" ADD COLUMN "clientCompanyName" TEXT;

-- 2. Company 表增加公司基本信息与福利字段
ALTER TABLE "Company" ADD COLUMN "industry" TEXT;
ALTER TABLE "Company" ADD COLUMN "scale" TEXT;
ALTER TABLE "Company" ADD COLUMN "stage" TEXT;
ALTER TABLE "Company" ADD COLUMN "companyDesc" TEXT;
ALTER TABLE "Company" ADD COLUMN "welfare" TEXT;
ALTER TABLE "Company" ADD COLUMN "companyType" TEXT;
ALTER TABLE "Company" ADD COLUMN "creditCode" TEXT;
ALTER TABLE "Company" ADD COLUMN "logo" TEXT;
ALTER TABLE "Company" ADD COLUMN "welfareList" TEXT;
ALTER TABLE "Company" ADD COLUMN "rawData3" TEXT;

-- 3. 多版本简历与看板流转日志表
CREATE TABLE IF NOT EXISTS "resume_profiles" (
    "id" TEXT NOT NULL PRIMARY KEY,
    "title" TEXT NOT NULL,
    "targetRole" TEXT,
    "tags" TEXT,
    "content" TEXT NOT NULL,
    "isDefault" BOOLEAN NOT NULL DEFAULT false,
    "createdAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS "job_status_logs" (
    "id" TEXT NOT NULL PRIMARY KEY,
    "jobRecordId" TEXT NOT NULL,
    "fromStatus" TEXT NOT NULL,
    "toStatus" TEXT NOT NULL,
    "note" TEXT,
    "createdAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "job_status_logs_jobRecordId_fkey" FOREIGN KEY ("jobRecordId") REFERENCES "Job" ("id") ON DELETE CASCADE ON UPDATE CASCADE
);

-- 4. 企业背调、面试准备与 Offer 核实档案表
CREATE TABLE IF NOT EXISTS "company_notes" (
    "companyName" TEXT NOT NULL PRIMARY KEY,
    "businessModel" TEXT,
    "riskChecklist" TEXT,
    "interviewPrep" TEXT,
    "offerNotes" TEXT,
    "aiBrief" TEXT,
    "createdAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
