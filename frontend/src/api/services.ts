import { apiClient, setCsrfToken } from './client';
import type {
  AdminDashboard,
  ApiResponse,
  AuditLogItem,
  Company,
  CompanyDocument,
  Conversation,
  Material,
  MaterialCategory,
  MaterialImage,
  MaterialRequest,
  MessageItem,
  NotificationItem,
  PagedResponse,
  ReportItem,
  TransactionRecord,
  User,
} from '../types';

export const authApi = {
  async me(): Promise<User> {
    const res = await apiClient.get<ApiResponse<User>>('/auth/me');
    setCsrfToken(res.data.data?.csrfToken);
    return res.data.data;
  },
  async login(email: string, password: string): Promise<User> {
    const res = await apiClient.post<ApiResponse<User>>('/auth/login', { email, password });
    setCsrfToken(res.data.data?.csrfToken);
    return res.data.data;
  },
  async register(payload: Record<string, unknown>): Promise<User> {
    const res = await apiClient.post<ApiResponse<User>>('/auth/register', payload);
    setCsrfToken(res.data.data?.csrfToken);
    return res.data.data;
  },
  async logout(): Promise<void> {
    await apiClient.post('/auth/logout');
    setCsrfToken(null);
  },
  async forgotPassword(email: string): Promise<{ sent: boolean; devResetToken?: string }> {
    const res = await apiClient.post<ApiResponse<{ sent: boolean; devResetToken?: string }>>('/auth/forgot-password', { email });
    return res.data.data;
  },
  async resetPassword(token: string, newPassword: string): Promise<void> {
    await apiClient.post('/auth/reset-password', { token, newPassword });
  },
  async updateProfile(payload: Record<string, unknown>): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>('/users/me', payload);
    return res.data.data;
  },
};

export const publicApi = {
  async getStats(): Promise<{
    availableMaterials: number;
    verifiedCompanies: number;
    completedCollections: number;
    totalRecycledQuantity: number;
  }> {
    const res = await apiClient.get<ApiResponse<{
      availableMaterials: number;
      verifiedCompanies: number;
      completedCollections: number;
      totalRecycledQuantity: number;
    }>>('/public/stats');
    return res.data.data;
  },
  async getAnnouncements() {
    const res = await apiClient.get<ApiResponse<Array<{ id: number; title: string; content: string; createdAt: string }>>>('/public/announcements');
    return res.data.data;
  },
};

export const materialApi = {
  async getCategories(activeOnly = true): Promise<MaterialCategory[]> {
    const res = await apiClient.get<ApiResponse<MaterialCategory[]>>('/materials/categories', {
      params: { activeOnly },
    });
    return res.data.data;
  },
  async search(params: Record<string, unknown>): Promise<PagedResponse<Material>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Material>>>('/materials', { params });
    return res.data.data;
  },
  async getById(id: number): Promise<Material> {
    const res = await apiClient.get<ApiResponse<Material>>(`/materials/${id}`);
    return res.data.data;
  },
  async getMyListings(page = 1, pageSize = 12): Promise<PagedResponse<Material>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Material>>>('/materials/my-listings', {
      params: { page, pageSize },
    });
    return res.data.data;
  },
  async create(payload: Record<string, unknown>): Promise<Material> {
    const res = await apiClient.post<ApiResponse<Material>>('/materials', payload);
    return res.data.data;
  },
  async update(id: number, payload: Record<string, unknown>): Promise<Material> {
    const res = await apiClient.put<ApiResponse<Material>>(`/materials/${id}`, payload);
    return res.data.data;
  },
  async remove(id: number): Promise<void> {
    await apiClient.delete(`/materials/${id}`);
  },
  async uploadImages(materialId: number, files: File[]): Promise<MaterialImage[]> {
    const formData = new FormData();
    files.forEach((file) => formData.append('images', file));
    const res = await apiClient.post<ApiResponse<MaterialImage[]>>(`/materials/${materialId}/images`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data.data;
  },
  async deleteImage(materialId: number, imageId: number): Promise<void> {
    await apiClient.delete(`/materials/${materialId}/images/${imageId}`);
  },
};

export const requestApi = {
  async create(payload: Record<string, unknown>): Promise<MaterialRequest> {
    const res = await apiClient.post<ApiResponse<MaterialRequest>>('/requests', payload);
    return res.data.data;
  },
  async getMyRequests(params: { status?: string; page?: number; pageSize?: number } = {}): Promise<PagedResponse<MaterialRequest>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<MaterialRequest>>>('/requests/my-requests', { params });
    return res.data.data;
  },
  async getIncoming(params: { status?: string; page?: number; pageSize?: number } = {}): Promise<PagedResponse<MaterialRequest>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<MaterialRequest>>>('/requests/incoming', { params });
    return res.data.data;
  },
  async getTransactions(): Promise<TransactionRecord[]> {
    const res = await apiClient.get<ApiResponse<TransactionRecord[]>>('/requests/transactions');
    return res.data.data;
  },
  async transition(id: number, action: 'accept' | 'reject' | 'ready' | 'complete' | 'cancel', notes?: string): Promise<MaterialRequest> {
    const res = await apiClient.put<ApiResponse<MaterialRequest>>(`/requests/${id}/${action}`, { notes });
    return res.data.data;
  },
};

export const companyApi = {
  async getMe(): Promise<Company> {
    const res = await apiClient.get<ApiResponse<Company>>('/companies/me');
    return res.data.data;
  },
  async updateMe(payload: Record<string, unknown>): Promise<Company> {
    const res = await apiClient.put<ApiResponse<Company>>('/companies/me', payload);
    return res.data.data;
  },
  async uploadDocument(documentType: string, file: File): Promise<CompanyDocument> {
    const formData = new FormData();
    formData.append('documentType', documentType);
    formData.append('file', file);
    const res = await apiClient.post<ApiResponse<CompanyDocument>>('/companies/documents', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data.data;
  },
};

export const notificationApi = {
  async list(limit = 30): Promise<{ items: NotificationItem[]; unreadCount: number }> {
    const res = await apiClient.get<ApiResponse<{ items: NotificationItem[]; unreadCount: number }>>('/notifications', {
      params: { limit },
    });
    return res.data.data;
  },
  async markRead(id: number): Promise<void> {
    await apiClient.put(`/notifications/${id}/read`);
  },
  async markAllRead(): Promise<void> {
    await apiClient.put('/notifications/read-all');
  },
};

export const messageApi = {
  async listConversations(): Promise<Conversation[]> {
    const res = await apiClient.get<ApiResponse<Conversation[]>>('/conversations');
    return res.data.data;
  },
  async getMessages(conversationId: number): Promise<MessageItem[]> {
    const res = await apiClient.get<ApiResponse<MessageItem[]>>(`/conversations/${conversationId}/messages`);
    return res.data.data;
  },
  async sendMessage(conversationId: number, body: string): Promise<MessageItem> {
    const res = await apiClient.post<ApiResponse<MessageItem>>(`/conversations/${conversationId}/messages`, { body });
    return res.data.data;
  },
};

export const reportApi = {
  async submit(payload: { targetType: string; targetId: number; reason: string; details: string }) {
    const res = await apiClient.post<ApiResponse<ReportItem>>('/reports', payload);
    return res.data.data;
  },
};

export const adminApi = {
  async getDashboard(): Promise<AdminDashboard> {
    const res = await apiClient.get<ApiResponse<AdminDashboard>>('/admin/dashboard');
    return res.data.data;
  },
  async getUsers(params: Record<string, unknown>): Promise<PagedResponse<User>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<User>>>('/admin/users', { params });
    return res.data.data;
  },
  async updateUserStatus(id: number, status: string): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>(`/admin/users/${id}/status`, { status });
    return res.data.data;
  },
  async getCompanies(params: Record<string, unknown>): Promise<PagedResponse<Company>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Company>>>('/admin/companies', { params });
    return res.data.data;
  },
  async reviewCompany(id: number, status: string, reason?: string): Promise<Company> {
    const res = await apiClient.put<ApiResponse<Company>>(`/admin/companies/${id}/review`, { status, reason });
    return res.data.data;
  },
  async getMaterials(params: Record<string, unknown>): Promise<PagedResponse<Material>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Material>>>('/admin/materials', { params });
    return res.data.data;
  },
  async moderateMaterial(id: number, status: string): Promise<Material> {
    const res = await apiClient.put<ApiResponse<Material>>(`/admin/materials/${id}/moderate`, { status });
    return res.data.data;
  },
  async getRequests(params: Record<string, unknown>): Promise<PagedResponse<MaterialRequest>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<MaterialRequest>>>('/admin/requests', { params });
    return res.data.data;
  },
  async createCategory(payload: { name: string; description?: string; iconName?: string }): Promise<MaterialCategory> {
    const res = await apiClient.post<ApiResponse<MaterialCategory>>('/admin/categories', payload);
    return res.data.data;
  },
  async updateCategory(id: number, payload: { name: string; description?: string; iconName?: string; active?: boolean }): Promise<MaterialCategory> {
    const res = await apiClient.put<ApiResponse<MaterialCategory>>(`/admin/categories/${id}`, payload);
    return res.data.data;
  },
  async getReports(params: Record<string, unknown>): Promise<PagedResponse<ReportItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<ReportItem>>>('/admin/reports', { params });
    return res.data.data;
  },
  async resolveReport(id: number, status: string, resolutionNotes?: string): Promise<ReportItem> {
    const res = await apiClient.put<ApiResponse<ReportItem>>(`/admin/reports/${id}/resolve`, { status, resolutionNotes });
    return res.data.data;
  },
  async getAuditLogs(params: Record<string, unknown>): Promise<PagedResponse<AuditLogItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<AuditLogItem>>>('/admin/audit-logs', { params });
    return res.data.data;
  },
  async getSettings(): Promise<Record<string, string>> {
    const res = await apiClient.get<ApiResponse<Record<string, string>>>('/admin/settings');
    return res.data.data;
  },
  async updateSettings(settings: Record<string, string>): Promise<Record<string, string>> {
    const res = await apiClient.put<ApiResponse<Record<string, string>>>('/admin/settings', settings);
    return res.data.data;
  },
  async createAnnouncement(payload: { title: string; content: string; audience: string }) {
    const res = await apiClient.post<ApiResponse<unknown>>('/admin/announcements', payload);
    return res.data.data;
  },
};
