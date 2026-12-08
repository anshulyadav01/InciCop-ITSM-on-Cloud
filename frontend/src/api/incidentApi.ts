import { apiClient } from './client';
import {
  Comment,
  Incident,
  IncidentDetail,
  IncidentStats,
  IncidentStatus,
  PagedResponse,
  Priority
} from '../types';

export interface CreateIncidentPayload {
  title: string;
  description: string;
  priority: Priority;
  initialComment: string;
}

export interface ListIncidentsParams {
  scope?: 'mine' | 'unassigned' | 'assigned_to_me' | 'all';
  status?: IncidentStatus | '';
  priority?: Priority | '';
  page?: number;
  size?: number;
}

export const incidentApi = {
  async create(payload: CreateIncidentPayload): Promise<IncidentDetail> {
    const { data } = await apiClient.post<IncidentDetail>('/api/incidents', payload);
    return data;
  },

  async list(params: ListIncidentsParams = {}): Promise<PagedResponse<Incident>> {
    const query: Record<string, string | number> = {
      page: params.page ?? 0,
      size: params.size ?? 25
    };
    if (params.scope) query.scope = params.scope;
    if (params.status) query.status = params.status;
    if (params.priority) query.priority = params.priority;

    const { data } = await apiClient.get<PagedResponse<Incident>>('/api/incidents', {
      params: query
    });
    return data;
  },

  async getStats(): Promise<IncidentStats> {
    const { data } = await apiClient.get<IncidentStats>('/api/incidents/stats');
    return data;
  },

  async getById(id: number): Promise<IncidentDetail> {
    const { data } = await apiClient.get<IncidentDetail>(`/api/incidents/${id}`);
    return data;
  },

  async pickUp(id: number): Promise<IncidentDetail> {
    const { data } = await apiClient.post<IncidentDetail>(`/api/incidents/${id}/pickup`);
    return data;
  },

  async assign(id: number, engineerId: number, engineerName: string): Promise<IncidentDetail> {
    const { data } = await apiClient.post<IncidentDetail>(`/api/incidents/${id}/assign`, {
      engineerId,
      engineerName
    });
    return data;
  },

  async updateStatus(
    id: number,
    status: IncidentStatus,
    comment?: string
  ): Promise<IncidentDetail> {
    const { data } = await apiClient.patch<IncidentDetail>(`/api/incidents/${id}/status`, {
      status,
      comment
    });
    return data;
  },

  async resolve(id: number, resolutionComment: string): Promise<IncidentDetail> {
    const { data } = await apiClient.post<IncidentDetail>(`/api/incidents/${id}/resolve`, {
      resolutionComment
    });
    return data;
  },

  async addComment(id: number, content: string): Promise<Comment> {
    const { data } = await apiClient.post<Comment>(`/api/incidents/${id}/comments`, {
      content
    });
    return data;
  }
};
