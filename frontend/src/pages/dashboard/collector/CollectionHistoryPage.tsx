import React, { useEffect, useState } from 'react';
import { requestApi } from '../../../api/services';
import type { TransactionRecord } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { EmptyState, LoadingSpinner, StatusBadge } from '../../../components/common/UI';

export const CollectionHistoryPage: React.FC = () => {
  const [items, setItems] = useState<TransactionRecord[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    requestApi.getTransactions()
      .then(setItems)
      .finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Collection &amp; Transaction History</h1>
          <p className="text-sm text-slate-500">Completed and reserved material collection records.</p>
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
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
