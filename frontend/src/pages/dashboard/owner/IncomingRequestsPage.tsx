import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Handshake, MessageSquare } from 'lucide-react';
import { requestApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { MaterialRequest, PagedResponse } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { CounterOfferModal } from '../../../components/ecosystem/CounterOfferModal';
import { EmptyState, LoadingSpinner, Pagination, StatusBadge } from '../../../components/common/UI';

export const IncomingRequestsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<MaterialRequest> | null>(null);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [negotiateTarget, setNegotiateTarget] = useState<MaterialRequest | null>(null);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await requestApi.getIncoming({ status: statusFilter || undefined, page: targetPage, pageSize: 15 });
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

  const handleAction = async (id: number, action: 'accept' | 'reject' | 'ready' | 'complete' | 'cancel') => {
    setBusyId(id);
    try {
      await requestApi.transition(id, action);
      showToast(`Request updated (${action})`, 'success');
      load(page);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Incoming Collection &amp; Purchase Requests</h1>
            <p className="text-sm text-slate-500">Review requests, reserve inventory safely, and confirm completed pickups.</p>
          </div>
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

        {loading ? (
          <LoadingSpinner />
        ) : !data || data.items.length === 0 ? (
          <EmptyState title="No incoming requests" description="Requests submitted by collectors and verified recycling companies will appear here." />
        ) : (
          <div className="space-y-4">
            {data.items.map((r) => (
              <div key={r.id} className="card p-5">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2.5">
                      <h3 className="text-base font-bold text-slate-900">{r.materialTitle}</h3>
                      <StatusBadge status={r.status} />
                    </div>
                    <p className="mt-1 text-sm text-slate-600">
                      Requester: <strong>{r.requesterName}</strong> ({r.requesterEmail})
                      {r.companyName && <span className="ml-1 text-forest-700 font-semibold">&bull; {r.companyName}</span>}
                    </p>
                    <div className="mt-2 flex flex-wrap gap-4 text-xs text-slate-500">
                      <span>Type: <strong>{r.requestType}</strong></span>
                      <span>Quantity: <strong>{r.requestedQuantity} {r.materialUnit}</strong></span>
                      <span>Proposed Price: <strong>{r.proposedPrice} {r.currency}</strong></span>
                      <span>Submitted: {new Date(r.createdAt).toLocaleDateString()}</span>
                    </div>
                    {r.message && (
                      <p className="mt-3 rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-700 border border-slate-200">
                        &ldquo;{r.message}&rdquo;
                      </p>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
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
                    {r.status === 'PENDING' && (
                      <>
                        <button disabled={busyId === r.id} onClick={() => handleAction(r.id, 'accept')} className="btn-primary px-3 py-1.5 text-xs">
                          Accept
                        </button>
                        <button disabled={busyId === r.id} onClick={() => handleAction(r.id, 'reject')} className="btn-danger px-3 py-1.5 text-xs">
                          Reject
                        </button>
                      </>
                    )}
                    {r.status === 'ACCEPTED' && (
                      <>
                        <button disabled={busyId === r.id} onClick={() => handleAction(r.id, 'ready')} className="btn-primary px-3 py-1.5 text-xs">
                          Mark Ready
                        </button>
                        <button disabled={busyId === r.id} onClick={() => handleAction(r.id, 'cancel')} className="btn-secondary px-3 py-1.5 text-xs">
                          Cancel
                        </button>
                      </>
                    )}
                    {r.status === 'READY_FOR_COLLECTION' && (
                      <button disabled={busyId === r.id} onClick={() => handleAction(r.id, 'complete')} className="btn-primary px-3 py-1.5 text-xs">
                        Confirm Completed
                      </button>
                    )}
                  </div>
                </div>
              </div>
            ))}
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        )}
      </div>
      <CounterOfferModal
        request={negotiateTarget}
        onClose={() => setNegotiateTarget(null)}
        onUpdated={() => load(page)}
      />
    </DashboardLayout>
  );
};
