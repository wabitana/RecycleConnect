import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute } from './components/auth/ProtectedRoute';
import { LandingPage } from './pages/public/LandingPage';
import { AboutPage } from './pages/public/AboutPage';
import { BrowseMaterialsPage } from './pages/public/BrowseMaterialsPage';
import { MaterialDetailsPage } from './pages/public/MaterialDetailsPage';
import { MarketHubPage } from './pages/public/MarketHubPage';
import { LoginPage } from './pages/public/LoginPage';
import { RegisterPage } from './pages/public/RegisterPage';
import { VerifyEmailPage } from './pages/public/VerifyEmailPage';
import { ContactPage } from './pages/public/ContactPage';
import { ForgotPasswordPage, ResetPasswordPage } from './pages/public/PasswordResetPages';
import { PrivacyPage, TermsPage } from './pages/public/LegalPages';
import { ProfilePage } from './pages/shared/ProfilePage';
import { NotificationsPage } from './pages/shared/NotificationsPage';
import { MessagesPage } from './pages/shared/MessagesPage';
import {
  CompanyOperationsPage,
  ImpactAndRewardsPage,
  ManifestsAndWeighbridgePage,
  SchedulesAndRoutesPage,
  SmartMatchesPage,
  SupportCenterPage,
  WantedBoardDashboardPage,
  WatchlistAndAlertsPage,
} from './pages/ecosystem/CircularWorkspaces';
import { AdminEcosystemPage } from './pages/dashboard/admin/AdminEcosystemPage';
import { OwnerOverviewPage } from './pages/dashboard/owner/OwnerOverviewPage';
import { MyMaterialsPage } from './pages/dashboard/owner/MyMaterialsPage';
import { MaterialFormPage } from './pages/dashboard/owner/MaterialFormPage';
import { IncomingRequestsPage } from './pages/dashboard/owner/IncomingRequestsPage';
import { CollectorOverviewPage } from './pages/dashboard/collector/CollectorOverviewPage';
import { MyRequestsPage } from './pages/dashboard/collector/MyRequestsPage';
import { CollectionHistoryPage } from './pages/dashboard/collector/CollectionHistoryPage';
import { CompanyOverviewPage } from './pages/dashboard/company/CompanyOverviewPage';
import { CompanyProfilePage } from './pages/dashboard/company/CompanyProfilePage';
import { CompanyRequestsPage } from './pages/dashboard/company/CompanyRequestsPage';
import { AdminOverviewPage } from './pages/dashboard/admin/AdminOverviewPage';
import { AdminUsersPage } from './pages/dashboard/admin/AdminUsersPage';
import { AdminCompaniesPage } from './pages/dashboard/admin/AdminCompaniesPage';
import { AdminMaterialsPage } from './pages/dashboard/admin/AdminMaterialsPage';
import {
  AdminAuditLogsPage,
  AdminCategoriesPage,
  AdminReportsPage,
  AdminRequestsPage,
  AdminSettingsPage,
} from './pages/dashboard/admin/AdminOperationsPages';

export const AppRoutes: React.FC = () => (
  <Routes>
    {/* Public Website */}
    <Route path="/" element={<LandingPage />} />
    <Route path="/about" element={<AboutPage />} />
    <Route path="/materials" element={<BrowseMaterialsPage />} />
    <Route path="/materials/:id" element={<MaterialDetailsPage />} />
    <Route path="/market-hub" element={<MarketHubPage />} />
    <Route path="/login" element={<LoginPage />} />
    <Route path="/register" element={<RegisterPage />} />
    <Route path="/verify-email" element={<VerifyEmailPage />} />
    <Route path="/contact" element={<ContactPage />} />
    <Route path="/forgot-password" element={<ForgotPasswordPage />} />
    <Route path="/reset-password" element={<ResetPasswordPage />} />
    <Route path="/privacy" element={<PrivacyPage />} />
    <Route path="/terms" element={<TermsPage />} />

    {/* Shared Authenticated & Ecosystem Workspaces */}
    <Route path="/dashboard/profile" element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} />
    <Route path="/dashboard/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
    <Route path="/dashboard/messages" element={<ProtectedRoute><MessagesPage /></ProtectedRoute>} />
    <Route path="/dashboard/support" element={<ProtectedRoute><SupportCenterPage /></ProtectedRoute>} />
    <Route path="/dashboard/smart-matches" element={<ProtectedRoute><SmartMatchesPage /></ProtectedRoute>} />
    <Route path="/dashboard/watchlist" element={<ProtectedRoute><WatchlistAndAlertsPage /></ProtectedRoute>} />
    <Route path="/dashboard/wanted" element={<ProtectedRoute><WantedBoardDashboardPage /></ProtectedRoute>} />
    <Route path="/dashboard/schedules" element={<ProtectedRoute><SchedulesAndRoutesPage /></ProtectedRoute>} />
    <Route path="/dashboard/manifests" element={<ProtectedRoute><ManifestsAndWeighbridgePage /></ProtectedRoute>} />
    <Route path="/dashboard/impact" element={<ProtectedRoute><ImpactAndRewardsPage /></ProtectedRoute>} />
    <Route path="/dashboard/company/operations" element={<ProtectedRoute allowedRoles={['RECYCLING_COMPANY']}><CompanyOperationsPage /></ProtectedRoute>} />

    {/* Material Owner Dashboard */}
    <Route path="/dashboard/owner" element={<ProtectedRoute allowedRoles={['MATERIAL_OWNER']}><OwnerOverviewPage /></ProtectedRoute>} />
    <Route path="/dashboard/owner/materials" element={<ProtectedRoute allowedRoles={['MATERIAL_OWNER']}><MyMaterialsPage /></ProtectedRoute>} />
    <Route path="/dashboard/owner/materials/new" element={<ProtectedRoute allowedRoles={['MATERIAL_OWNER']}><MaterialFormPage /></ProtectedRoute>} />
    <Route path="/dashboard/owner/materials/:id/edit" element={<ProtectedRoute allowedRoles={['MATERIAL_OWNER']}><MaterialFormPage /></ProtectedRoute>} />
    <Route path="/dashboard/owner/requests" element={<ProtectedRoute allowedRoles={['MATERIAL_OWNER']}><IncomingRequestsPage /></ProtectedRoute>} />

    {/* Individual Collector Dashboard */}
    <Route path="/dashboard/collector" element={<ProtectedRoute allowedRoles={['INDIVIDUAL_COLLECTOR']}><CollectorOverviewPage /></ProtectedRoute>} />
    <Route path="/dashboard/collector/requests" element={<ProtectedRoute allowedRoles={['INDIVIDUAL_COLLECTOR']}><MyRequestsPage /></ProtectedRoute>} />
    <Route path="/dashboard/collector/history" element={<ProtectedRoute allowedRoles={['INDIVIDUAL_COLLECTOR']}><CollectionHistoryPage /></ProtectedRoute>} />

    {/* Recycling Company Dashboard */}
    <Route path="/dashboard/company" element={<ProtectedRoute allowedRoles={['RECYCLING_COMPANY']}><CompanyOverviewPage /></ProtectedRoute>} />
    <Route path="/dashboard/company/profile" element={<ProtectedRoute allowedRoles={['RECYCLING_COMPANY']}><CompanyProfilePage /></ProtectedRoute>} />
    <Route path="/dashboard/company/requests" element={<ProtectedRoute allowedRoles={['RECYCLING_COMPANY']}><CompanyRequestsPage /></ProtectedRoute>} />

    {/* Administrator Dashboard */}
    <Route path="/dashboard/admin" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminOverviewPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/users" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminUsersPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/companies" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminCompaniesPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/materials" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminMaterialsPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/requests" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminRequestsPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/categories" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminCategoriesPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/reports" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminReportsPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/ecosystem" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminEcosystemPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/analytics" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminOverviewPage analyticsFocus /></ProtectedRoute>} />
    <Route path="/dashboard/admin/audit-logs" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminAuditLogsPage /></ProtectedRoute>} />
    <Route path="/dashboard/admin/settings" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminSettingsPage /></ProtectedRoute>} />

    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes>
);

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <AppRoutes />
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
