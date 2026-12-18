import React, { useEffect, useState } from 'react';
import { Download, Star } from 'lucide-react';
import { requestApi } from '../../../api/services';
import { downloadCsv } from '../../../utils/exportCsv';
import type { TransactionRecord } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { ReviewModal } from '../../../components/ecosystem/ReviewModal';
import { EmptyState, LoadingSpinner, StatusBadge } from '../../../components/common/UI';

export const CollectionHistoryPage: React.FC = () => {
  const [items, setItems] = useState<TransactionRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [reviewTarget, setReviewTarget] = useState<TransactionRecord | null>(null);

  useEffect(() => {
    requestApi.getTransactions()
      .then(setItems)
      .finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Collection &amp; Transaction History</h1>
            <p className="text-sm text-slate-500">Completed and reserved material collection records.</p>
          </div>
          {items.length > 0 && (
            <button
              type="button"
              onClick={() => downloadCsv('collection-transactions.csv', items.map((t) => ({
                id: t.id,
                material: t.materialTitle,
                owner: t.ownerName,
                collector: t.collectorName,
                quantity: t.quantity,
                unit: t.unit,
                agreedPrice: t.agreedPrice,
                currency: t.currency,
                status: t.transactionStatus,
                createdAt: t.createdAt,
              })))}
              className="btn-secondary text-xs"
            >
              <Download className="h-3.5 w-3.5" /> Export CSV
            </button>
          )}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : items.length === 0 ? (
          <EmptyState title="No transactions yet" description="Accepted and completed material requests appear here." />
        ) : (
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Material</th>
                    <th className="px-4 py-3">Owner</th>
                    <th className="px-4 py-3">Quantity</th>
                    <th className="px-4 py-3">Agreed Price</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Date</th>
                    <th className="px-4 py-3 text-right">Review</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {items.map((t) => (
                    <tr key={t.id}>
                      <td className="px-4 py-3 font-semibold text-slate-900">{t.materialTitle}</td>
                      <td className="px-4 py-3 text-slate-600">{t.ownerName}</td>
                      <td className="px-4 py-3">{t.quantity} {t.unit}</td>
                      <td className="px-4 py-3">{t.agreedPrice} {t.currency}</td>
                      <td className="px-4 py-3"><StatusBadge status={t.transactionStatus} /></td>
                      <td className="px-4 py-3 text-slate-500">{new Date(t.createdAt).toLocaleDateString()}</td>
                      <td className="px-4 py-3 text-right">
                        {t.transactionStatus === 'COMPLETED' ? (
                          <button
                            type="button"
                            onClick={() => setReviewTarget(t)}
                            className="btn-secondary px-2.5 py-1 text-xs"
                          >
                            <Star className="h-3.5 w-3.5 text-amber-500" /> Rate
                          </button>
                        ) : (
                          <span className="text-xs text-slate-400">Pending completion</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
      <ReviewModal
        open={!!reviewTarget}
        transactionId={reviewTarget?.id || null}
        subjectTitle={reviewTarget?.materialTitle || ''}
        counterpartyName={reviewTarget?.ownerName || 'Partner'}
        onClose={() => setReviewTarget(null)}
      />
    </DashboardLayout>
  );
};
