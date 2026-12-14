export type Residency = 'LOCAL' | 'FOREIGNER'
export type Citizenship = 'SINGAPORE_CITIZEN' | 'PERMANENT_RESIDENT'
export type RegistrationStatus = 'PENDING' | 'SCHEDULED' | 'PASSED' | 'FAILED' | 'ABSENT' | 'CANCELLED'
export type ExamResult = 'PASS' | 'FAIL' | 'ABSENT'
export type SessionStatus = 'PLANNED' | 'NOTIFIED' | 'RESULTS_RELEASED'
export type EmailType = 'SESSION_PARTICIPANT' | 'SESSION_COORDINATOR' | 'ECERT' | 'FAIL_REREGISTER'
export type EmailStatus = 'PENDING' | 'SENT' | 'FAILED'

/** A page of a paginated list endpoint (page is 0-based). */
export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
}

export interface Me {
  username: string
  displayName: string
}

export interface Course {
  id: number
  code: string
  name: string
  category: string
  variant: 'NEW' | 'REFRESHER' | 'RENEWAL'
  durationDays: number
  feeSgd: number
  certValidityYears: number
  targetAudience: string | null
  active: boolean
}

export interface ParticipantInput {
  residency: Residency
  fullName: string
  dateOfBirth: string
  email: string
  mobile: string
  company?: string
  cocGrade?: string
  cocNumber?: string
  nric?: string
  citizenship?: Citizenship
  passportNo?: string
  nationality?: string
  passportExpiry?: string
  fin?: string
}

export interface Participant extends ParticipantInput {
  id: number
  idNumber: string
  /** Same-origin photo URL with a version (?v=), or null without a photo. */
  photoUrl: string | null
}

export interface Registration {
  id: number
  participantId: number
  participantName: string
  residency: Residency
  idNumber: string
  nationality: string | null
  email: string
  mobile: string
  company: string | null
  courseId: number
  courseCode: string
  courseName: string
  status: RegistrationStatus
  attemptNo: number
  remarks: string | null
  result: ExamResult | null
  assessorRemarks: string | null
  registeredAt: string
  resultRecordedAt: string | null
  /** Failed or absent with no open registration for this course yet; the backend works it out. */
  canReregister: boolean
  sessionId: number | null
  examDate: string | null
  certificateId: number | null
  certNo: string | null
}

export interface SessionFields {
  examDate: string
  startTime: string
  venue: string
  coordinatorName: string
  coordinatorEmail: string
  capacity: number
}

export interface ExamSession extends SessionFields {
  id: number
  courseId: number
  courseCode: string
  courseName: string
  participantCount: number
  status: SessionStatus
  notifiedAt: string | null
  resultsReleasedAt: string | null
}

export interface SessionDetail {
  session: ExamSession
  registrations: Registration[]
}

export interface ParticipantDetail {
  participant: Participant
  registrations: Registration[]
}

export interface EmailLog {
  id: number
  type: EmailType
  recipient: string
  subject: string
  status: EmailStatus
  errorMessage: string | null
  examSessionId: number | null
  registrationId: number | null
  attempts: number
  createdAt: string
  sentAt: string | null
}

export interface Dashboard {
  pending: number
  scheduled: number
  passed: number
  failed: number
  failedEmails: number
  pendingByCourse: {
    courseId: number
    courseCode: string
    courseName: string
    count: number
  }[]
  upcomingSessions: ExamSession[]
}
