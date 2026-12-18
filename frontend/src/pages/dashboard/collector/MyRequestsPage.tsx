import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, Handshake, MessageSquare } from 'lucide-react';
import { requestApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import { downloadCsv } from '../../../utils/exportCsv';
import type { MaterialRequest, PagedResponse } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { CounterOfferModal } from '../../../components/ecosystem/CounterOfferModal';
import { ConfirmDialog, EmptyState, LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const MyRequestsPage: React.FC<{ title?: string }> = ({ title = 'My Material Requests' }) => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<MaterialRequest> | null>(null);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [cancelTarget, setCancelTarget] = useState<MaterialRequest | null>(null);
  const [negotiateTarget, setNegotiateTarget] = useState<MaterialRequest | null>(null);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await requestApi.getMyRequests({ status: statusFilter || undefined, page: targetPage, pageSize: 15 });
      setData(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(page);
  }, [page, statusFilter]);

  const handleCancel = async () => {
    if (!cancelTarget) return;
    try {
      await requestApi.transition(cancelTarget.id, 'cancel', 'Cancelled by requester');
      showToast('Request cancelled', 'success');
      setCancelTarget(null);
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
            <p className="text-sm text-slate-500">Monitor approval status, pickup readiness, and owner communications.</p>
          </div>
          <div className="flex items-center gap-2">
            {data && data.items.length > 0 && (
              <button
                type="button"
                onClick={() => downloadCsv('my-requests.csv', data.items.map((r) => ({
                  id: r.id,
                  material: r.materialTitle,
                  owner: r.ownerName,
                  city: r.materialCity,
                  quantity: r.requestedQuantity,
                  unit: r.materialUnit,
                  proposedPrice: r.proposedPrice,
                  currency: r.currency,
                  status: r.status,
                  createdAt: r.createdAt,
                })))}
                className="btn-secondary text-xs"
              >
                <Download className="h-3.5 w-3.5" /> Export CSV
              </button>
            )}
            <select
              value={statusFilter}
              onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }}
              className="input-field w-48"
            >
            <option value="">All Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="ACCEPTED">Accepted</option>
            <option value="READY_FOR_COLLECTION">Ready for Collection</option>
            <option value="COMPLETED">Completed</option>
            <option value="REJECTED">Rejected</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          </div>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : !data || data.items.length === 0 ? (
          <EmptyState
            title="No requests found"
            description="Browse recyclable material listings to submit a collection or purchase request."
            action={<Link to="/materials" className="btn-primary">Browse Materials</Link>}
          />
        ) : (
          <div className="space-y-4">
            {data.items.map((r) => (
              <div key={r.id} className="card p-5 flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2.5">
                    <Link to={`/materials/${r.materialId}`} className="text-base font-bold text-slate-900 hover:text-forest-700">
                      {r.materialTitle}
                    </Link>
                    <StatusBadge status={r.status} />
                  </div>
                  <p className="mt-1 text-sm text-slate-600">
                    Material Owner: <strong>{r.ownerName}</strong> &bull; City: {r.materialCity}
                  </p>
                  <div className="mt-2 flex flex-wrap gap-4 text-xs text-slate-500">
                    <span>Quantity: <strong>{r.requestedQuantity} {r.materialUnit}</strong></span>
                    <span>Proposed Price: <strong>{r.proposedPrice} {r.currency}</strong></span>
                    <span>Date: {new Date(r.createdAt).toLocaleDateString()}</span>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  {r.conversationId && (
                    <Link to={`/dashboard/messages?conversationId=${r.conversationId}`} className="btn-secondary px-3 py-1.5 text-xs">
                      <MessageSquare className="h-3.5 w-3.5" /> Message
                    </Link>
                  )}
                  <button
                    type="button"
                    onClick={() => setNegotiateTarget(r)}
                    className="btn-secondary px-3 py-1.5 text-xs"
                  >
                    <Handshake className="h-3.5 w-3.5" /> Negotiate
                  </button>
                  {(r.status === 'PENDING' || r.status === 'ACCEPTED') && (
                    <button onClick={() => setCancelTarget(r)} className="btn-danger px-3 py-1.5 text-xs">
                      Cancel Request
                    </button>
                  )}
                </div>
              </div>
            ))}
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        )}
      </div>

      <ConfirmDialog
        open={!!cancelTarget}
        title="Cancel Material Request"
        message={`Are you sure you want to cancel your request for "${cancelTarget?.materialTitle}"? Any reserved quantity will be released back to the owner.`}
        confirmLabel="Yes, Cancel Request"
        danger
        onConfirm={handleCancel}
        onCancel={() => setCancelTarget(null)}
      />
      <CounterOfferModal
        request={negotiateTarget}
        onClose={() => setNegotiateTarget(null)}
        onUpdated={() => load(page)}
      />
    </DashboardLayout>
  );
};
