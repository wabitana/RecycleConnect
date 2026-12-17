import React, { useEffect, useState } from 'react';
import { adminApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { PagedResponse, User } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const AdminUsersPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<User> | null>(null);
  const [search, setSearch] = useState('');
  const [role, setRole] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await adminApi.getUsers({ search: search || undefined, role: role || undefined, page: targetPage, pageSize: 15 });
      setData(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(page);
  }, [page, role]);

  const toggleStatus = async (user: User) => {
    const next = user.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminApi.updateUserStatus(user.id, next);
      showToast(`Account ${next.toLowerCase()}`, 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">User Management</h1>
          <p className="text-sm text-slate-500">Search users by role and activate or suspend accounts.</p>
        </div>

        <form onSubmit={(e) => { e.preventDefault(); setPage(1); load(1); }} className="card p-4 flex flex-wrap gap-3">
          <input
            type="text"
            placeholder="Search name, email, city..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="input-field flex-1 min-w-[200px]"
          />
          <select value={role} onChange={(e) => { setRole(e.target.value); setPage(1); }} className="input-field w-48">
            <option value="">All Roles</option>
            <option value="MATERIAL_OWNER">Material Owner</option>
            <option value="INDIVIDUAL_COLLECTOR">Individual Collector</option>
            <option value="RECYCLING_COMPANY">Recycling Company</option>
            <option value="ADMIN">Administrator</option>
          </select>
          <button type="submit" className="btn-primary">Search</button>
        </form>

        {loading || !data ? (
          <LoadingSpinner />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">User</th>
                    <th className="px-4 py-3">Role</th>
                    <th className="px-4 py-3">City</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((u) => (
                    <tr key={u.id}>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-slate-900">{u.fullName}</div>
                        <div className="text-xs text-slate-500">{u.email}</div>
                      </td>
                      <td className="px-4 py-3 text-xs font-medium text-slate-700">{u.role.replace(/_/g, ' ')}</td>
                      <td className="px-4 py-3 text-slate-600">{u.city || '—'}</td>
                      <td className="px-4 py-3"><StatusBadge status={u.accountStatus} /></td>
                      <td className="px-4 py-3 text-right">
                        {u.role !== 'ADMIN' && (
                          <button
                            onClick={() => toggleStatus(u)}
                            className={u.accountStatus === 'ACTIVE' ? 'btn-danger px-3 py-1.5 text-xs' : 'btn-primary px-3 py-1.5 text-xs'}
                          >
                            {u.accountStatus === 'ACTIVE' ? 'Suspend' : 'Activate'}
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="p-4">
              <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
