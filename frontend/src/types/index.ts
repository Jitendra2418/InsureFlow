export type UserRole = 'CUSTOMER' | 'ADMIN' | 'OPERATIONS';

export interface Client {
  id: string;
  name: string;
  clientId: string;
  code: string;
  businessType: 'Bank' | 'Creditunion' | 'Affinity partner' | 'Association' | string;
  status: 'A-ACTIVE' | 'IA-INACTIVE' | string;
  address?: string;
  state?: string;
  contactEmail?: string;
  isActive: boolean;
  createdAt: string;
}

export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  dateOfBirth?: string;
  phone?: string;
  aadharNumber?: string;
  role: UserRole;
  createdAt?: string;
}

export interface Beneficiary {
  id?: string;
  firstName: string;
  lastName: string;
  relationship: string;
  percentage: number;
  phone?: string;
  isPrimary?: boolean;
  guardianName?: string;
}

export interface PolicyAuditLog {
  id: string;
  action: string;
  old_value?: Record<string, unknown> | null;
  new_value?: Record<string, unknown> | null;
  changed_at: string;
  first_name?: string;
  last_name?: string;
}

export interface Policy {
  id: string;
  policyNumber: string;
  userId: string;
  productId: string;
  productName: string;
  productCode: 'DD' | 'HP' | 'RC';
  coverAmount: number;
  monthlyPremium: number;
  annualPremium?: number;
  dailyRate?: number;
  status: 'ACTIVE' | 'CANCELLED' | 'LAPSED';
  effectiveDate: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  zipCode: string;
  beneficiaries: Beneficiary[];
  campaignCode?: string;
  certificateKey?: string;
  auditLogs?: PolicyAuditLog[];
  createdAt: string;
}

export interface Product {
  id: string;
  name: string;
  code: string;
  status: string;
  description?: string;
  premiumRatePerThousand?: number;
}

export interface Campaign {
  id: string;
  campaignId: string;
  name: string;
  description?: string;
  clientId: string;
  clientName: string;
  productId: string;
  productName: string;
  productCode?: string;
  status: 'ACTIVE' | 'INACTIVE' | 'PLANNED' | string;
  startDate: string;
  endDate: string;
  createdAt: string;
  eventsCount?: number;
}

export interface CampaignEvent {
  id: string;
  campaignId: string;
  eventId: string;
  channel: 'Telemarketting' | 'Banner' | 'Collection' | 'Letter' | 'NewsLetter' | string;
  media: 'mail' | 'direct mail' | string;
  scheduledDrop: string;
  finalDescription?: string;
  eventType: 'mailing' | 'Remailing' | 'follow up mail' | 'BSM(benefit statement mailing)' | string;
  quantity: number;
  createdAt: string;
  campaignCode?: string;
  campaignName?: string;
  clientName?: string;
  productName?: string;
  segmentsCount?: number;
  allocatedTarget?: number;
}

export interface Segment {
  id: string;
  eventId: string;
  name: string;
  insuranceStatus: 'I' | 'UI';
  clientId: string;
  clientName?: string;
  clientCode?: string;
  state: string;
  spokenKey: string;
  target: number;
  description?: string;
  createdAt: string;
  eventCode?: string;
  eventQuantity?: number;
  eventChannel?: string;
  campaignCode?: string;
  campaignName?: string;
}

export interface CustomerStats {
  insuredCount: number;
  uninsuredCount: number;
  totalCustomers: number;
}

export interface ClaimDocument {
  id: string;
  fileName: string;
  s3Key: string;
  contentType?: string;
  fileSize?: number;
  uploadedAt: string;
  analysis?: ClaimDocumentAnalysis;
}

export interface ClaimDocumentAnalysis {
  id: string;
  documentId: string;
  summary: string;
  benefitCode: string;
  evidence?: string;
  confidence: number;
  confidencePercent: number;
  benefitPercentage: number;
  policyCoverAmount: number;
  suggestedPayout: number;
  needsManualReview: boolean;
  analyzedAt?: string;
}

export type ClaimStatus = 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED';

export type PremiumStatus = 'PENDING' | 'PAID' | 'FAILED' | 'RETRY_SCHEDULED';

export interface RetryHistory {
  id: string;
  retryNumber: number;
  scheduledAt: string;
  attemptedAt?: string;
  result?: string;
}

export interface PremiumRecord {
  id: string;
  billingMonth: string;
  amount: number | string;
  status: PremiumStatus;
  retryCount: number;
  dueDate?: string;
  paidAt?: string;
  createdAt: string;
  policyId: string;
  policyNumber: string;
  coverAmount: number | string;
  monthlyPremium: number | string;
  effectiveDate: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  zipCode: string;
  userId: string;
  firstName: string;
  lastName: string;
  customerName: string;
  customerEmail: string;
  customerPhone?: string;
  productName: string;
  retryHistory: RetryHistory[];
}

export interface BillingStats {
  paid: number;
  pending: number;
  failed: number;
  retryScheduled: number;
  totalCollected: number;
  totalOutstanding: number;
  totalPolicies: number;
}

export interface Claim {
  id: string;
  claimNumber: string;
  policyId: string;
  policyNumber: string;
  userId: string;
  insuredFirstName: string;
  insuredLastName: string;
  insuredName: string;
  insuredEmail: string;
  insuredPhone?: string;
  productId: string;
  productName: string;
  productCode?: string;
  incidentType: string;
  incidentDate: string;
  description?: string;
  status: ClaimStatus;
  claimedAmount: number | string;
  approvedAmount?: number | string;
  reviewerNotes?: string;
  reviewedAt?: string;
  createdAt: string;
  updatedAt: string;
  documents: ClaimDocument[];
}

export interface CampaignEnrollmentMetric {
  campaignId: string;
  campaignCode: string;
  campaignName: string;
  status: string;
  startDate?: string;
  endDate?: string;
  clientName: string;
  clientCode: string;
  productName: string;
  productCode: string;
  enrollmentCount: number;
  totalCoverSum: number | string;
  totalMonthlyPremium: number | string;
}

export interface SegmentResponseRateMetric {
  segmentId: string;
  segmentName: string;
  spokenKey: string;
  insuranceStatus: 'I' | 'UI' | string;
  state: string;
  targetCount: number;
  clientName: string;
  clientCode: string;
  eventCode: string;
  campaignCode: string;
  campaignName: string;
  enrolledCount: number;
  responseRate: number;
}

export interface ActivePolicyMetric {
  id: string;
  policyNumber: string;
  coverAmount: number | string;
  monthlyPremium: number | string;
  status: string;
  coverageApproved?: boolean;
  effectiveDate: string;
  city: string;
  state: string;
  zipCode: string;
  createdAt: string;
  customerFirstName: string;
  customerLastName: string;
  customerName: string;
  customerEmail: string;
  customerPhone?: string;
  productName: string;
  productCode: string;
  campaignCode?: string;
}

export interface OpenClaimMetric {
  id: string;
  claimNumber: string;
  policyId: string;
  policyNumber: string;
  incidentType: string;
  incidentDate: string;
  description?: string;
  status: ClaimStatus;
  claimedAmount: number | string;
  createdAt: string;
  insuredFirstName: string;
  insuredLastName: string;
  insuredName: string;
  insuredEmail: string;
  insuredPhone?: string;
  productName: string;
  productCode: string;
  documentsCount: number;
}

export interface OperationsKpis {
  totalActivePolicies: number;
  totalOpenClaims: number;
  totalEnrollments: number;
  avgResponseRate: number;
  totalCampaigns: number;
  totalSegments: number;
}

export interface OperationsMetricsResponse {
  kpis: OperationsKpis;
  campaignEnrollments: CampaignEnrollmentMetric[];
  segmentResponseRates: SegmentResponseRateMetric[];
  activePolicies: ActivePolicyMetric[];
  openClaims: OpenClaimMetric[];
}
