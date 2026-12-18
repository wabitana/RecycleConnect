import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Star } from 'lucide-react';
import { adminApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { Material, PagedResponse } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const AdminMaterialsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<Material> | null>(null);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await adminApi.getMaterials({ search: search || undefined, page: targetPage, pageSize: 15 });
      setData(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(page);
  }, [page]);

  const moderate = async (id: number, status: string) => {
    try {
      await adminApi.moderateMaterial(id, status);
      showToast(`Material set to ${status}`, 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const toggleFeatured = async (m: Material) => {
    try {
      await adminApi.setMaterialFeatured(m.id, !m.featured);
      showToast(m.featured ? 'Removed from featured listings' : 'Marked as featured listing', 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Material Listings Moderation</h1>
          <p className="text-sm text-slate-500">Review, deactivate, or remove prohibited and misleading listings.</p>
        </div>

        <form onSubmit={(e) => { e.preventDefault(); setPage(1); load(1); }} className="card p-4 flex gap-3">
          <input
            type="text"
            placeholder="Search material title, description, city..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="input-field flex-1"
          />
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
                    <th className="px-4 py-3">Title</th>
                    <th className="px-4 py-3">Owner</th>
                    <th className="px-4 py-3">Quantity</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Moderation</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((m) => (
                    <tr key={m.id}>
                      <td className="px-4 py-3">
                        <Link to={`/materials/${m.id}`} className="font-semibold text-slate-900 hover:text-forest-700">
                          {m.title}
                        </Link>
                        <div className="text-xs text-slate-500">{m.categoryName} &bull; {m.city}</div>
                      </td>
                      <td className="px-4 py-3 text-slate-600">{m.ownerName}</td>
                      <td className="px-4 py-3">{m.availableQuantity} / {m.quantity} {m.unit}</td>
                      <td className="px-4 py-3"><StatusBadge status={m.availabilityStatus} /></td>
                      <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => toggleFeatured(m)}
                          className={`px-2.5 py-1 text-xs rounded-lg border inline-flex items-center gap-1 ${
                            m.featured
                              ? 'bg-amber-50 text-amber-800 border-amber-300'
                              : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
                          }`}
                          title={m.featured ? 'Unfeature listing' : 'Feature on Marketplace'}
                        >
                          <Star className={`h-3.5 w-3.5 ${m.featured ? 'fill-amber-400 text-amber-500' : ''}`} />
                          {m.featured ? 'Featured' : 'Feature'}
                        </button>
                        {m.availabilityStatus !== 'INACTIVE' && (
                          <button onClick={() => moderate(m.id, 'INACTIVE')} className="btn-secondary px-2.5 py-1 text-xs">
                            Deactivate
                          </button>
                        )}
                        {m.availabilityStatus === 'INACTIVE' && (
                          <button onClick={() => moderate(m.id, 'AVAILABLE')} className="btn-primary px-2.5 py-1 text-xs">
                            Restore
                          </button>
                        )}
                        <button onClick={() => moderate(m.id, 'REMOVED')} className="btn-danger px-2.5 py-1 text-xs">
                          Remove
                        </button>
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
