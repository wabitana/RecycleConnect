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
  async verifyTwoFactor(challengeToken: string, code: string): Promise<User> {
    const res = await apiClient.post<ApiResponse<User>>('/auth/verify-2fa', { challengeToken, code });
    setCsrfToken(res.data.data?.csrfToken);
    return res.data.data;
  },
  async verifyEmail(payload: { token?: string; email?: string; code?: string }): Promise<User> {
    const res = await apiClient.post<ApiResponse<User>>('/auth/verify-email', payload);
    return res.data.data;
  },
  async resendVerification(email?: string): Promise<void> {
    await apiClient.post('/auth/resend-verification', email ? { email } : {});
  },
  async toggleTwoFactor(enabled: boolean): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>('/auth/2fa', { enabled });
    return res.data.data;
  },
  async updateEmailPreferences(emailNotificationsEnabled: boolean): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>('/auth/email-preferences', { emailNotificationsEnabled });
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
  async submitContact(payload: {
    name: string;
    email: string;
    phone?: string;
    category: string;
    subject: string;
    message: string;
  }) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/public/contact', payload);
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
  async getUserDirectoryCounts(): Promise<Record<string, number>> {
    const res = await apiClient.get<ApiResponse<Record<string, number>>>('/admin/users/counts');
    return res.data.data;
  },
  async getUserDetails(id: number): Promise<{
    user: User;
    company?: Company | null;
    activitySummary: Record<string, number>;
  }> {
    const res = await apiClient.get<ApiResponse<{
      user: User;
      company?: Company | null;
      activitySummary: Record<string, number>;
    }>>(`/admin/users/${id}`);
    return res.data.data;
  },
  async createUser(payload: Record<string, unknown>): Promise<User> {
    const res = await apiClient.post<ApiResponse<User>>('/admin/users', payload);
    return res.data.data;
  },
  async updateUser(id: number, payload: Record<string, unknown>): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>(`/admin/users/${id}`, payload);
    return res.data.data;
  },
  async deleteUser(id: number): Promise<void> {
    await apiClient.delete(`/admin/users/${id}`);
  },
  async updateUserStatus(id: number, status: string): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>(`/admin/users/${id}/status`, { status });
    return res.data.data;
  },
  async setUserEmailVerified(id: number, verified: boolean): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>(`/admin/users/${id}/verify-email`, { verified });
    return res.data.data;
  },
  async setUserTwoFactor(id: number, enabled: boolean): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>(`/admin/users/${id}/2fa`, { enabled });
    return res.data.data;
  },
  async resetUserPassword(id: number, mode: 'SET_PASSWORD' | 'SEND_RESET_EMAIL', newPassword?: string): Promise<string> {
    const res = await apiClient.put<ApiResponse<unknown>>(`/admin/users/${id}/reset-password`, { mode, newPassword });
    return res.data.message;
  },
  async messageUserByEmail(id: number, subject: string, message: string): Promise<void> {
    await apiClient.post(`/admin/users/${id}/message-email`, { subject, message });
  },
  async bulkUserAction(userIds: number[], action: 'ACTIVATE' | 'SUSPEND' | 'VERIFY_EMAIL' | 'DISABLE_2FA' | 'DELETE') {
    const res = await apiClient.post<ApiResponse<{ processedCount: number; skippedCount: number; notes: string[] }>>('/admin/users/bulk-action', { userIds, action });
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
  async upsertBenchmark(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/admin/benchmarks', payload);
    return res.data.data;
  },
  async getManifests() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/manifests');
    return res.data.data;
  },
  async verifyManifest(requestId: number, status: string, notes?: string) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/admin/manifests/${requestId}/verify`, { status, notes });
    return res.data.data;
  },
  async setMaterialFeatured(materialId: number, featured: boolean) {
    await apiClient.put(`/admin/materials/${materialId}/featured`, { featured });
  },
  async getReviews() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/reviews');
    return res.data.data;
  },
  async deleteReview(id: number) {
    await apiClient.delete(`/admin/reviews/${id}`);
  },
  async getSupportTickets() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/support-tickets');
    return res.data.data;
  },
  async replySupportTicket(id: number, status: string, adminReply: string) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/admin/support-tickets/${id}/reply`, { status, adminReply });
    return res.data.data;
  },
  async getImpactCertificates() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/impact-certificates');
    return res.data.data;
  },
  async getWebhooks() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/webhooks');
    return res.data.data;
  },
  async getSchedules() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/schedules');
    return res.data.data;
  },
  async getContactMessages() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/contact-messages');
    return res.data.data;
  },
  async replyContactMessage(id: number, status: string, adminReply: string) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/admin/contact-messages/${id}/reply`, { status, adminReply });
    return res.data.data;
  },
  async getEmailLogs() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/admin/email-logs');
    return res.data.data;
  },
  async sendTestEmail(payload: { toEmail?: string; subject?: string; message?: string }) {
    const res = await apiClient.post<ApiResponse<{ status: string; recipient: string }>>('/admin/test-email', payload);
    return res.data.data;
  },
};

export const ecosystemApi = {
  async getBenchmarks() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/benchmarks');
    return res.data.data;
  },
  async getWanted(params: Record<string, unknown> = {}) {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/wanted', { params });
    return res.data.data;
  },
  async createWanted(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/wanted', payload);
    return res.data.data;
  },
  async submitWantedOffer(wantedId: number, payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>(`/ecosystem/wanted/${wantedId}/offers`, payload);
    return res.data.data;
  },
  async respondOffer(offerId: number, action: 'accept' | 'decline') {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/offers/${offerId}/${action}`);
    return res.data.data;
  },
  async getLeaderboard() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/leaderboard');
    return res.data.data;
  },
  async getPassport(materialId: number) {
    const res = await apiClient.get<ApiResponse<Record<string, unknown>>>(`/ecosystem/passports/${materialId}`);
    return res.data.data;
  },
  async savePassport(materialId: number, payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>(`/ecosystem/passports/${materialId}`, payload);
    return res.data.data;
  },
  async getWatchlist() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/watchlist');
    return res.data.data;
  },
  async addWatchlist(materialId: number) {
    await apiClient.post(`/ecosystem/watchlist/${materialId}`);
  },
  async removeWatchlist(materialId: number) {
    await apiClient.delete(`/ecosystem/watchlist/${materialId}`);
  },
  async getSavedSearches() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/saved-searches');
    return res.data.data;
  },
  async createSavedSearch(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/saved-searches', payload);
    return res.data.data;
  },
  async deleteSavedSearch(id: number) {
    await apiClient.delete(`/ecosystem/saved-searches/${id}`);
  },
  async getSchedules() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/schedules');
    return res.data.data;
  },
  async createSchedule(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/schedules', payload);
    return res.data.data;
  },
  async updateScheduleStatus(id: number, status: string) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/schedules/${id}/status`, { status });
    return res.data.data;
  },
  async getManifests() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/manifests');
    return res.data.data;
  },
  async signOwnerManifest(requestId: number, notes?: string) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/manifests/${requestId}/owner-sign`, { notes });
    return res.data.data;
  },
  async recordCollectorHandoff(requestId: number, payload: Record<string, unknown>) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/manifests/${requestId}/collector-handoff`, payload);
    return res.data.data;
  },
  async recordWeighbridge(requestId: number, payload: Record<string, unknown>) {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/manifests/${requestId}/weighbridge`, payload);
    return res.data.data;
  },
  async getCounterOffers(requestId: number) {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>(`/ecosystem/requests/${requestId}/counter-offers`);
    return res.data.data;
  },
  async createCounterOffer(requestId: number, payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>(`/ecosystem/requests/${requestId}/counter-offers`, payload);
    return res.data.data;
  },
  async respondCounterOffer(offerId: number, action: 'accept' | 'reject') {
    const res = await apiClient.put<ApiResponse<Record<string, unknown>>>(`/ecosystem/counter-offers/${offerId}/${action}`);
    return res.data.data;
  },
  async getMyImpact() {
    const res = await apiClient.get<ApiResponse<{
      summary: Record<string, unknown>;
      certificates: Array<Record<string, unknown>>;
      ledger: Array<Record<string, unknown>>;
    }>>('/ecosystem/impact');
    return res.data.data;
  },
  async getSmartMatches() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/smart-matches');
    return res.data.data;
  },
  async getUserReviews(userId: number) {
    const res = await apiClient.get<ApiResponse<{ summary: Record<string, unknown>; reviews: Array<Record<string, unknown>> }>>(`/ecosystem/users/${userId}/reviews`);
    return res.data.data;
  },
  async submitReview(payload: { transactionId: number; rating: number; comment: string }) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/reviews', payload);
    return res.data.data;
  },
  async getCompanyBranches() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/company/branches');
    return res.data.data;
  },
  async createCompanyBranch(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/company/branches', payload);
    return res.data.data;
  },
  async getCompanyFleet() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/company/fleet');
    return res.data.data;
  },
  async createCompanyVehicle(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/company/fleet', payload);
    return res.data.data;
  },
  async updateVehicleStatus(id: number, status: string) {
    await apiClient.put(`/ecosystem/company/fleet/${id}/status`, { status });
  },
  async getWebhooks() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/webhooks');
    return res.data.data;
  },
  async createWebhook(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/webhooks', payload);
    return res.data.data;
  },
  async toggleWebhook(id: number) {
    await apiClient.put(`/ecosystem/webhooks/${id}/toggle`);
  },
  async getSupportTickets() {
    const res = await apiClient.get<ApiResponse<Array<Record<string, unknown>>>>('/ecosystem/support-tickets');
    return res.data.data;
  },
  async createSupportTicket(payload: Record<string, unknown>) {
    const res = await apiClient.post<ApiResponse<Record<string, unknown>>>('/ecosystem/support-tickets', payload);
    return res.data.data;
  },
};
