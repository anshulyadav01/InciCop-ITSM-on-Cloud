import { apiClient } from './client';
import { Role, User } from '../types';

export interface CreateUserPayload {
  fullName: string;
  email: string;
  password: string;
  role: Role;
}

export const userApi = {
  async getMe(): Promise<User> {
    const { data } = await apiClient.get<User>('/api/users/me');
    return data;
  },

  async listEngineers(): Promise<User[]> {
    const { data } = await apiClient.get<User[]>('/api/users/engineers');
    return data;
  },

  async listAllUsers(): Promise<User[]> {
    const { data } = await apiClient.get<User[]>('/api/users');
    return data;
  },

  async createUser(payload: CreateUserPayload): Promise<User> {
    const { data } = await apiClient.post<User>('/api/users', payload);
    return data;
  },

  async updateRole(userId: number, role: Role): Promise<User> {
    const { data } = await apiClient.patch<User>(`/api/users/${userId}/role`, { role });
    return data;
  }
};
