export type Role = 'USER' | 'ENGINEER' | 'ADMIN';

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type IncidentStatus = 'OPEN' | 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED';

export type ActivityType =
  | 'INCIDENT_CREATED'
  | 'INCIDENT_ASSIGNED'
  | 'STATUS_CHANGED'
  | 'COMMENT_ADDED'
  | 'INCIDENT_RESOLVED';

export type NotificationType = 'INCIDENT_ASSIGNED' | 'INCIDENT_RESOLVED';

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  active: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface Incident {
  id: number;
  title: string;
  description: string;
  descriptionPreview: string;
  priority: Priority;
  status: IncidentStatus;
  createdByUserId: number;
  createdByName: string;
  assignedEngineerId: number | null;
  assignedEngineerName: string | null;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
}

export interface Comment {
  id: number;
  incidentId: number;
  authorUserId: number;
  authorName: string;
  authorRole: Role;
  content: string;
  createdAt: string;
}

export interface Activity {
  id: number;
  incidentId: number;
  activityType: ActivityType;
  actorUserId: number;
  actorName: string;
  actorRole: Role;
  description: string;
  oldStatus: IncidentStatus | null;
  newStatus: IncidentStatus | null;
  createdAt: string;
}

export interface IncidentDetail {
  incident: Incident;
  comments: Comment[];
  activities: Activity[];
}

export interface IncidentStats {
  totalCount: number;
  openCount: number;
  assignedCount: number;
  inProgressCount: number;
  resolvedCount: number;
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface NotificationItem {
  id: number;
  incidentId: number;
  type: NotificationType;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
  readAt: string | null;
}

export interface NotificationListResponse {
  items: NotificationItem[];
  unreadCount: number;
}

export interface ApiError {
  timestamp?: string;
  status?: number;
  error?: string;
  code?: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string> | null;
}
