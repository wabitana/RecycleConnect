import React, { useEffect, useState } from 'react';
import { adminApi, materialApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { MaterialCategory, MaterialRequest, PagedResponse, ReportItem, AuditLogItem } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const AdminRequestsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<MaterialRequest> | null>(null);
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    adminApi.getRequests({ status: status || undefined, page, pageSize: 15 })
      .then(setData)
      .catch((err) => showToast(extractApiError(err).message, 'error'))
      .finally(() => setLoading(false));
  }, [page, status]);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">All Collection Requests</h1>
            <p className="text-sm text-slate-500">Monitor material matching transactions across the platform.</p>
          </div>
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }} className="input-field w-48">
            <option value="">All Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="ACCEPTED">Accepted</option>
            <option value="READY_FOR_COLLECTION">Ready for Collection</option>
            <option value="COMPLETED">Completed</option>
            <option value="REJECTED">Rejected</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </div>

        {loading || !data ? (
          <LoadingSpinner />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">ID</th>
                    <th className="px-4 py-3">Material</th>
                    <th className="px-4 py-3">Owner</th>
                    <th className="px-4 py-3">Requester</th>
                    <th className="px-4 py-3">Quantity / Price</th>
                    <th className="px-4 py-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((r) => (
                    <tr key={r.id}>
                      <td className="px-4 py-3 text-slate-500">#{r.id}</td>
                      <td className="px-4 py-3 font-semibold text-slate-900">{r.materialTitle}</td>
                      <td className="px-4 py-3 text-slate-600">{r.ownerName}</td>
                      <td className="px-4 py-3 text-slate-600">
                        {r.requesterName} {r.companyName ? `(${r.companyName})` : ''}
                      </td>
                      <td className="px-4 py-3">{r.requestedQuantity} {r.materialUnit} &bull; {r.proposedPrice} {r.currency}</td>
                      <td className="px-4 py-3"><StatusBadge status={r.status} /></td>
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

export const AdminCategoriesPage: React.FC = () => {
  const { showToast } = useToast();
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    materialApi.getCategories(false)
      .then(setCategories)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await adminApi.createCategory({ name, description });
      showToast('Category created', 'success');
      setName('');
      setDescription('');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const toggleActive = async (c: MaterialCategory) => {
    try {
      await adminApi.updateCategory(c.id, { name: c.name, description: c.description, iconName: c.iconName, active: !c.active });
      showToast(`Category ${c.active ? 'deactivated' : 'activated'}`, 'success');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Material Categories</h1>
          <p className="text-sm text-slate-500">Create and manage recyclable material categories.</p>
        </div>

        <form onSubmit={handleCreate} className="card p-5 grid grid-cols-1 gap-3 sm:grid-cols-3 items-end">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Category Name</label>
            <input type="text" required value={name} onChange={(e) => setName(e.target.value)} className="input-field" placeholder="e.g. Construction Waste" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Description</label>
            <input type="text" value={description} onChange={(e) => setDescription(e.target.value)} className="input-field" placeholder="Short description..." />
          </div>
          <button type="submit" className="btn-primary">Add Category</button>
        </form>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="card overflow-hidden">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Description</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {categories.map((c) => (
                  <tr key={c.id}>
                    <td className="px-4 py-3 font-semibold text-slate-900">{c.name}</td>
                    <td className="px-4 py-3 text-slate-600">{c.description}</td>
                    <td className="px-4 py-3"><StatusBadge status={c.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                    <td className="px-4 py-3 text-right">
                      <button onClick={() => toggleActive(c)} className="btn-secondary px-3 py-1 text-xs">
                        {c.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

export const AdminReportsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<ReportItem> | null>(null);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    adminApi.getReports({ page, pageSize: 15 })
      .then(setData)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [page]);

  const resolve = async (id: number, status: string) => {
    try {
      await adminApi.resolveReport(id, status, `Marked ${status} by administrator`);
      showToast('Report updated', 'success');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Reported Listings &amp; Disputes</h1>
          <p className="text-sm text-slate-500">Investigate user reports and resolve compliance issues.</p>
        </div>
        {loading || !data ? (
          <LoadingSpinner />
        ) : data.items.length === 0 ? (
          <div className="card p-8 text-center text-sm text-slate-500">No reports submitted.</div>
        ) : (
          <div className="space-y-4">
            {data.items.map((rep) => (
              <div key={rep.id} className="card p-5 flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900">{rep.targetType} #{rep.targetId}</span>
                    <StatusBadge status={rep.status} />
                  </div>
                  <p className="mt-1 text-sm font-medium text-slate-800">{rep.reason}</p>
                  <p className="mt-1 text-xs text-slate-600">{rep.details}</p>
                  <p className="mt-2 text-xs text-slate-400">Reported by {rep.reporterName} &bull; {new Date(rep.createdAt).toLocaleString()}</p>
                </div>
                <div className="flex gap-2">
                  <button onClick={() => resolve(rep.id, 'RESOLVED')} className="btn-primary px-3 py-1.5 text-xs">Resolve</button>
                  <button onClick={() => resolve(rep.id, 'DISMISSED')} className="btn-secondary px-3 py-1.5 text-xs">Dismiss</button>
                </div>
              </div>
            ))}
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

export const AdminAuditLogsPage: React.FC = () => {
  const [data, setData] = useState<PagedResponse<AuditLogItem> | null>(null);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    adminApi.getAuditLogs({ page, pageSize: 20 })
      .then(setData)
      .finally(() => setLoading(false));
  }, [page]);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Audit Logs</h1>
          <p className="text-sm text-slate-500">Immutable record of administrative actions, verifications, and account events.</p>
        </div>
        {loading || !data ? (
          <LoadingSpinner />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 border-b border-slate-200 font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Timestamp</th>
                    <th className="px-4 py-3">Actor</th>
                    <th className="px-4 py-3">Action</th>
                    <th className="px-4 py-3">Summary</th>
                    <th className="px-4 py-3">IP</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((log) => (
                    <tr key={log.id}>
                      <td className="px-4 py-3 text-slate-500 whitespace-nowrap">{new Date(log.createdAt).toLocaleString()}</td>
                      <td className="px-4 py-3 font-medium text-slate-800">{log.actorEmail || 'System'}</td>
                      <td className="px-4 py-3 font-semibold text-forest-700">{log.action}</td>
                      <td className="px-4 py-3 text-slate-700">{log.summary}</td>
                      <td className="px-4 py-3 text-slate-400">{log.ipAddress || '—'}</td>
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

export const AdminSettingsPage: React.FC = () => {
  const { showToast } = useToast();
  const [settings, setSettings] = useState<Record<string, string>>({});
  const [annTitle, setAnnTitle] = useState('');
  const [annContent, setAnnContent] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    adminApi.getSettings().then(setSettings).finally(() => setLoading(false));
  }, []);

  const handleSaveSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const updated = await adminApi.updateSettings(settings);
      setSettings(updated);
      showToast('System settings saved', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handlePublishAnnouncement = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await adminApi.createAnnouncement({ title: annTitle, content: annContent, audience: 'ALL' });
      showToast('Platform announcement published', 'success');
      setAnnTitle('');
      setAnnContent('');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">System Settings &amp; Announcements</h1>
          <p className="text-sm text-slate-500">Configure currency defaults, verification policies, and public notices.</p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <form onSubmit={handleSaveSettings} className="card p-6 space-y-4">
              <h2 className="text-base font-bold text-slate-900">Platform Configuration</h2>
              {Object.entries(settings).map(([key, value]) => (
                <div key={key}>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">{key}</label>
                  <input
                    type="text"
                    value={value}
                    onChange={(e) => setSettings({ ...settings, [key]: e.target.value })}
                    className="input-field"
                  />
                </div>
              ))}
              <button type="submit" className="btn-primary">Save Settings</button>
            </form>

            <form onSubmit={handlePublishAnnouncement} className="card p-6 space-y-4">
              <h2 className="text-base font-bold text-slate-900">Publish Platform Announcement</h2>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Announcement Title</label>
                <input type="text" required value={annTitle} onChange={(e) => setAnnTitle(e.target.value)} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Message</label>
                <textarea rows={4} required value={annContent} onChange={(e) => setAnnContent(e.target.value)} className="input-field" />
              </div>
              <button type="submit" className="btn-primary">Publish Announcement</button>
            </form>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
