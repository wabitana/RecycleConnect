import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowLeft,
  Calendar,
  Flag,
  MapPin,
  Package,
  Scale,
  User as UserIcon,
} from 'lucide-react';
import { ecosystemApi, materialApi, reportApi, requestApi } from '../../api/services';
import { extractApiError, resolveFileUrl } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { Material } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { ErrorState, LoadingSpinner, Modal, StatusBadge } from '../../components/common/UI';
import { Bookmark, ShieldCheck, Star } from 'lucide-react';

export const MaterialDetailsPage: React.FC = () => {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [material, setMaterial] = useState<Material | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [activeImage, setActiveImage] = useState(0);

  const [requestedQuantity, setRequestedQuantity] = useState('');
  const [proposedPrice, setProposedPrice] = useState('');
  const [requestType, setRequestType] = useState<'PURCHASE' | 'COLLECTION'>('PURCHASE');
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [reportOpen, setReportOpen] = useState(false);
  const [reportReason, setReportReason] = useState('');
  const [reportDetails, setReportDetails] = useState('');
  const [passport, setPassport] = useState<Record<string, unknown> | null>(null);
  const [ownerRating, setOwnerRating] = useState<{ average_rating?: number; review_count?: number } | null>(null);
  const [passportModal, setPassportModal] = useState(false);
  const [originSource, setOriginSource] = useState('');
  const [compositionDetails, setCompositionDetails] = useState('');

  const loadMaterial = async () => {
    setLoading(true);
    setError(null);
    try {
      const m = await materialApi.getById(Number(id));
      setMaterial(m);
      setRequestedQuantity(String(m.availableQuantity));
      setProposedPrice(String(m.expectedPrice));
      if (m.pricingType === 'FREE') setRequestType('COLLECTION');
      ecosystemApi.getPassport(m.id).then((p) => {
        setPassport(p);
        setOriginSource(String(p.origin_source || ''));
        setCompositionDetails(String(p.composition_details || ''));
      }).catch(() => {});
      ecosystemApi.getUserReviews(m.ownerId).then((r) => setOwnerRating(r.summary as { average_rating?: number; review_count?: number })).catch(() => {});
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMaterial();
  }, [id]);

  const handleRequestSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!material) return;
    setSubmitting(true);
    try {
      await requestApi.create({
        materialId: material.id,
        requestedQuantity: Number(requestedQuantity),
        proposedPrice: Number(proposedPrice || 0),
        currency: material.currency,
        requestType,
        message,
      });
      showToast('Collection request submitted successfully!', 'success');
      if (user?.role === 'RECYCLING_COMPANY') {
        navigate('/dashboard/company/requests');
      } else {
        navigate('/dashboard/collector/requests');
      }
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleReportSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!material) return;
    try {
      await reportApi.submit({
        targetType: 'MATERIAL',
        targetId: material.id,
        reason: reportReason,
        details: reportDetails,
      });
      showToast('Report submitted for administrator review.', 'success');
      setReportOpen(false);
      setReportReason('');
      setReportDetails('');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const canSubmitRequest =
    user &&
    (user.role === 'INDIVIDUAL_COLLECTOR' || user.role === 'RECYCLING_COMPANY') &&
    material &&
    material.ownerId !== user.id;

  const isUnverifiedCompany =
    user?.role === 'RECYCLING_COMPANY' && user.companyVerificationStatus !== 'VERIFIED';

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="flex-1 mx-auto w-full max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
        <Link to="/materials" className="inline-flex items-center gap-1.5 text-sm font-medium text-forest-700 hover:underline mb-6">
          <ArrowLeft className="h-4 w-4" /> Back to Materials
        </Link>

        {loading ? (
          <LoadingSpinner label="Loading material details..." />
        ) : error || !material ? (
          <ErrorState message={error || 'Material not found'} onRetry={loadMaterial} />
        ) : (
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
            <div className="lg:col-span-2 space-y-6">
              {/* Image Gallery */}
              <div className="card overflow-hidden">
                <div className="h-72 sm:h-96 bg-forest-50 flex items-center justify-center">
                  {material.images && material.images.length > 0 ? (
                    <img
                      src={resolveFileUrl(material.images[activeImage]?.url)}
                      alt={material.title}
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="flex flex-col items-center text-forest-600/70">
                      <Package className="h-14 w-14 mb-2" />
                      <span className="text-sm font-medium">{material.categoryName}</span>
                    </div>
                  )}
                </div>
                {material.images && material.images.length > 1 && (
                  <div className="flex gap-2 p-3 border-t border-slate-200 overflow-x-auto">
                    {material.images.map((img, idx) => (
                      <button
                        key={img.id}
                        onClick={() => setActiveImage(idx)}
                        className={`h-16 w-20 rounded-lg overflow-hidden border-2 shrink-0 ${
                          idx === activeImage ? 'border-forest-600' : 'border-transparent'
                        }`}
                      >
                        <img src={resolveFileUrl(img.url)} alt="" className="h-full w-full object-cover" />
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Details */}
              <div className="card p-6 space-y-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <span className="text-xs font-semibold uppercase tracking-wider text-forest-700">
                      {material.categoryName}
                    </span>
                    <h1 className="mt-1 text-2xl font-bold text-slate-900">{material.title}</h1>
                  </div>
                  <StatusBadge status={material.availabilityStatus} />
                </div>

                <p className="text-sm leading-relaxed text-slate-700 whitespace-pre-line">{material.description}</p>

                <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 border-t border-slate-200 pt-5 text-sm">
                  <div>
                    <p className="text-xs text-slate-500">Available / Total</p>
                    <p className="font-semibold text-slate-900 flex items-center gap-1 mt-0.5">
                      <Scale className="h-4 w-4 text-forest-600" />
                      {material.availableQuantity} / {material.quantity} {material.unit}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-slate-500">Quality & Condition</p>
                    <p className="font-semibold text-slate-900 mt-0.5">
                      {material.quality.replace(/_/g, ' ')} • {material.condition.replace(/_/g, ' ')}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-slate-500">Pricing</p>
                    <p className="font-semibold text-forest-700 mt-0.5">
                      {material.pricingType === 'FREE'
                        ? 'Free / Donation'
                        : `${Number(material.expectedPrice).toLocaleString()} ${material.currency} (${material.pricingType.replace(/_/g, ' ')})`}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-slate-500">Location</p>
                    <p className="font-medium text-slate-800 flex items-center gap-1 mt-0.5">
                      <MapPin className="h-4 w-4 text-forest-600" />
                      {material.city}{material.region ? `, ${material.region}` : ''}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-slate-500">Published Date</p>
                    <p className="font-medium text-slate-800 flex items-center gap-1 mt-0.5">
                      <Calendar className="h-4 w-4 text-forest-600" />
                      {new Date(material.createdAt).toLocaleDateString()}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-slate-500">Material Owner</p>
                    <p className="font-medium text-slate-800 flex items-center gap-1 mt-0.5">
                      <UserIcon className="h-4 w-4 text-forest-600" />
                      {material.ownerName}
                    </p>
                  </div>
                </div>

                {material.collectionInstructions && (
                  <div className="rounded-lg bg-forest-50 border border-forest-100 p-4">
                    <h3 className="text-xs font-semibold uppercase tracking-wider text-forest-800">
                      Collection Requirements & Instructions
                    </h3>
                    <p className="mt-1 text-sm text-forest-900">{material.collectionInstructions}</p>
                  </div>
                )}

                {user && (
                  <div className="pt-2 flex flex-wrap items-center justify-between gap-2">
                    <button
                      onClick={async () => {
                        await ecosystemApi.addWatchlist(material.id);
                        showToast('Saved to your Watchlist!', 'success');
                      }}
                      className="btn-secondary px-3 py-1.5 text-xs"
                    >
                      <Bookmark className="h-3.5 w-3.5" /> Save to Watchlist
                    </button>
                    <button onClick={() => setReportOpen(true)} className="text-xs text-slate-500 hover:text-red-600 inline-flex items-center gap-1">
                      <Flag className="h-3.5 w-3.5" /> Report Listing
                    </button>
                  </div>
                )}

                {passport && (
                  <div className="rounded-xl border border-emerald-200 bg-emerald-50/40 p-4 space-y-2">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <ShieldCheck className="h-4 w-4 text-emerald-700" />
                        <span className="text-xs font-bold uppercase tracking-wider text-emerald-900">
                          Digital Resource Passport ({String(passport.passport_code)})
                        </span>
                      </div>
                      {ownerRating && Number(ownerRating.review_count || 0) > 0 && (
                        <span className="inline-flex items-center gap-1 text-xs font-semibold text-amber-700">
                          <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-500" />
                          {String(ownerRating.average_rating)} ({String(ownerRating.review_count)} reviews)
                        </span>
                      )}
                    </div>
                    <p className="text-xs text-slate-700">
                      <strong>Origin:</strong> {String(passport.origin_source)} &bull; <strong>Composition:</strong> {String(passport.composition_details)}
                    </p>
                    <p className="text-xs text-emerald-800 font-medium">
                      Est. Impact: {String(passport.estimated_co2_saved_kg)} kg CO₂ avoided &bull; {String(passport.estimated_water_saved_l)} L water saved &bull; Deconstructability: {String(passport.deconstructability_score)}/100
                    </p>
                    {user?.id === material.ownerId && (
                      <button onClick={() => setPassportModal(true)} className="text-xs font-semibold text-forest-700 underline">
                        Update Digital Passport
                      </button>
                    )}
                  </div>
                )}
              </div>
            </div>

            {/* Request Sidebar */}
            <div className="space-y-4">
              <div className="card p-6">
                <h2 className="text-lg font-bold text-slate-900">Request Material</h2>
                <p className="mt-1 text-xs text-slate-500">
                  Available inventory: <strong>{material.availableQuantity} {material.unit}</strong>
                </p>

                {!user ? (
                  <div className="mt-5 space-y-3">
                    <p className="text-sm text-slate-600">
                      Please sign in as an Individual Collector or Verified Recycling Company to submit a purchase or collection request.
                    </p>
                    <Link to="/login" state={{ from: `/materials/${material.id}` }} className="btn-primary w-full">
                      Sign In to Request
                    </Link>
                  </div>
                ) : isUnverifiedCompany ? (
                  <div className="mt-5 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
                    <div className="flex items-start gap-2">
                      <AlertTriangle className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
                      <div>
                        <p className="font-semibold">Company Verification Required</p>
                        <p className="mt-1 text-xs">
                          Your recycling company status is currently <strong>{user.companyVerificationStatus}</strong>. Upload verification documents and await administrator approval before requesting materials.
                        </p>
                        <Link to="/dashboard/company/profile" className="mt-2 inline-block text-xs font-semibold text-forest-700 underline">
                          Go to Verification Profile
                        </Link>
                      </div>
                    </div>
                  </div>
                ) : canSubmitRequest ? (
                  <form onSubmit={handleRequestSubmit} className="mt-5 space-y-4">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Request Type</label>
                      <select
                        value={requestType}
                        onChange={(e) => setRequestType(e.target.value as 'PURCHASE' | 'COLLECTION')}
                        className="input-field"
                      >
                        <option value="PURCHASE">Purchase Request</option>
                        <option value="COLLECTION">Collection / Pickup Request</option>
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">
                        Requested Quantity ({material.unit})
                      </label>
                      <input
                        type="number"
                        step="0.01"
                        min="0.01"
                        max={material.availableQuantity}
                        required
                        value={requestedQuantity}
                        onChange={(e) => setRequestedQuantity(e.target.value)}
                        className="input-field"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">
                        Proposed Total Price ({material.currency})
                      </label>
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        required
                        value={proposedPrice}
                        onChange={(e) => setProposedPrice(e.target.value)}
                        className="input-field"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Message to Owner</label>
                      <textarea
                        rows={3}
                        placeholder="Share preferred pickup schedule, transport details, or questions..."
                        value={message}
                        onChange={(e) => setMessage(e.target.value)}
                        className="input-field"
                      />
                    </div>
                    <button
                      type="submit"
                      disabled={submitting || material.availableQuantity <= 0}
                      className="btn-primary w-full"
                    >
                      {submitting ? 'Submitting...' : 'Submit Request'}
                    </button>
                  </form>
                ) : (
                  <p className="mt-4 text-sm text-slate-600">
                    {material.ownerId === user.id
                      ? 'You own this listing. Manage incoming requests from your Material Owner dashboard.'
                      : 'Requests can only be submitted by Collector or Verified Recycling Company accounts.'}
                  </p>
                )}
              </div>
            </div>
          </div>
        )}
      </main>

      <Modal open={passportModal} onClose={() => setPassportModal(false)} title="Update Digital Resource Passport">
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!material) return;
            const updated = await ecosystemApi.savePassport(material.id, {
              originSource,
              compositionDetails,
              contaminationLevel: 'LOW',
              deconstructabilityScore: 90,
              hazardousFree: true,
            });
            setPassport(updated);
            setPassportModal(false);
            showToast('Digital Resource Passport saved!', 'success');
          }}
          className="space-y-4"
        >
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Material Origin / Facility</label>
            <input type="text" required value={originSource} onChange={(e) => setOriginSource(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Composition &amp; Grade Breakdown</label>
            <textarea rows={3} required value={compositionDetails} onChange={(e) => setCompositionDetails(e.target.value)} className="input-field" />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setPassportModal(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Save Passport</button>
          </div>
        </form>
      </Modal>

      <Modal open={reportOpen} onClose={() => setReportOpen(false)} title="Report Material Listing">
        <form onSubmit={handleReportSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Reason</label>
            <input
              type="text"
              required
              placeholder="e.g., Prohibited hazardous material, misleading quantity"
              value={reportReason}
              onChange={(e) => setReportReason(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Details</label>
            <textarea
              rows={3}
              required
              value={reportDetails}
              onChange={(e) => setReportDetails(e.target.value)}
              className="input-field"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReportOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-danger">Submit Report</button>
          </div>
        </form>
      </Modal>
      <Footer />
    </div>
  );
};
