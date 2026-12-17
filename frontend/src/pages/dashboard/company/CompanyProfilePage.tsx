import React, { useEffect, useState } from 'react';
import { FileText, Upload } from 'lucide-react';
import { companyApi } from '../../../api/services';
import { extractApiError, resolveFileUrl } from '../../../api/client';
import { useAuth } from '../../../context/AuthContext';
import { useToast } from '../../../context/ToastContext';
import type { Company } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, StatusBadge } from '../../../components/common/UI';

export const CompanyProfilePage: React.FC = () => {
  const { refreshUser } = useAuth();
  const { showToast } = useToast();
  const [company, setCompany] = useState<Company | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [docType, setDocType] = useState('BUSINESS_LICENSE');
  const [docFile, setDocFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);

  const [form, setForm] = useState({
    companyName: '',
    registrationNumber: '',
    description: '',
    businessAddress: '',
    contactEmail: '',
    phoneNumber: '',
    website: '',
    city: '',
    region: '',
    country: 'Ethiopia',
    representativeName: '',
    representativeTitle: '',
  });

  const load = async () => {
    setLoading(true);
    try {
      const c = await companyApi.getMe();
      setCompany(c);
      setForm({
        companyName: c.companyName || '',
        registrationNumber: c.registrationNumber || '',
        description: c.description || '',
        businessAddress: c.businessAddress || '',
        contactEmail: c.contactEmail || '',
        phoneNumber: c.phoneNumber || '',
        website: c.website || '',
        city: c.city || '',
        region: c.region || '',
        country: c.country || 'Ethiopia',
        representativeName: c.representativeName || '',
        representativeTitle: c.representativeTitle || '',
      });
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const updated = await companyApi.updateMe(form);
      setCompany(updated);
      await refreshUser();
      showToast('Company profile updated', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!docFile) return;
    setUploading(true);
    try {
      await companyApi.uploadDocument(docType, docFile);
      showToast('Verification document uploaded', 'success');
      setDocFile(null);
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setUploading(false);
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Company Profile &amp; Verification</h1>
            <p className="text-sm text-slate-500">Keep organization details accurate and upload official verification documents.</p>
          </div>
          {company && <StatusBadge status={company.verificationStatus} />}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            <form onSubmit={handleSave} className="lg:col-span-2 card p-6 space-y-4">
              <h2 className="text-base font-bold text-slate-900">Organization Information</h2>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Company Name</label>
                  <input type="text" required value={form.companyName} onChange={(e) => setForm({ ...form, companyName: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Registration / TIN Number</label>
                  <input type="text" required value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Contact Email</label>
                  <input type="email" required value={form.contactEmail} onChange={(e) => setForm({ ...form, contactEmail: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                  <input type="text" required value={form.phoneNumber} onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                  <input type="text" required value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Website</label>
                  <input type="text" value={form.website} onChange={(e) => setForm({ ...form, website: e.target.value })} className="input-field" />
                </div>
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Business Address</label>
                  <input type="text" required value={form.businessAddress} onChange={(e) => setForm({ ...form, businessAddress: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Representative Name</label>
                  <input type="text" value={form.representativeName} onChange={(e) => setForm({ ...form, representativeName: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Representative Title</label>
                  <input type="text" value={form.representativeTitle} onChange={(e) => setForm({ ...form, representativeTitle: e.target.value })} className="input-field" />
                </div>
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Description</label>
                  <textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="input-field" />
                </div>
              </div>
              <div className="flex justify-end">
                <button type="submit" disabled={saving} className="btn-primary">
                  {saving ? 'Saving...' : 'Save Company Profile'}
                </button>
              </div>
            </form>

            <div className="card p-6 space-y-5">
              <h2 className="text-base font-bold text-slate-900">Verification Documents</h2>
              <form onSubmit={handleUpload} className="space-y-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Document Type</label>
                  <select value={docType} onChange={(e) => setDocType(e.target.value)} className="input-field">
                    <option value="BUSINESS_LICENSE">Business License</option>
                    <option value="TIN_CERTIFICATE">TIN Certificate</option>
                    <option value="ENVIRONMENTAL_PERMIT">Environmental Clearance</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">File (PDF, PNG, JPEG)</label>
                  <input
                    type="file"
                    accept="application/pdf,image/png,image/jpeg"
                    onChange={(e) => setDocFile(e.target.files?.[0] || null)}
                    className="block w-full text-xs text-slate-600 file:mr-3 file:rounded-lg file:border-0 file:bg-forest-50 file:px-3 file:py-2 file:text-xs file:font-semibold file:text-forest-700"
                  />
                </div>
                <button type="submit" disabled={!docFile || uploading} className="btn-primary w-full">
                  <Upload className="h-4 w-4" /> {uploading ? 'Uploading...' : 'Upload Document'}
                </button>
              </form>

              <div className="border-t border-slate-200 pt-4 space-y-2">
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">Uploaded Documents</p>
                {!company?.documents || company.documents.length === 0 ? (
                  <p className="text-xs text-slate-500">No documents uploaded yet.</p>
                ) : (
                  <ul className="space-y-2">
                    {company.documents.map((doc) => (
                      <li key={doc.id} className="flex items-center justify-between gap-2 rounded-lg border border-slate-200 p-2.5 text-xs">
                        <div className="flex items-center gap-2 min-w-0">
                          <FileText className="h-4 w-4 text-forest-700 shrink-0" />
                          <div className="truncate">
                            <p className="font-semibold text-slate-800 truncate">{doc.originalFilename}</p>
                            <p className="text-[11px] text-slate-500">{doc.documentType}</p>
                          </div>
                        </div>
                        <a
                          href={resolveFileUrl(`/api/files/company-docs/${doc.storedFilename}`)}
                          target="_blank"
                          rel="noreferrer"
                          className="font-semibold text-forest-700 hover:underline shrink-0"
                        >
                          View
                        </a>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
