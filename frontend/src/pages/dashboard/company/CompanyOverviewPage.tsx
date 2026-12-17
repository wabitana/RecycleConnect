import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Building2, CheckCircle2, ClipboardList, Clock, ShieldCheck } from 'lucide-react';
import { companyApi, requestApi } from '../../../api/services';
import type { Company, MaterialRequest } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, StatCard, StatusBadge } from '../../../components/common/UI';

export const CompanyOverviewPage: React.FC = () => {
  const [company, setCompany] = useState<Company | null>(null);
  const [requests, setRequests] = useState<MaterialRequest[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([companyApi.getMe(), requestApi.getMyRequests({ page: 1, pageSize: 50 })])
      .then(([comp, reqRes]) => {
        setCompany(comp);
        setRequests(reqRes.items);
      })
      .finally(() => setLoading(false));
  }, []);

  const pending = requests.filter((r) => r.status === 'PENDING').length;
  const accepted = requests.filter((r) => ['ACCEPTED', 'READY_FOR_COLLECTION'].includes(r.status)).length;
  const completed = requests.filter((r) => r.status === 'COMPLETED').length;

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{company?.companyName || 'Recycling Company Dashboard'}</h1>
            <p className="text-sm text-slate-500">Manage verification documents, bulk requests, and collection operations.</p>
          </div>
          {company && <StatusBadge status={company.verificationStatus} />}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            {company && company.verificationStatus !== 'VERIFIED' && (
              <div className={`rounded-xl border p-4 flex items-start gap-3 ${
                company.verificationStatus === 'REJECTED' || company.verificationStatus === 'SUSPENDED'
                  ? 'border-red-200 bg-red-50 text-red-900'
                  : 'border-amber-200 bg-amber-50 text-amber-900'
              }`}>
                <AlertTriangle className="h-5 w-5 shrink-0 mt-0.5" />
                <div className="text-sm">
                  <p className="font-bold">Verification Status: {company.verificationStatus.replace(/_/g, ' ')}</p>
                  <p className="mt-1">
                    {company.verificationStatus === 'REJECTED'
                      ? `Reason: ${company.rejectionReason || 'Please review your documents and contact support.'}`
                      : 'Only verified recycling companies can submit bulk material collection requests. Please upload your business license and await administrator review.'}
                  </p>
                  <Link to="/dashboard/company/profile" className="mt-2 inline-block font-semibold underline">
                    Manage Company Profile &amp; Documents
                  </Link>
                </div>
              </div>
            )}

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <StatCard title="Verification" value={company?.verificationStatus || 'PENDING'} icon={<ShieldCheck className="h-5 w-5" />} />
              <StatCard title="Total Bulk Requests" value={requests.length} icon={<ClipboardList className="h-5 w-5" />} />
              <StatCard title="Pending / Accepted" value={`${pending} / ${accepted}`} icon={<Clock className="h-5 w-5" />} />
              <StatCard title="Completed Collections" value={completed} icon={<CheckCircle2 className="h-5 w-5" />} />
            </div>

            <div className="card p-5 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <Building2 className="h-6 w-6 text-forest-700" />
                <div>
                  <h2 className="text-base font-bold text-slate-900">Ready to source bulk recyclable materials?</h2>
                  <p className="text-xs text-slate-500">Filter materials by minimum quantity, quality grade, and city.</p>
                </div>
              </div>
              <Link to="/materials" className="btn-primary">Discover Materials</Link>
            </div>
          </>
        )}
      </div>
    </DashboardLayout>
  );
};
