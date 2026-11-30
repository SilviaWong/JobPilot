INSERT OR IGNORE INTO "Company" (
    "id", "companyName", "companyFullName", "companyId", "sourcePlatform",
    "industry", "scale", "stage", "isAgency", "createdAt", "updatedAt"
) VALUES (
    'comp-test-1', '测试科技有限公司', '测试科技有限公司', 'c-1001', 'Boss直聘',
    '互联网', '1000-9999人', 'D轮及以上', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
);

INSERT OR IGNORE INTO "Job" (
    "id", "jobId", "title", "companyName", "companyFullName", "companyId",
    "salary", "salaryMin", "salaryMax", "salaryAvg", "salaryMonths",
    "location", "city", "education", "experience", "expMinYears", "expMaxYears",
    "skills", "hrActiveLevel", "isHeadhunter", "platform", "status", "applyStatus",
    "firstSeen", "lastSeen", "rawData", "dataSource", "isFavorited", "isHidden",
    "createdAt", "updatedAt"
) VALUES
(
    'job-test-1', 'boss-test-001', '高级 Java 后端工程师', '测试科技有限公司', '测试科技有限公司', 'c-1001',
    '25-35K', 25.0, 35.0, 30.0, 14,
    '上海·浦东新区', '上海', '本科', '3-5年', 3, 5,
    '["Java","Spring Boot","MySQL"]', 'active', 0, 'Boss直聘', 'normal', 'applied',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '{}', 'test_seed', 1, 0,
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
),
(
    'job-test-2', 'zl-test-002', '全栈开发工程师', '测试科技有限公司', '测试科技有限公司', 'c-1001',
    '18-25K', 18.0, 25.0, 21.5, 12,
    '北京·海淀区', '北京', '本科', '1-3年', 1, 3,
    '["Vue","TypeScript","Java"]', 'normal', 0, '智联', 'normal', 'none',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '{}', 'test_seed', 0, 0,
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
);

INSERT OR IGNORE INTO "StandardQuestion" (
    "id", "title", "domain", "categoryTags", "corePoints", "answerKey", "tags", "createdAt", "updatedAt"
) VALUES
(
    'q-test-1', 'HashMap 底层数据结构与扩容机制是什么？', 'Java基础', '["集合","并发"]',
    '数组+链表+红黑树，负载因子0.75，2倍扩容', 'JDK8 引入红黑树避免链表退化', 'T1-必考',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
),
(
    'q-test-2', 'Spring Boot 自动装配原理是什么？', 'Spring', '["框架"]',
    '@EnableAutoConfiguration + AutoConfiguration.imports', '基于条件注解按需加载 Bean', 'T2-高频',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
);

INSERT OR IGNORE INTO "QuestionVariant" (
    "id", "standardQuestionId", "serialNo", "title", "createdAt", "updatedAt"
) VALUES (
    'qv-test-1', 'q-test-1', 1, '请讲一下 JDK 1.8 中 HashMap 为什么引入红黑树？',
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
);
