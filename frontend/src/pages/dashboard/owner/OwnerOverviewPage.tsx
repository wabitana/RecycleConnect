import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, ClipboardList, Package, PlusCircle, Truck } from 'lucide-react';
import { materialApi, requestApi } from '../../../api/services';
import type { Material, MaterialRequest } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, StatCard, StatusBadge } from '../../../components/common/UI';

export const OwnerOverviewPage: React.FC = () => {
  const [materials, setMaterials] = useState<Material[]>([]);
  const [requests, setRequests] = useState<MaterialRequest[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      materialApi.getMyListings(1, 50),
      requestApi.getIncoming({ page: 1, pageSize: 50 }),
    ])
      .then(([mRes, rRes]) => {
        setMaterials(mRes.items);
        setRequests(rRes.items);
      })
      .finally(() => setLoading(false));
  }, []);

  const activeCount = materials.filter((m) => ['AVAILABLE', 'PARTIALLY_RESERVED'].includes(m.availabilityStatus)).length;
  const pendingCount = requests.filter((r) => r.status === 'PENDING').length;
  const acceptedCount = requests.filter((r) => ['ACCEPTED', 'READY_FOR_COLLECTION'].includes(r.status)).length;
  const completedCount = requests.filter((r) => r.status === 'COMPLETED').length;

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Material Owner Dashboard</h1>
            <p className="text-sm text-slate-500">Manage your recyclable listings and incoming collection requests.</p>
          </div>
          <Link to="/dashboard/owner/materials/new" className="btn-primary">
            <PlusCircle className="h-4 w-4" /> Add Material
          </Link>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
              <StatCard title="Total Listings" value={materials.length} icon={<Package className="h-5 w-5" />} />
              <StatCard title="Active Listings" value={activeCount} icon={<Package className="h-5 w-5" />} />
              <StatCard title="Pending Requests" value={pendingCount} icon={<ClipboardList className="h-5 w-5" />} />
              <StatCard title="Accepted / Ready" value={acceptedCount} icon={<Truck className="h-5 w-5" />} />
              <StatCard title="Completed" value={completedCount} icon={<CheckCircle2 className="h-5 w-5" />} />
            </div>

            <div className="card p-5">
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-base font-bold text-slate-900">Recent Incoming Requests</h2>
                <Link to="/dashboard/owner/requests" className="text-xs font-semibold text-forest-700 hover:underline">
                  Manage All
                </Link>
              </div>
              {requests.length === 0 ? (
                <p className="text-sm text-slate-500">No incoming requests yet.</p>
              ) : (
                <div className="divide-y divide-slate-100">
                  {requests.slice(0, 5).map((r) => (
                    <div key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
                      <div>
                        <p className="font-semibold text-slate-900">{r.materialTitle}</p>
                        <p className="text-xs text-slate-500">
                          From {r.requesterName} {r.companyName ? `(${r.companyName})` : ''} &bull; {r.requestedQuantity} {r.materialUnit}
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
