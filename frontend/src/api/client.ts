import axios, { AxiosError } from 'axios';
import type { ApiResponse } from '../types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

let memoryCsrfToken: string | null = null;

export function setCsrfToken(token: string | null | undefined) {
  memoryCsrfToken = token || null;
}

function readCookie(name: string): string | null {
  if (typeof document === 'undefined') return null;
  const match = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
  return match ? decodeURIComponent(match[1]) : null;
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const method = (config.method || 'get').toUpperCase();
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const token = memoryCsrfToken || readCookie('XSRF-TOKEN');
    if (token) {
      config.headers['X-CSRF-Token'] = token;
    }
  }
  return config;
});

export class ApiClientError extends Error {
  status: number;
  fieldErrors?: Record<string, string>;

  constructor(message: string, status = 500, fieldErrors?: Record<string, string>) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function extractApiError(err: unknown): ApiClientError {
  if (err instanceof ApiClientError) return err;
  if (axios.isAxiosError(err)) {
    const axiosErr = err as AxiosError<ApiResponse<unknown>>;
    const status = axiosErr.response?.status || 500;
    const payload = axiosErr.response?.data;
    const message = payload?.message || axiosErr.message || 'Network request failed';
    return new ApiClientError(message, status, payload?.errors);
  }
  return new ApiClientError(err instanceof Error ? err.message : 'Unexpected error');
}

export function resolveFileUrl(path?: string): string {
  if (!path) return '';
  if (path.startsWith('http://') || path.startsWith('https://')) return path;
  if (API_BASE_URL.startsWith('http')) {
    const origin = API_BASE_URL.replace(/\/api\/?$/, '');
    return origin + path;
  }
  return path;
}
