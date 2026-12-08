import { apiClient } from './client';
import { NotificationItem, NotificationListResponse } from '../types';

export const notificationApi = {
  async list(): Promise<NotificationListResponse> {
    const { data } = await apiClient.get<NotificationListResponse>('/api/notifications');
    return data;
  },

  async getUnreadCount(): Promise<number> {
    const { data } = await apiClient.get<{ unreadCount: number }>('/api/notifications/unread-count');
    return data.unreadCount;
  },

  async markAsRead(id: number): Promise<NotificationItem> {
    const { data } = await apiClient.patch<NotificationItem>(`/api/notifications/${id}/read`);
    return data;
  },

  async markAllAsRead(): Promise<{ updatedCount: number }> {
    const { data } = await apiClient.patch<{ updatedCount: number }>('/api/notifications/read-all');
    return data;
  }
};
