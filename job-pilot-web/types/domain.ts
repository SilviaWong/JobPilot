export interface AiJobResult {
  jobId: string
  score?: number | null
  matchLevel?: string | null
  resultText?: string | null
  intro?: string | null
  predictedQuestions?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface Job {
  id: string
  jobId: string
  title: string
  companyName: string
  companyFullName?: string | null
  companyId?: string | null
  salary: string
  salaryMin?: number | null
  salaryMax?: number | null
  salaryAvg?: number | null
  salaryMonths?: number | null
  location?: string | null
  city?: string | null
  area?: string | null
  education?: string | null
  experience?: string | null
  jobUrl?: string | null
  jobDesc?: string | null
  skills?: string[] | string | null
  welfareList?: string[] | string | null
  hrName?: string | null
  hrPosition?: string | null
  hrActiveStatus?: string | null
  hrActiveLevel?: string | null
  platformPublishTime?: string | null
  platformUpdateTime?: string | null
  isHeadhunter?: boolean
  platform: string
  status: string
  applyStatus?: string | null
  appliedAt?: string | null
  statusUpdatedAt?: string | null
  firstSeen?: string | null
  lastSeen?: string | null
  isFavorited?: boolean
  isHidden?: boolean
  isBlacklisted?: boolean
  tags?: string[] | string | null
  aiResult?: AiJobResult | null
  normalizedData?: Record<string, unknown> | null
  createdAt?: string
  updatedAt?: string
}

export interface Interview {
  id: string
  jobId: string
  time: string
  type: string
  round: string
  note?: string | null
  debrief?: string | null
  jobTitle?: string
  companyName?: string
  createdAt?: string
  updatedAt?: string
}

export interface ResumeProfile {
  id: string
  title: string
  targetRole?: string | null
  tags?: string | null
  content: string
  isDefault?: boolean
  createdAt?: string
  updatedAt?: string
}

export interface ApiResponse<T = unknown> {
  code?: number
  success: boolean
  message?: string
  error?: string
  data?: T
  total?: number
  hasMore?: boolean
  meta?: Record<string, unknown>
}
