import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, ClipboardList, Clock, Search, XCircle } from 'lucide-react';
import { requestApi } from '../../../api/services';
import type { MaterialRequest } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, StatCard, StatusBadge } from '../../../components/common/UI';

export const CollectorOverviewPage: React.FC = () => {
  const [requests, setRequests] = useState<MaterialRequest[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    requestApi.getMyRequests({ page: 1, pageSize: 50 })
      .then((res) => setRequests(res.items))
      .finally(() => setLoading(false));
  }, []);

  const pending = requests.filter((r) => r.status === 'PENDING').length;
  const accepted = requests.filter((r) => ['ACCEPTED', 'READY_FOR_COLLECTION'].includes(r.status)).length;
  const completed = requests.filter((r) => r.status === 'COMPLETED').length;
  const rejected = requests.filter((r) => r.status === 'REJECTED').length;

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Collector Dashboard</h1>
            <p className="text-sm text-slate-500">Track submitted requests and coordinate material pickups.</p>
          </div>
          <Link to="/materials" className="btn-primary">
            <Search className="h-4 w-4" /> Browse Materials
          </Link>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
              <StatCard title="Total Requests" value={requests.length} icon={<ClipboardList className="h-5 w-5" />} />
              <StatCard title="Pending" value={pending} icon={<Clock className="h-5 w-5" />} />
              <StatCard title="Accepted / Ready" value={accepted} icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard title="Completed" value={completed} icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard title="Rejected" value={rejected} icon={<XCircle className="h-5 w-5" />} />
            </div>

            <div className="card p-5">
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-base font-bold text-slate-900">Recent Requests</h2>
                <Link to="/dashboard/collector/requests" className="text-xs font-semibold text-forest-700 hover:underline">
                  View All
                </Link>
              </div>
              {requests.length === 0 ? (
                <p className="text-sm text-slate-500">You have not submitted any requests yet.</p>
              ) : (
                <div className="divide-y divide-slate-100">
                  {requests.slice(0, 5).map((r) => (
                    <div key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
                      <div>
                        <p className="font-semibold text-slate-900">{r.materialTitle}</p>
                        <p className="text-xs text-slate-500">
                          Owner: {r.ownerName} &bull; {r.requestedQuantity} {r.materialUnit} &bull; {r.proposedPrice} {r.currency}
                        </p>
                      </div>
                      <StatusBadge status={r.status} />
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}
      </div>
    </DashboardLayout>
  );
};
