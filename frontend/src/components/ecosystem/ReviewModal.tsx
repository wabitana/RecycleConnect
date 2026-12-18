import React, { useState } from 'react';
import { Star } from 'lucide-react';
import { ecosystemApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { Modal } from '../common/UI';

interface ReviewModalProps {
  open: boolean;
  transactionId: number | null;
  subjectTitle: string;
  counterpartyName: string;
  onClose: () => void;
  onSubmitted?: () => void;
}

export const ReviewModal: React.FC<ReviewModalProps> = ({
  open,
  transactionId,
  subjectTitle,
  counterpartyName,
  onClose,
  onSubmitted,
}) => {
  const { showToast } = useToast();
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!transactionId) return;
    setSubmitting(true);
    try {
      await ecosystemApi.submitReview({
        transactionId,
        rating,
        comment: comment.trim(),
      });
      showToast('Review submitted — thank you for building platform trust!', 'success');
      setComment('');
      setRating(5);
      onSubmitted?.();
      onClose();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal open={open} onClose={onClose} title={`Rate Partner: ${counterpartyName}`}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <p className="text-xs text-slate-500">
          Transaction: <strong className="text-slate-800">{subjectTitle}</strong>
        </p>
        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-2">Rating</label>
          <div className="flex items-center gap-2">
            {[1, 2, 3, 4, 5].map((star) => (
              <button
                key={star}
                type="button"
                onClick={() => setRating(star)}
                className="p-1 rounded-lg hover:bg-amber-50 transition-colors"
                aria-label={`Rate ${star} stars`}
              >
                <Star
                  className={`h-7 w-7 ${star <= rating ? 'fill-amber-400 text-amber-400' : 'text-slate-300'}`}
                />
              </button>
            ))}
            <span className="ml-2 text-sm font-semibold text-slate-700">{rating} / 5</span>
          </div>
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Review Comment</label>
          <textarea
            rows={3}
            placeholder="Share feedback on material accuracy, punctuality, communication, and weighing..."
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            className="input-field"
          />
        </div>
        <div className="flex justify-end gap-2">
          <button type="button" onClick={onClose} className="btn-secondary">Cancel</button>
          <button type="submit" disabled={submitting} className="btn-primary">
            {submitting ? 'Submitting...' : 'Submit Review'}
          </button>
        </div>
      </form>
    </Modal>
  );
};
