export type Role = 'REQUESTER' | 'AGENT' | 'ADMIN';
export type TicketStatus = 'NEW' | 'ANALYSING' | 'ANALYSED' | 'IN_PROGRESS' | 'RESOLVED';
export type AnalysisStatus = 'PENDING' | 'RUNNING' | 'DONE' | 'FAILED';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Category =
  | 'ACCOUNT_ACCESS' | 'BILLING' | 'BUG' | 'NETWORK' | 'HARDWARE' | 'FEATURE_REQUEST' | 'GENERAL';

export const STATUSES: TicketStatus[] = ['NEW', 'ANALYSING', 'ANALYSED', 'IN_PROGRESS', 'RESOLVED'];
export const PRIORITIES: Priority[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
export const CATEGORIES: Category[] = [
  'ACCOUNT_ACCESS', 'BILLING', 'BUG', 'NETWORK', 'HARDWARE', 'FEATURE_REQUEST', 'GENERAL',
];

export interface User {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  enabled: boolean;
}

export interface NewUser {
  email: string;
  fullName: string;
  password: string;
  role: Role;
}

export interface TicketSummary {
  id: number;
  title: string;
  status: TicketStatus;
  analysisStatus: AnalysisStatus;
  category: Category | null;
  priority: Priority | null;
  suggestedTeam: string | null;
  requesterName: string;
  assigneeName: string | null;
  createdAt: string;
}

export interface Analysis {
  category: Category;
  priority: Priority;
  summary: string;
  suggestedTeam: string;
  analyser: string;
  analysedAt: string;
}

export interface Reply {
  content: string;
  approved: boolean;
  approvedBy: string | null;
  approvedAt: string | null;
}

export interface TicketDetail {
  id: number;
  title: string;
  description: string;
  status: TicketStatus;
  analysisStatus: AnalysisStatus;
  requesterName: string;
  assigneeName: string | null;
  assigneeId: number | null;
  createdAt: string;
  updatedAt: string;
  analysis: Analysis | null;
  reply: Reply | null;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface AuditEvent {
  action: string;
  actor: string;
  detail: string | null;
  at: string;
}

export interface Metrics {
  totalTickets: number;
  byStatus: Record<string, number>;
  byCategory: Record<string, number>;
  byPriority: Record<string, number>;
  byTeam: Record<string, number>;
  failedAnalyses: number;
  approvedReplies: number;
  approvedWithoutEdit: number;
  averageMinutesToApproval: number | null;
}

export interface TicketFilter {
  status?: TicketStatus | '';
  category?: Category | '';
  priority?: Priority | '';
  q?: string;
  assignedToMe?: boolean;
  page?: number;
}
