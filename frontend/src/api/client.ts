import axios, { AxiosError } from 'axios';
import { ApiError } from '../types';

const TOKEN_STORAGE_KEY = 'incicop_access_token';
const USER_STORAGE_KEY = 'incicop_user';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL?.trim() || 'http://localhost:8080';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  },
  timeout: 15000
});

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredAuth(token: string, userJson: string): void {
  localStorage.setItem(TOKEN_STORAGE_KEY, token);
  localStorage.setItem(USER_STORAGE_KEY, userJson);
}

export function clearStoredAuth(): void {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
  localStorage.removeItem(USER_STORAGE_KEY);
}

export function getStoredUserRaw(): string | null {
  return localStorage.getItem(USER_STORAGE_KEY);
}

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';
    const isAuthEndpoint =
      requestUrl.includes('/api/auth/login') || requestUrl.includes('/api/auth/register');

    if (status === 401 && !isAuthEndpoint) {
      clearStoredAuth();
      window.dispatchEvent(new CustomEvent('incicop:auth-expired'));
    }
    return Promise.reject(error);
  }
);

export function extractApiError(err: unknown): ApiError {
  if (axios.isAxiosError<ApiError>(err)) {
    const data = err.response?.data;
    if (data && typeof data.message === 'string') {
      return data;
    }
    if (!err.response) {
      return {
        message: 'Unable to reach the API Gateway. Ensure backend services are running.'
      };
    }
    return {
      status: err.response.status,
      message: err.message || 'Request failed'
    };
  }
  return { message: 'An unexpected error occurred' };
}
