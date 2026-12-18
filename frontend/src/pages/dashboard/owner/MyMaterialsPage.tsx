import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Copy, Download, Edit, PlusCircle, Trash2 } from 'lucide-react';
import { materialApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import { downloadCsv } from '../../../utils/exportCsv';
import type { Material, PagedResponse } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { ConfirmDialog, EmptyState, LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const MyMaterialsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<Material> | null>(null);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [deleteTarget, setDeleteTarget] = useState<Material | null>(null);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await materialApi.getMyListings(targetPage, 10);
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

  const handleDelete = async () => {
    if (!deleteTarget) return;
    try {
      await materialApi.remove(deleteTarget.id);
      showToast('Listing removed', 'success');
      setDeleteTarget(null);
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleClone = async (m: Material) => {
    try {
      await materialApi.create({
        categoryId: m.categoryId,
        title: `${m.title} (Copy)`,
        description: m.description,
        quantity: m.quantity,
        unit: m.unit,
        quality: m.quality,
        condition: m.condition,
        pricingType: m.pricingType,
        expectedPrice: m.expectedPrice,
        currency: m.currency,
        city: m.city,
        region: m.region || '',
        country: m.country || 'Ethiopia',
        addressDetails: m.addressDetails || '',
        collectionInstructions: m.collectionInstructions || '',
      });
      showToast(`Cloned "${m.title}" as a new listing`, 'success');
      load(1);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleExportCsv = () => {
    if (!data?.items.length) return;
    downloadCsv('my-materials.csv', data.items.map((m) => ({
      id: m.id,
      title: m.title,
      category: m.categoryName,
      availableQuantity: m.availableQuantity,
      totalQuantity: m.quantity,
      unit: m.unit,
      pricingType: m.pricingType,
      expectedPrice: m.expectedPrice,
      currency: m.currency,
      city: m.city,
      status: m.availabilityStatus,
      createdAt: m.createdAt,
    })));
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">My Material Listings</h1>
            <p className="text-sm text-slate-500">Track available and reserved inventory for each published material.</p>
          </div>
          <div className="flex items-center gap-2">
            {data && data.items.length > 0 && (
              <button type="button" onClick={handleExportCsv} className="btn-secondary">
                <Download className="h-4 w-4" /> Export CSV
              </button>
            )}
            <Link to="/dashboard/owner/materials/new" className="btn-primary">
              <PlusCircle className="h-4 w-4" /> Add Material
            </Link>
          </div>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : !data || data.items.length === 0 ? (
          <EmptyState
            title="No material listings yet"
            description="Publish recyclable plastic, paper, glass, metal, or e-waste to connect with buyers and collectors."
            action={<Link to="/dashboard/owner/materials/new" className="btn-primary">Create First Listing</Link>}
          />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500 border-b border-slate-200">
                  <tr>
                    <th className="px-4 py-3">Material</th>
                    <th className="px-4 py-3">Available / Total</th>
                    <th className="px-4 py-3">Price</th>
                    <th className="px-4 py-3">City</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {data.items.map((m) => (
                    <tr key={m.id} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3">
                        <Link to={`/materials/${m.id}`} className="font-semibold text-slate-900 hover:text-forest-700">
                          {m.title}
                        </Link>
                        <div className="text-xs text-slate-500">{m.categoryName}</div>
                      </td>
                      <td className="px-4 py-3">
                        <span className="font-medium text-slate-900">{m.availableQuantity}</span> / {m.quantity} {m.unit}
                      </td>
                      <td className="px-4 py-3">
                        {m.pricingType === 'FREE' ? 'Free' : `${m.expectedPrice} ${m.currency}`}
                      </td>
                      <td className="px-4 py-3 text-slate-600">{m.city}</td>
                      <td className="px-4 py-3"><StatusBadge status={m.availabilityStatus} /></td>
                      <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => handleClone(m)}
                          className="btn-secondary px-2.5 py-1.5 text-xs"
                          title="Duplicate listing"
                        >
                          <Copy className="h-3.5 w-3.5" /> Clone
                        </button>
                        <Link to={`/dashboard/owner/materials/${m.id}/edit`} className="btn-secondary px-2.5 py-1.5 text-xs">
                          <Edit className="h-3.5 w-3.5" /> Edit
                        </Link>
                        <button
                          onClick={() => setDeleteTarget(m)}
                          className="btn-danger px-2.5 py-1.5 text-xs"
                        >
                          <Trash2 className="h-3.5 w-3.5" /> Delete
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

      <ConfirmDialog
        open={!!deleteTarget}
        title="Remove Material Listing"
        message={`Are you sure you want to remove "${deleteTarget?.title}"? Listings with active reserved requests cannot be removed.`}
        confirmLabel="Remove Listing"
        danger
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </DashboardLayout>
  );
};
