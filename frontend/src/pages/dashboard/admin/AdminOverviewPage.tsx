import React, { useEffect, useState } from 'react';
import { Building2, CheckCircle2, ClipboardList, Package, ShieldCheck, Users } from 'lucide-react';
import { adminApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { AdminDashboard } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { BarChartCard, LoadingSpinner, StatCard } from '../../../components/common/UI';

export const AdminOverviewPage: React.FC<{ analyticsFocus?: boolean }> = ({ analyticsFocus = false }) => {
  const { showToast } = useToast();
  const [data, setData] = useState<AdminDashboard | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    adminApi.getDashboard()
      .then(setData)
      .catch((err) => showToast(extractApiError(err).message, 'error'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            {analyticsFocus ? 'Reports & Platform Analytics' : 'Administrator Dashboard'}
          </h1>
          <p className="text-sm text-slate-500">Real-time platform metrics, growth analytics, and activity monitoring.</p>
        </div>

        {loading || !data ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <StatCard
                title="Total Users"
                value={data.totalUsers}
                subtitle={`Owners: ${data.materialOwners} | Collectors: ${data.individualCollectors}`}
                icon={<Users className="h-5 w-5" />}
              />
              <StatCard
                title="Recycling Companies"
                value={data.totalCompanies}
                subtitle={`Verified: ${data.verifiedCompanies} | Pending: ${data.pendingCompanyVerifications}`}
                icon={<Building2 className="h-5 w-5" />}
              />
              <StatCard
                title="Material Listings"
                value={data.totalMaterials}
                subtitle={`Available: ${data.availableMaterials}`}
                icon={<Package className="h-5 w-5" />}
              />
              <StatCard
                title="Collections & Requests"
                value={data.completedCollections}
                subtitle={`Pending: ${data.pendingRequests} | Volume: ${Number(data.totalRecycledQuantity).toLocaleString()} kg`}
                icon={<CheckCircle2 className="h-5 w-5" />}
              />
            </div>

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <BarChartCard
                title="Materials by Category"
                items={data.materialsByCategory.map((r) => ({ label: r.label, value: Number(r.count) }))}
              />
              <BarChartCard
                title="Materials by City"
                items={data.materialsByLocation.map((r) => ({ label: r.label, value: Number(r.count) }))}
              />
              <BarChartCard
                title="Collection Requests by Status"
                items={data.requestsByStatus.map((r) => ({ label: r.label.replace(/_/g, ' '), value: Number(r.count) }))}
              />
              <BarChartCard
                title="Monthly User Registrations"
                items={data.monthlyGrowth.map((r) => ({
                  label: r.period ?? r.month ?? '',
                  value: Number(r.usersCount ?? r.userscount ?? 0),
                }))}
              />
            </div>

            {!analyticsFocus && (
              <div className="card p-5">
                <h2 className="text-base font-bold text-slate-900 mb-4 flex items-center gap-2">
                  <ShieldCheck className="h-5 w-5 text-forest-700" /> Recent Platform Activity
                </h2>
                {data.recentActivity.length === 0 ? (
                  <p className="text-sm text-slate-500">No audit activity recorded yet.</p>
                ) : (
                  <div className="divide-y divide-slate-100 text-sm">
                    {data.recentActivity.map((act) => (
                      <div key={act.id} className="flex flex-wrap items-center justify-between gap-2 py-2.5">
                        <div>
                          <span className="font-semibold text-slate-900">{act.action.replace(/_/g, ' ')}</span>
                          <span className="text-slate-600"> &mdash; {act.summary}</span>
                        </div>
                        <span className="text-xs text-slate-400">
                          {act.actorEmail ?? act.actoremail ?? 'System'}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </>
        )}
      </div>
    </DashboardLayout>
  );
};
