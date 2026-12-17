import React, { useEffect, useState } from 'react';
import { FileText } from 'lucide-react';
import { adminApi } from '../../../api/services';
import { extractApiError, resolveFileUrl } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { Company, PagedResponse } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { EmptyState, LoadingSpinner, Modal, Pagination, StatusBadge } from '../../../components/common/UI';

export const AdminCompaniesPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<Company> | null>(null);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const [rejectTarget, setRejectTarget] = useState<Company | null>(null);
  const [rejectReason, setRejectReason] = useState('');

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await adminApi.getCompanies({ status: statusFilter || undefined, page: targetPage, pageSize: 15 });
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

  const review = async (companyId: number, status: string, reason?: string) => {
    try {
      await adminApi.reviewCompany(companyId, status, reason);
      showToast(`Company status updated to ${status}`, 'success');
      setRejectTarget(null);
      setRejectReason('');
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
            <h1 className="text-2xl font-bold text-slate-900">Recycling Company Verification</h1>
            <p className="text-sm text-slate-500">Inspect uploaded documents and approve, reject, or suspend recycling companies.</p>
          </div>
          <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }} className="input-field w-48">
            <option value="">All Verification Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="UNDER_REVIEW">Under Review</option>
            <option value="VERIFIED">Verified</option>
            <option value="REJECTED">Rejected</option>
            <option value="SUSPENDED">Suspended</option>
          </select>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : !data || data.items.length === 0 ? (
          <EmptyState title="No recycling companies found" description="Registered recycling companies awaiting review will appear here." />
        ) : (
          <div className="space-y-4">
            {data.items.map((c) => (
              <div key={c.id} className="card p-5 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2.5">
                      <h3 className="text-base font-bold text-slate-900">{c.companyName}</h3>
                      <StatusBadge status={c.verificationStatus} />
                    </div>
                    <p className="mt-1 text-xs text-slate-600">
                      Reg #: <strong>{c.registrationNumber}</strong> &bull; {c.city} &bull; {c.contactEmail} &bull; {c.phoneNumber}
                    </p>
                    <p className="mt-1 text-xs text-slate-500">{c.businessAddress}</p>
                    {c.rejectionReason && (
                      <p className="mt-2 text-xs text-red-700 font-medium">Reason: {c.rejectionReason}</p>
                    )}
                  </div>

                  <div className="flex flex-wrap gap-2">
                    {c.verificationStatus === 'PENDING' && (
                      <button onClick={() => review(c.id, 'UNDER_REVIEW')} className="btn-secondary px-3 py-1.5 text-xs">
                        Mark Under Review
                      </button>
                    )}
                    {c.verificationStatus !== 'VERIFIED' && (
                      <button onClick={() => review(c.id, 'VERIFIED')} className="btn-primary px-3 py-1.5 text-xs">
                        Approve
                      </button>
                    )}
                    {c.verificationStatus !== 'REJECTED' && (
                      <button onClick={() => setRejectTarget(c)} className="btn-danger px-3 py-1.5 text-xs">
                        Reject
                      </button>
                    )}
                    {c.verificationStatus === 'VERIFIED' && (
                      <button onClick={() => review(c.id, 'SUSPENDED', 'Suspended by administrator')} className="btn-danger px-3 py-1.5 text-xs">
                        Suspend
                      </button>
                    )}
                  </div>
                </div>

                {c.documents && c.documents.length > 0 && (
                  <div className="border-t border-slate-100 pt-3">
                    <p className="text-xs font-semibold text-slate-500 mb-2">Uploaded Verification Documents:</p>
                    <div className="flex flex-wrap gap-2">
                      {c.documents.map((doc) => (
                        <a
                          key={doc.id}
                          href={resolveFileUrl(`/api/files/company-docs/${doc.storedFilename}`)}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-forest-700 hover:bg-forest-50"
                        >
                          <FileText className="h-3.5 w-3.5" />
                          {doc.documentType}: {doc.originalFilename}
                        </a>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            ))}
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        )}
      </div>

      <Modal open={!!rejectTarget} onClose={() => setRejectTarget(null)} title={`Reject ${rejectTarget?.companyName || 'Company'}`}>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (rejectTarget) review(rejectTarget.id, 'REJECTED', rejectReason);
          }}
          className="space-y-4"
        >
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Rejection Reason (shown to company)</label>
            <textarea
              rows={3}
              required
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
              placeholder="Explain missing or invalid registration documents..."
              className="input-field"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setRejectTarget(null)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-danger">Confirm Rejection</button>
          </div>
        </form>
      </Modal>
    </DashboardLayout>
  );
};
