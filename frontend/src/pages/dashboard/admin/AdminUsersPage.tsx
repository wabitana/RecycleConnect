import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Download,
  Edit,
  Eye,
  KeyRound,
  Mail,
  MailCheck,
  Shield,
  ShieldAlert,
  ShieldCheck,
  Trash2,
  UserCheck,
  UserPlus,
  Users,
  UserX,
  X,
} from 'lucide-react';
import { adminApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useAuth } from '../../../context/AuthContext';
import { useToast } from '../../../context/ToastContext';
import { downloadCsv } from '../../../utils/exportCsv';
import type { Company, PagedResponse, User } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import {
  ConfirmDialog,
  EmptyState,
  LoadingSpinner,
  Modal,
  Pagination,
  StatCard,
  StatusBadge,
} from '../../../components/common/UI';

const EMPTY_FORM = {
  fullName: '',
  email: '',
  password: '',
  role: 'MATERIAL_OWNER',
  accountStatus: 'ACTIVE',
  phone: '',
  city: 'Addis Ababa',
  region: '',
  country: 'Ethiopia',
  address: '',
  bio: '',
  emailVerified: true,
  twoFactorEnabled: false,
  emailNotificationsEnabled: true,
  sendWelcomeEmail: true,
  companyName: '',
  registrationNumber: '',
  businessAddress: '',
};

export const AdminUsersPage: React.FC = () => {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();

  const [data, setData] = useState<PagedResponse<User> | null>(null);
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [loading, setLoading] = useState(true);

  // Filters & sorting
  const [search, setSearch] = useState('');
  const [role, setRole] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [emailVerifiedFilter, setEmailVerifiedFilter] = useState('');
  const [sortBy, setSortBy] = useState('newest');
  const [page, setPage] = useState(1);

  // Selection for bulk operations
  const [selectedIds, setSelectedIds] = useState<number[]>([]);
  const [bulkDeleteConfirm, setBulkDeleteConfirm] = useState(false);

  // Create / Edit User modal
  const [formOpen, setFormOpen] = useState(false);
  const [editingUser, setEditingUser] = useState<User | null>(null);
  const [formState, setFormState] = useState({ ...EMPTY_FORM });
  const [savingForm, setSavingForm] = useState(false);

  // User Detail Inspector modal
  const [inspectTarget, setInspectTarget] = useState<User | null>(null);
  const [inspectDetails, setInspectDetails] = useState<{
    user: User;
    company?: Company | null;
    activitySummary: Record<string, number>;
  } | null>(null);
  const [loadingInspect, setLoadingInspect] = useState(false);

  // Security & Direct Messaging modal
  const [securityTarget, setSecurityTarget] = useState<User | null>(null);
  const [securityTab, setSecurityTab] = useState<'password' | 'message'>('password');
  const [resetMode, setResetMode] = useState<'SEND_RESET_EMAIL' | 'SET_PASSWORD'>('SEND_RESET_EMAIL');
  const [newPassword, setNewPassword] = useState('');
  const [directSubject, setDirectSubject] = useState('');
  const [directMessage, setDirectMessage] = useState('');
  const [busySecurity, setBusySecurity] = useState(false);

  // Delete dialog
  const [deleteTarget, setDeleteTarget] = useState<User | null>(null);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const [res, dirCounts] = await Promise.all([
        adminApi.getUsers({
          search: search.trim() || undefined,
          role: role || undefined,
          status: statusFilter || undefined,
          emailVerified: emailVerifiedFilter || undefined,
          sortBy,
          page: targetPage,
          pageSize: 15,
        }),
        adminApi.getUserDirectoryCounts().catch(() => ({})),
      ]);
      setData(res);
      setCounts(dirCounts);
      setSelectedIds([]);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(page);
  }, [page, role, statusFilter, emailVerifiedFilter, sortBy]);

  const resetFilters = () => {
    setSearch('');
    setRole('');
    setStatusFilter('');
    setEmailVerifiedFilter('');
    setSortBy('newest');
    setPage(1);
    setTimeout(() => load(1), 0);
  };

  const openCreateModal = () => {
    setEditingUser(null);
    setFormState({ ...EMPTY_FORM });
    setFormOpen(true);
  };

  const openEditModal = (u: User) => {
    setEditingUser(u);
    setFormState({
      ...EMPTY_FORM,
      fullName: u.fullName || '',
      email: u.email || '',
      password: '',
      role: u.role,
      accountStatus: u.accountStatus,
      phone: u.phone || '',
      city: u.city || '',
      region: u.region || '',
      country: u.country || 'Ethiopia',
      address: u.address || '',
      bio: u.bio || '',
      emailVerified: Boolean(u.emailVerified),
      twoFactorEnabled: Boolean(u.twoFactorEnabled),
      emailNotificationsEnabled: u.emailNotificationsEnabled !== false,
    });
    setFormOpen(true);
  };

  const handleSaveUser = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingForm(true);
    try {
      if (editingUser) {
        await adminApi.updateUser(editingUser.id, formState);
        showToast('User account updated', 'success');
      } else {
        await adminApi.createUser(formState);
        showToast('User account provisioned successfully', 'success');
      }
      setFormOpen(false);
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSavingForm(false);
    }
  };

  const openInspector = async (u: User) => {
    setInspectTarget(u);
    setLoadingInspect(true);
    setInspectDetails(null);
    try {
      const details = await adminApi.getUserDetails(u.id);
      setInspectDetails(details);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
      setInspectTarget(null);
    } finally {
      setLoadingInspect(false);
    }
  };

  const openSecurityModal = (u: User, initialTab: 'password' | 'message' = 'password') => {
    setSecurityTarget(u);
    setSecurityTab(initialTab);
    setResetMode('SEND_RESET_EMAIL');
    setNewPassword('');
    setDirectSubject('');
    setDirectMessage('');
  };

  const handlePasswordReset = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!securityTarget) return;
    setBusySecurity(true);
    try {
      const msg = await adminApi.resetUserPassword(
        securityTarget.id,
        resetMode,
        resetMode === 'SET_PASSWORD' ? newPassword : undefined
      );
      showToast(msg, 'success');
      setSecurityTarget(null);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setBusySecurity(false);
    }
  };

  const handleDirectEmail = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!securityTarget) return;
    setBusySecurity(true);
    try {
      await adminApi.messageUserByEmail(securityTarget.id, directSubject, directMessage);
      showToast(`Email & notification sent to ${securityTarget.email}`, 'success');
      setSecurityTarget(null);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setBusySecurity(false);
    }
  };

  const toggleStatus = async (u: User) => {
    const next = u.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminApi.updateUserStatus(u.id, next);
      showToast(`Account ${next.toLowerCase()}`, 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const toggleEmailVerified = async (u: User) => {
    try {
      await adminApi.setUserEmailVerified(u.id, !u.emailVerified);
      showToast(u.emailVerified ? 'Marked email unverified' : 'Marked email verified', 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const toggleTwoFactor = async (u: User) => {
    try {
      await adminApi.setUserTwoFactor(u.id, !u.twoFactorEnabled);
      showToast(u.twoFactorEnabled ? 'Email 2FA disabled for user' : 'Email 2FA enabled for user', 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleDeleteUser = async () => {
    if (!deleteTarget) return;
    try {
      await adminApi.deleteUser(deleteTarget.id);
      showToast(`Deleted user ${deleteTarget.email}`, 'success');
      setDeleteTarget(null);
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleBulkAction = async (action: 'ACTIVATE' | 'SUSPEND' | 'VERIFY_EMAIL' | 'DISABLE_2FA' | 'DELETE') => {
    if (selectedIds.length === 0) return;
    try {
      const res = await adminApi.bulkUserAction(selectedIds, action);
      showToast(
        `Bulk ${action.toLowerCase()}: ${res.processedCount} updated` +
          (res.skippedCount > 0 ? `, ${res.skippedCount} skipped` : ''),
        res.processedCount > 0 ? 'success' : 'error'
      );
      setBulkDeleteConfirm(false);
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const selectableOnPage = (data?.items || []).filter((u) => u.id !== currentUser?.id);
  const allSelected = selectableOnPage.length > 0 && selectableOnPage.every((u) => selectedIds.includes(u.id));

  const toggleSelectAll = () => {
    if (allSelected) {
      setSelectedIds([]);
    } else {
      setSelectedIds(selectableOnPage.map((u) => u.id));
    }
  };

  const toggleSelectRow = (id: number) => {
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const exportCsv = () => {
    if (!data?.items.length) return;
    downloadCsv(
      'users-directory.csv',
      data.items.map((u) => ({
        id: u.id,
        fullName: u.fullName,
        email: u.email,
        role: u.role,
        phone: u.phone || '',
        city: u.city || '',
        region: u.region || '',
        country: u.country || '',
        status: u.accountStatus,
        emailVerified: u.emailVerified,
        twoFactorEnabled: Boolean(u.twoFactorEnabled),
        lastLoginAt: u.lastLoginAt || '',
        createdAt: u.createdAt || '',
      }))
    );
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        {/* Header */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">User Management</h1>
            <p className="text-sm text-slate-500">
              Full user CRUD, role &amp; status controls, email verification, 2FA recovery, bulk operations, and direct outreach.
            </p>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            {data && data.items.length > 0 && (
              <button type="button" onClick={exportCsv} className="btn-secondary text-xs whitespace-nowrap">
                <Download className="h-4 w-4" /> Export CSV
              </button>
            )}
            <button type="button" onClick={openCreateModal} className="btn-primary text-xs whitespace-nowrap">
              <UserPlus className="h-4 w-4" /> Create User
            </button>
          </div>
        </div>

        {/* Summary KPI Strip */}
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
          <StatCard title="Total Users" value={counts.totalUsers ?? data?.totalItems ?? 0} icon={<Users className="h-4 w-4" />} />
          <StatCard title="Active" value={counts.activeUsers ?? 0} icon={<UserCheck className="h-4 w-4" />} />
          <StatCard title="Suspended" value={counts.suspendedUsers ?? 0} icon={<UserX className="h-4 w-4" />} />
          <StatCard title="Email Verified" value={counts.verifiedEmails ?? 0} icon={<MailCheck className="h-4 w-4" />} />
          <StatCard title="2FA Protected" value={counts.twoFactorUsers ?? 0} icon={<ShieldCheck className="h-4 w-4" />} />
        </div>

        {/* Rich Multi-Filter Toolbar */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            setPage(1);
            load(1);
          }}
          className="card p-3.5"
        >
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-2.5 items-center">
            <input
              type="text"
              placeholder="Search name, email, phone, or city..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="input-field lg:col-span-3"
            />
            <select
              aria-label="Filter by role"
              value={role}
              onChange={(e) => {
                setRole(e.target.value);
                setPage(1);
              }}
              className="input-field lg:col-span-2"
            >
              <option value="">All Roles</option>
              <option value="MATERIAL_OWNER">Material Owner</option>
              <option value="INDIVIDUAL_COLLECTOR">Individual Collector</option>
              <option value="RECYCLING_COMPANY">Recycling Company</option>
              <option value="ADMIN">Administrator</option>
            </select>
            <select
              aria-label="Filter by status"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(1);
              }}
              className="input-field lg:col-span-2"
            >
              <option value="">All Statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="SUSPENDED">Suspended</option>
              <option value="PENDING">Pending</option>
            </select>
            <select
              aria-label="Filter by email verification"
              value={emailVerifiedFilter}
              onChange={(e) => {
                setEmailVerifiedFilter(e.target.value);
                setPage(1);
              }}
              className="input-field lg:col-span-2"
            >
              <option value="">All Verification</option>
              <option value="true">Email Verified</option>
              <option value="false">Unverified</option>
            </select>
            <div className="lg:col-span-3 flex items-center gap-2">
              <select
                aria-label="Sort users"
                value={sortBy}
                onChange={(e) => {
                  setSortBy(e.target.value);
                  setPage(1);
                }}
                className="input-field flex-1 min-w-[115px]"
              >
                <option value="newest">Newest First</option>
                <option value="oldest">Oldest First</option>
                <option value="name_asc">Name (A-Z)</option>
                <option value="last_login">Recent Login</option>
              </select>
              <button type="submit" className="btn-primary px-3.5 py-2.5 text-xs whitespace-nowrap">
                Search
              </button>
              <button type="button" onClick={resetFilters} className="btn-secondary px-2.5 py-2.5" title="Reset filters">
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>
        </form>

        {/* Bulk Action Bar */}
        {selectedIds.length > 0 && (
          <div className="rounded-xl border border-forest-200 bg-forest-50 px-4 py-3 flex flex-wrap items-center justify-between gap-3">
            <span className="text-xs font-bold text-forest-900">
              {selectedIds.length} user{selectedIds.length > 1 ? 's' : ''} selected
            </span>
            <div className="flex flex-wrap items-center gap-2">
              <button type="button" onClick={() => handleBulkAction('ACTIVATE')} className="btn-primary px-3 py-1.5 text-xs">
                Activate Selected
              </button>
              <button type="button" onClick={() => handleBulkAction('SUSPEND')} className="btn-secondary px-3 py-1.5 text-xs text-amber-800 border-amber-300">
                Suspend Selected
              </button>
              <button type="button" onClick={() => handleBulkAction('VERIFY_EMAIL')} className="btn-secondary px-3 py-1.5 text-xs">
                Mark Email Verified
              </button>
              <button type="button" onClick={() => handleBulkAction('DISABLE_2FA')} className="btn-secondary px-3 py-1.5 text-xs">
                Reset 2FA
              </button>
              <button type="button" onClick={() => setBulkDeleteConfirm(true)} className="btn-danger px-3 py-1.5 text-xs">
                Delete Selected
              </button>
              <button type="button" onClick={() => setSelectedIds([])} className="text-xs font-semibold text-slate-600 hover:text-slate-900 px-2">
                Clear
              </button>
            </div>
          </div>
        )}

        {/* Directory Table */}
        {loading || !data ? (
          <LoadingSpinner />
        ) : data.items.length === 0 ? (
          <EmptyState
            title="No users match your filters"
            description="Try clearing search keywords or switching role/status filters."
            action={<button type="button" onClick={resetFilters} className="btn-secondary">Reset Filters</button>}
          />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[960px] text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-3.5 py-3 w-10">
                      <input
                        type="checkbox"
                        checked={allSelected}
                        onChange={toggleSelectAll}
                        aria-label="Select all users on page"
                        className="rounded border-slate-300 text-forest-700 focus:ring-forest-600"
                      />
                    </th>
                    <th className="px-3.5 py-3">User</th>
                    <th className="px-3.5 py-3">Role</th>
                    <th className="px-3.5 py-3">Location</th>
                    <th className="px-3.5 py-3">Security &amp; Email</th>
                    <th className="px-3.5 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((u) => {
                    const isSelf = u.id === currentUser?.id;
                    const checked = selectedIds.includes(u.id);
                    return (
                      <tr key={u.id} className="hover:bg-slate-50/70 transition-colors">
                        <td className="px-3.5 py-3">
                          <input
                            type="checkbox"
                            disabled={isSelf}
                            checked={checked}
                            onChange={() => toggleSelectRow(u.id)}
                            aria-label={`Select ${u.fullName}`}
                            className="rounded border-slate-300 text-forest-700 focus:ring-forest-600 disabled:opacity-40"
                          />
                        </td>
                        <td className="px-3.5 py-3">
                          <div className="font-semibold text-slate-900 flex items-center gap-1.5 whitespace-nowrap">
                            {u.fullName}
                            {isSelf && (
                              <span className="rounded bg-forest-50 border border-forest-200 px-1.5 py-0.5 text-[10px] font-bold text-forest-700">YOU</span>
                            )}
                          </div>
                          <div className="text-xs text-slate-500">{u.email}</div>
                          {u.phone && <div className="text-[11px] text-slate-400">{u.phone}</div>}
                        </td>
                        <td className="px-3.5 py-3 whitespace-nowrap">
                          <span className="inline-block rounded-md bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-700">
                            {u.role.replace(/_/g, ' ')}
                          </span>
                          {u.companyName && (
                            <div className="mt-1 text-[11px] font-medium text-forest-700 truncate max-w-[160px]">
                              {u.companyName}
                            </div>
                          )}
                        </td>
                        <td className="px-3.5 py-3 text-xs text-slate-600 whitespace-nowrap">
                          <div className="font-medium text-slate-700">{u.city || '—'}</div>
                          {u.region && <div className="text-[11px] text-slate-400">{u.region}</div>}
                        </td>
                        <td className="px-3.5 py-3 whitespace-nowrap">
                          <div className="flex flex-col items-start gap-1 text-[11px]">
                            <button
                              type="button"
                              onClick={() => toggleEmailVerified(u)}
                              title="Click to toggle email verification"
                              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-semibold border transition-colors ${
                                u.emailVerified
                                  ? 'bg-emerald-50 text-emerald-800 border-emerald-200 hover:bg-emerald-100'
                                  : 'bg-amber-50 text-amber-800 border-amber-200 hover:bg-amber-100'
                              }`}
                            >
                              {u.emailVerified ? <CheckCircle2 className="h-3 w-3" /> : <ShieldAlert className="h-3 w-3" />}
                              {u.emailVerified ? 'Verified' : 'Unverified'}
                            </button>
                            <button
                              type="button"
                              onClick={() => toggleTwoFactor(u)}
                              title="Click to toggle Email 2FA"
                              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-semibold border transition-colors ${
                                u.twoFactorEnabled
                                  ? 'bg-forest-50 text-forest-800 border-forest-200 hover:bg-forest-100'
                                  : 'bg-slate-50 text-slate-500 border-slate-200 hover:bg-slate-100'
                              }`}
                            >
                              <Shield className="h-3 w-3" />
                              {u.twoFactorEnabled ? '2FA ON' : '2FA OFF'}
                            </button>
                          </div>
                        </td>
                        <td className="px-3.5 py-3 whitespace-nowrap">
                          <StatusBadge status={u.accountStatus} />
                          <div className="mt-1 text-[11px] text-slate-400">
                            {u.lastLoginAt ? `Login: ${new Date(u.lastLoginAt).toLocaleDateString()}` : 'Never logged in'}
                          </div>
                        </td>
                        <td className="px-4 py-3 text-right whitespace-nowrap">
                          <div className="inline-flex items-center justify-end gap-2">
                            {/* Segmented Quick-Action Bar */}
                            <div className="inline-flex items-center rounded-xl border border-slate-200 bg-white p-0.5 shadow-sm divide-x divide-slate-100">
                              <button
                                type="button"
                                onClick={() => openInspector(u)}
                                className="rounded-l-lg p-1.5 text-slate-600 transition-colors hover:bg-forest-50 hover:text-forest-700"
                                title="Inspect user profile & activity"
                                aria-label={`Inspect ${u.fullName}`}
                              >
                                <Eye className="h-4 w-4" />
                              </button>
                              <button
                                type="button"
                                onClick={() => openEditModal(u)}
                                className="p-1.5 text-slate-600 transition-colors hover:bg-emerald-50 hover:text-emerald-700"
                                title="Edit user details & role"
                                aria-label={`Edit ${u.fullName}`}
                              >
                                <Edit className="h-4 w-4" />
                              </button>
                              <button
                                type="button"
                                onClick={() => openSecurityModal(u, 'password')}
                                className="p-1.5 text-slate-600 transition-colors hover:bg-amber-50 hover:text-amber-700"
                                title="Recover / reset password"
                                aria-label={`Security ${u.fullName}`}
                              >
                                <KeyRound className="h-4 w-4" />
                              </button>
                              <button
                                type="button"
                                onClick={() => openSecurityModal(u, 'message')}
                                className="rounded-r-lg p-1.5 text-slate-600 transition-colors hover:bg-sky-50 hover:text-sky-700"
                                title="Send direct email"
                                aria-label={`Email ${u.fullName}`}
                              >
                                <Mail className="h-4 w-4" />
                              </button>
                            </div>

                            {!isSelf && (
                              <div className="inline-flex items-center gap-1.5">
                                <button
                                  type="button"
                                  onClick={() => toggleStatus(u)}
                                  className={
                                    u.accountStatus === 'ACTIVE'
                                      ? 'rounded-xl border border-amber-200 bg-amber-50/80 px-2.5 py-1.5 text-xs font-semibold text-amber-800 transition-colors hover:bg-amber-600 hover:text-white hover:border-amber-600'
                                      : 'rounded-xl border border-emerald-200 bg-emerald-50/80 px-2.5 py-1.5 text-xs font-semibold text-emerald-800 transition-colors hover:bg-emerald-600 hover:text-white hover:border-emerald-600'
                                  }
                                >
                                  {u.accountStatus === 'ACTIVE' ? 'Suspend' : 'Activate'}
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setDeleteTarget(u)}
                                  className="rounded-xl border border-rose-200 bg-rose-50/70 p-1.5 text-rose-600 transition-colors hover:bg-rose-600 hover:text-white hover:border-rose-600"
                                  title="Delete user permanently"
                                  aria-label={`Delete ${u.fullName}`}
                                >
                                  <Trash2 className="h-4 w-4" />
                                </button>
                              </div>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            <div className="p-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100">
              <span className="text-xs text-slate-500">
                Showing page {data.page} of {data.totalPages} ({data.totalItems} matching users)
              </span>
              <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
            </div>
          </div>
        )}
      </div>

      {/* Create / Edit User Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingUser ? `Edit User: ${editingUser.fullName}` : 'Create New User Account'}
        size="full"
      >
        <form onSubmit={handleSaveUser} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
              <input
                type="text"
                required
                value={formState.fullName}
                onChange={(e) => setFormState({ ...formState, fullName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Email Address</label>
              <input
                type="email"
                required
                value={formState.email}
                onChange={(e) => setFormState({ ...formState, email: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Role</label>
              <select
                value={formState.role}
                onChange={(e) => setFormState({ ...formState, role: e.target.value })}
                className="input-field"
              >
                <option value="MATERIAL_OWNER">Material Owner</option>
                <option value="INDIVIDUAL_COLLECTOR">Individual Collector</option>
                <option value="RECYCLING_COMPANY">Recycling Company</option>
                <option value="ADMIN">Administrator</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Account Status</label>
              <select
                value={formState.accountStatus}
                onChange={(e) => setFormState({ ...formState, accountStatus: e.target.value })}
                className="input-field"
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="SUSPENDED">SUSPENDED</option>
                <option value="PENDING">PENDING</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
              <input
                type="text"
                value={formState.phone}
                onChange={(e) => setFormState({ ...formState, phone: e.target.value })}
                className="input-field"
                placeholder="+251 9..."
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
              <input
                type="text"
                required
                value={formState.city}
                onChange={(e) => setFormState({ ...formState, city: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Region</label>
              <input
                type="text"
                value={formState.region}
                onChange={(e) => setFormState({ ...formState, region: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Country</label>
              <input
                type="text"
                value={formState.country}
                onChange={(e) => setFormState({ ...formState, country: e.target.value })}
                className="input-field"
              />
            </div>
          </div>

          {!editingUser && (
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Initial Password (optional — leave blank to auto-generate &amp; email)
              </label>
              <input
                type="password"
                value={formState.password}
                onChange={(e) => setFormState({ ...formState, password: e.target.value })}
                className="input-field"
                placeholder="Min 8 chars with letter & number"
              />
            </div>
          )}

          {!editingUser && formState.role === 'RECYCLING_COMPANY' && (
            <div className="rounded-xl border border-forest-200 bg-forest-50/40 p-3 space-y-3">
              <p className="text-xs font-bold text-forest-900">Recycling Company Details</p>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <input
                  type="text"
                  required
                  placeholder="Company Name"
                  value={formState.companyName}
                  onChange={(e) => setFormState({ ...formState, companyName: e.target.value })}
                  className="input-field"
                />
                <input
                  type="text"
                  required
                  placeholder="Registration / TIN Number"
                  value={formState.registrationNumber}
                  onChange={(e) => setFormState({ ...formState, registrationNumber: e.target.value })}
                  className="input-field"
                />
                <input
                  type="text"
                  required
                  placeholder="Business Address"
                  value={formState.businessAddress}
                  onChange={(e) => setFormState({ ...formState, businessAddress: e.target.value })}
                  className="input-field sm:col-span-2"
                />
              </div>
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Street Address</label>
            <input
              type="text"
              value={formState.address}
              onChange={(e) => setFormState({ ...formState, address: e.target.value })}
              className="input-field"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 text-xs pt-1">
            <label className="flex items-center gap-2 rounded-lg border border-slate-200 p-2.5 cursor-pointer">
              <input
                type="checkbox"
                checked={formState.emailVerified}
                onChange={(e) => setFormState({ ...formState, emailVerified: e.target.checked })}
              />
              <span>Email Verified</span>
            </label>
            <label className="flex items-center gap-2 rounded-lg border border-slate-200 p-2.5 cursor-pointer">
              <input
                type="checkbox"
                checked={formState.twoFactorEnabled}
                onChange={(e) => setFormState({ ...formState, twoFactorEnabled: e.target.checked })}
              />
              <span>Email 2FA</span>
            </label>
            <label className="flex items-center gap-2 rounded-lg border border-slate-200 p-2.5 cursor-pointer">
              <input
                type="checkbox"
                checked={formState.emailNotificationsEnabled}
                onChange={(e) => setFormState({ ...formState, emailNotificationsEnabled: e.target.checked })}
              />
              <span>Email Alerts</span>
            </label>
          </div>

          {!editingUser && (
            <label className="flex items-center gap-2 text-xs text-slate-600 cursor-pointer">
              <input
                type="checkbox"
                checked={formState.sendWelcomeEmail}
                onChange={(e) => setFormState({ ...formState, sendWelcomeEmail: e.target.checked })}
              />
              <span>Send account welcome / credentials email upon creation</span>
            </label>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setFormOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={savingForm} className="btn-primary">
              {savingForm ? 'Saving...' : editingUser ? 'Save Changes' : 'Create User'}
            </button>
          </div>
        </form>
      </Modal>

      {/* User Inspector Modal */}
      <Modal
        open={!!inspectTarget}
        onClose={() => setInspectTarget(null)}
        title={`User Account Inspector: ${inspectTarget?.fullName || ''}`}
        size="full"
      >
        {loadingInspect || !inspectDetails ? (
          <LoadingSpinner label="Loading user activity..." />
        ) : (
          <div className="space-y-4 text-xs">
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-1.5">
              <div className="flex items-center justify-between">
                <span className="text-sm font-bold text-slate-900">{inspectDetails.user.fullName}</span>
                <StatusBadge status={inspectDetails.user.accountStatus} />
              </div>
              <p className="text-slate-600">{inspectDetails.user.email} &bull; {inspectDetails.user.role.replace(/_/g, ' ')}</p>
              <p className="text-slate-500">
                Location: {inspectDetails.user.city} {inspectDetails.user.region ? `(${inspectDetails.user.region})` : ''}, {inspectDetails.user.country}
              </p>
              <p className="text-slate-500">
                Phone: {inspectDetails.user.phone || 'Not provided'} &bull; Email Verified: <strong>{inspectDetails.user.emailVerified ? 'Yes' : 'No'}</strong> &bull; 2FA: <strong>{inspectDetails.user.twoFactorEnabled ? 'Enabled' : 'Disabled'}</strong>
              </p>
            </div>

            {inspectDetails.company && (
              <div className="rounded-xl border border-forest-200 bg-forest-50/50 p-4 space-y-1">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-forest-900">Linked Company: {inspectDetails.company.companyName}</span>
                  <StatusBadge status={inspectDetails.company.verificationStatus} />
                </div>
                <p className="text-forest-800">
                  Reg No: {inspectDetails.company.registrationNumber} &bull; {inspectDetails.company.businessAddress}
                </p>
              </div>
            )}

            <div className="grid grid-cols-3 gap-2">
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-slate-900">{inspectDetails.activitySummary.materialsCount ?? 0}</div>
                <div className="text-slate-500">Listings</div>
              </div>
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-slate-900">{inspectDetails.activitySummary.requestsCount ?? 0}</div>
                <div className="text-slate-500">Requests</div>
              </div>
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-slate-900">{inspectDetails.activitySummary.transactionsCount ?? 0}</div>
                <div className="text-slate-500">Transactions</div>
              </div>
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-emerald-700">{inspectDetails.activitySummary.ecoPoints ?? 0}</div>
                <div className="text-slate-500">Eco-Points</div>
              </div>
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-slate-900">{inspectDetails.activitySummary.reviewCount ?? 0}</div>
                <div className="text-slate-500">Reviews</div>
              </div>
              <div className="rounded-lg border border-slate-200 p-3 text-center">
                <div className="text-lg font-bold text-slate-900">{inspectDetails.activitySummary.unreadNotifications ?? 0}</div>
                <div className="text-slate-500">Unread Alerts</div>
              </div>
            </div>

            <div className="flex flex-wrap justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => {
                  const u = inspectDetails.user;
                  setInspectTarget(null);
                  openEditModal(u);
                }}
                className="btn-secondary text-xs"
              >
                <Edit className="h-3.5 w-3.5" /> Edit User
              </button>
              <button
                type="button"
                onClick={() => {
                  const u = inspectDetails.user;
                  setInspectTarget(null);
                  openSecurityModal(u, 'message');
                }}
                className="btn-primary text-xs"
              >
                <Mail className="h-3.5 w-3.5" /> Send Direct Email
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Security / Password / Direct Email Modal */}
      <Modal
        open={!!securityTarget}
        onClose={() => setSecurityTarget(null)}
        title={`Account Security & Outreach: ${securityTarget?.fullName || ''}`}
        size="full"
      >
        {securityTarget && (
          <div className="space-y-4">
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setSecurityTab('password')}
                className={`rounded-xl px-3.5 py-2 text-xs font-semibold ${
                  securityTab === 'password' ? 'bg-forest-700 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                Password Reset
              </button>
              <button
                type="button"
                onClick={() => setSecurityTab('message')}
                className={`rounded-xl px-3.5 py-2 text-xs font-semibold ${
                  securityTab === 'message' ? 'bg-forest-700 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                Direct Email &amp; Alert
              </button>
            </div>

            {securityTab === 'password' ? (
              <form onSubmit={handlePasswordReset} className="space-y-3">
                <div className="space-y-2 text-xs">
                  <label className="flex items-center gap-2 rounded-lg border border-slate-200 p-3 cursor-pointer">
                    <input
                      type="radio"
                      checked={resetMode === 'SEND_RESET_EMAIL'}
                      onChange={() => setResetMode('SEND_RESET_EMAIL')}
                    />
                    <span>Send password reset link email to <strong>{securityTarget.email}</strong></span>
                  </label>
                  <label className="flex items-center gap-2 rounded-lg border border-slate-200 p-3 cursor-pointer">
                    <input
                      type="radio"
                      checked={resetMode === 'SET_PASSWORD'}
                      onChange={() => setResetMode('SET_PASSWORD')}
                    />
                    <span>Set a new password immediately</span>
                  </label>
                </div>

                {resetMode === 'SET_PASSWORD' && (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">New Password</label>
                    <input
                      type="password"
                      required
                      minLength={8}
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      placeholder="At least 8 characters with letter and number"
                      className="input-field"
                    />
                  </div>
                )}

                <div className="flex justify-end gap-2 pt-2">
                  <button type="button" onClick={() => setSecurityTarget(null)} className="btn-secondary">Cancel</button>
                  <button type="submit" disabled={busySecurity} className="btn-primary">
                    {busySecurity ? 'Processing...' : resetMode === 'SEND_RESET_EMAIL' ? 'Email Reset Link' : 'Update Password'}
                  </button>
                </div>
              </form>
            ) : (
              <form onSubmit={handleDirectEmail} className="space-y-3">
                <p className="text-xs text-slate-500">
                  Sends both an in-app notification and a branded email to <strong>{securityTarget.email}</strong>.
                </p>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Subject</label>
                  <input
                    type="text"
                    required
                    value={directSubject}
                    onChange={(e) => setDirectSubject(e.target.value)}
                    placeholder="Important account update"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Message</label>
                  <textarea
                    rows={4}
                    required
                    value={directMessage}
                    onChange={(e) => setDirectMessage(e.target.value)}
                    placeholder="Write message to user..."
                    className="input-field"
                  />
                </div>
                <div className="flex justify-end gap-2">
                  <button type="button" onClick={() => setSecurityTarget(null)} className="btn-secondary">Cancel</button>
                  <button type="submit" disabled={busySecurity} className="btn-primary">
                    {busySecurity ? 'Sending...' : 'Send Email'}
                  </button>
                </div>
              </form>
            )}
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete User Account Permanently"
        message={`Delete "${deleteTarget?.fullName}" (${deleteTarget?.email})? Accounts with historical collection transactions cannot be deleted and should be suspended instead.`}
        confirmLabel="Delete Account"
        danger
        onConfirm={handleDeleteUser}
        onCancel={() => setDeleteTarget(null)}
      />

      <ConfirmDialog
        open={bulkDeleteConfirm}
        title="Delete Selected User Accounts"
        message={`Attempt permanent deletion for ${selectedIds.length} selected accounts? Any user with historical transactions will be safely skipped.`}
        confirmLabel="Delete Selected"
        danger
        onConfirm={() => handleBulkAction('DELETE')}
        onCancel={() => setBulkDeleteConfirm(false)}
      />
    </DashboardLayout>
  );
};
