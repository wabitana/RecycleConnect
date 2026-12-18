import React, { useEffect, useState } from 'react';
import { Check, Handshake, Send, X } from 'lucide-react';
import { ecosystemApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { MaterialRequest } from '../../types';
import { LoadingSpinner, Modal, StatusBadge } from '../common/UI';

interface CounterOfferModalProps {
  request: MaterialRequest | null;
  onClose: () => void;
  onUpdated?: () => void;
}

export const CounterOfferModal: React.FC<CounterOfferModalProps> = ({ request, onClose, onUpdated }) => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [offers, setOffers] = useState<Array<Record<string, unknown>>>([]);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [price, setPrice] = useState('');
  const [qty, setQty] = useState('');
  const [note, setNote] = useState('');

  const loadOffers = async (reqId: number) => {
    setLoading(true);
    try {
      const list = await ecosystemApi.getCounterOffers(reqId);
      setOffers(list);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (request) {
      setPrice(String(request.proposedPrice || 0));
      setQty(String(request.requestedQuantity || 1));
      setNote('');
      loadOffers(request.id);
    }
  }, [request]);

  const handlePropose = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!request) return;
    setSubmitting(true);
    try {
      await ecosystemApi.createCounterOffer(request.id, {
        proposedPrice: Number(price),
        proposedQuantity: Number(qty),
        note: note.trim(),
      });
      showToast('Counter-offer sent to counterparty', 'success');
      setNote('');
      await loadOffers(request.id);
      onUpdated?.();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRespond = async (offerId: number, action: 'accept' | 'reject') => {
    if (!request) return;
    try {
      await ecosystemApi.respondCounterOffer(offerId, action);
      showToast(`Counter-offer ${action === 'accept' ? 'accepted' : 'rejected'}`, 'success');
      await loadOffers(request.id);
      onUpdated?.();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <Modal open={!!request} onClose={onClose} title={`Negotiate Terms: ${request?.materialTitle || ''}`}>
      {request && (
        <div className="space-y-4">
          <div className="rounded-lg bg-slate-50 border border-slate-200 p-3 text-xs text-slate-600 flex flex-wrap gap-4">
            <span>Current Price: <strong>{request.proposedPrice} {request.currency}</strong></span>
            <span>Quantity: <strong>{request.requestedQuantity} {request.materialUnit}</strong></span>
            <span>Status: <StatusBadge status={request.status} /></span>
          </div>

          <form onSubmit={handlePropose} className="space-y-3 border border-slate-200 rounded-xl p-4 bg-white">
            <h4 className="text-sm font-bold text-slate-800 flex items-center gap-1.5">
              <Handshake className="h-4 w-4 text-forest-700" /> Propose New Counter-Offer
            </h4>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Proposed Price ({request.currency})</label>
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  required
                  value={price}
                  onChange={(e) => setPrice(e.target.value)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Proposed Quantity ({request.materialUnit})</label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  required
                  value={qty}
                  onChange={(e) => setQty(e.target.value)}
                  className="input-field"
                />
              </div>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Terms / Logistics Note</label>
              <input
                type="text"
                placeholder="e.g. Bulk pickup with own truck within 48 hours"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                className="input-field"
              />
            </div>
            <button type="submit" disabled={submitting} className="btn-primary text-xs px-4 py-2">
              <Send className="h-3.5 w-3.5" /> {submitting ? 'Sending...' : 'Send Counter-Offer'}
            </button>
          </form>

          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-2">Offer History</h4>
            {loading ? (
              <LoadingSpinner label="Loading negotiation history..." />
            ) : offers.length === 0 ? (
              <p className="text-xs text-slate-500 py-3 text-center border border-dashed border-slate-200 rounded-lg">
                No counter-offers exchanged yet.
              </p>
            ) : (
              <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
                {offers.map((o) => {
                  const id = Number(o.id);
                  const proposerId = Number(o.proposer_id);
                  const status = String(o.status || 'PENDING');
                  const isMine = user?.id === proposerId;
                  return (
                    <div key={id} className="rounded-lg border border-slate-200 p-3 text-xs flex flex-wrap items-center justify-between gap-2 bg-slate-50/70">
                      <div>
                        <div className="font-semibold text-slate-900">
                          {String(o.proposer_name || 'Participant')} proposed {String(o.proposed_price)} {request.currency} for {String(o.proposed_quantity)} {request.materialUnit}
                        </div>
                        {Boolean(o.note) && <p className="text-slate-600 mt-0.5">&ldquo;{String(o.note)}&rdquo;</p>}
                        <div className="text-[11px] text-slate-400 mt-0.5">
                          {o.created_at ? new Date(String(o.created_at)).toLocaleString() : ''}
                        </div>
                      </div>
                      <div className="flex items-center gap-1.5">
                        <StatusBadge status={status} />
                        {status === 'PENDING' && !isMine && (
                          <>
                            <button
                              type="button"
                              onClick={() => handleRespond(id, 'accept')}
                              className="btn-primary px-2 py-1 text-[11px]"
                              title="Accept offer"
                            >
                              <Check className="h-3 w-3" /> Accept
                            </button>
                            <button
                              type="button"
                              onClick={() => handleRespond(id, 'reject')}
                              className="btn-danger px-2 py-1 text-[11px]"
                              title="Reject offer"
                            >
                              <X className="h-3 w-3" /> Reject
                            </button>
                          </>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
    </Modal>
  );
};
