import React, { useEffect } from 'react';
import { createPortal } from 'react-dom';
import { AlertCircle, ChevronLeft, ChevronRight, Inbox, Loader2, X } from 'lucide-react';

export const LoadingSpinner: React.FC<{ label?: string }> = ({ label = 'Loading...' }) => (
  <div className="flex flex-col items-center justify-center py-14 text-slate-500">
    <div className="relative flex h-12 w-12 items-center justify-center mb-3">
      <div className="absolute inset-0 rounded-full border-2 border-forest-100" />
      <Loader2 className="h-9 w-9 animate-spin text-forest-600" />
    </div>
    <p className="text-sm font-medium tracking-tight">{label}</p>
  </div>
);

export const EmptyState: React.FC<{
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ title, description, action }) => (
  <div className="card flex flex-col items-center justify-center px-6 py-12 text-center">
    <div className="mb-3 rounded-full bg-forest-50 p-3 text-forest-600">
      <Inbox className="h-6 w-6" />
    </div>
    <h3 className="text-base font-semibold text-slate-900">{title}</h3>
    <p className="mt-1 max-w-md text-sm text-slate-500">{description}</p>
    {action && <div className="mt-4">{action}</div>}
  </div>
);

export const ErrorState: React.FC<{ message: string; onRetry?: () => void }> = ({ message, onRetry }) => (
  <div className="rounded-xl border border-red-200 bg-red-50 p-6 text-center">
    <AlertCircle className="mx-auto mb-2 h-7 w-7 text-red-600" />
    <p className="text-sm font-medium text-red-900">{message}</p>
    {onRetry && (
      <button onClick={onRetry} className="mt-3 btn-secondary text-xs">
        Try Again
      </button>
    )}
  </div>
);

const BADGE_STYLES: Record<string, string> = {
  AVAILABLE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PARTIALLY_RESERVED: 'bg-amber-50 text-amber-700 border-amber-200',
  RESERVED: 'bg-blue-50 text-blue-700 border-blue-200',
  COMPLETED: 'bg-emerald-100 text-emerald-800 border-emerald-300',
  INACTIVE: 'bg-slate-100 text-slate-600 border-slate-200',
  REMOVED: 'bg-red-50 text-red-700 border-red-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  UNDER_REVIEW: 'bg-blue-50 text-blue-700 border-blue-200',
  VERIFIED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  ACCEPTED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  READY_FOR_COLLECTION: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  REJECTED: 'bg-red-50 text-red-700 border-red-200',
  CANCELLED: 'bg-slate-100 text-slate-600 border-slate-200',
  SUSPENDED: 'bg-red-50 text-red-700 border-red-200',
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  OPEN: 'bg-amber-50 text-amber-700 border-amber-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  DISMISSED: 'bg-slate-100 text-slate-600 border-slate-200',
};

export const StatusBadge: React.FC<{ status: string }> = ({ status }) => {
  const style = BADGE_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${style}`}>
      {status.replace(/_/g, ' ')}
    </span>
  );
};

export const StatCard: React.FC<{
  title: string;
  value: string | number;
  subtitle?: string;
  icon: React.ReactNode;
}> = ({ title, value, subtitle, icon }) => (
  <div className="card-interactive p-5">
    <div className="flex items-start justify-between gap-3">
      <div>
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{title}</p>
        <p className="mt-2 font-display text-2xl font-bold text-slate-900">{value}</p>
        {subtitle && <p className="mt-1 text-xs text-slate-500">{subtitle}</p>}
      </div>
      <div className="rounded-xl bg-gradient-to-br from-forest-50 to-emerald-50 p-2.5 text-forest-700 ring-1 ring-forest-100">
        {icon}
      </div>
    </div>
  </div>
);

export const Pagination: React.FC<{
  page: number;
  totalPages: number;
  onPageChange: (page: number) => void;
}> = ({ page, totalPages, onPageChange }) => {
  if (totalPages <= 1) return null;
  return (
    <div className="flex items-center justify-between border-t border-slate-200 pt-4">
      <p className="text-sm text-slate-600">
        Page <span className="font-semibold">{page}</span> of <span className="font-semibold">{totalPages}</span>
      </p>
      <div className="flex items-center gap-2">
        <button
          disabled={page <= 1}
          onClick={() => onPageChange(page - 1)}
          className="btn-secondary px-3 py-1.5 text-xs"
        >
          <ChevronLeft className="h-4 w-4" /> Previous
        </button>
        <button
          disabled={page >= totalPages}
          onClick={() => onPageChange(page + 1)}
          className="btn-secondary px-3 py-1.5 text-xs"
        >
          Next <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
};

export const Modal: React.FC<{
  open: boolean;
  onClose: () => void;
  title: string;
  size?: 'md' | 'lg' | 'xl' | 'full';
  children: React.ReactNode;
}> = ({ open, onClose, title, size = 'md', children }) => {
  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const isFull = size === 'full';
  const widthClass =
    size === 'full'
      ? 'w-screen h-screen max-w-none max-h-none rounded-none border-0 flex flex-col'
      : size === 'xl'
        ? 'w-full max-w-4xl rounded-2xl max-h-[92vh] flex flex-col'
        : size === 'lg'
          ? 'w-full max-w-2xl rounded-2xl max-h-[92vh] flex flex-col'
          : 'w-full max-w-lg rounded-2xl max-h-[90vh] flex flex-col';

  const modalContent = (
    <div
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className={`fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/55 backdrop-blur-md ${
        isFull ? 'p-0' : 'p-4'
      }`}
    >
      <div className={`bg-white shadow-2xl border border-slate-200 overflow-hidden ${widthClass}`}>
        <div className="flex items-center justify-between border-b border-slate-200 bg-white px-6 py-4 shrink-0">
          <h3 className="text-lg font-bold text-slate-900">{title}</h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700 transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className={`flex-1 overflow-y-auto ${isFull ? 'p-6 sm:p-8' : 'p-5'}`}>
          <div className={isFull ? 'mx-auto w-full max-w-4xl' : ''}>{children}</div>
        </div>
      </div>
    </div>
  );

  return typeof document !== 'undefined' ? createPortal(modalContent, document.body) : modalContent;
};

export const ConfirmDialog: React.FC<{
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  danger?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}> = ({ open, title, message, confirmLabel = 'Confirm', danger = false, onConfirm, onCancel }) => (
  <Modal open={open} onClose={onCancel} title={title}>
    <p className="text-sm text-slate-600">{message}</p>
    <div className="mt-5 flex justify-end gap-3">
      <button onClick={onCancel} className="btn-secondary">Cancel</button>
      <button onClick={onConfirm} className={danger ? 'btn-danger' : 'btn-primary'}>
        {confirmLabel}
      </button>
    </div>
  </Modal>
);

export const BarChartCard: React.FC<{
  title: string;
  items: Array<{ label: string; value: number }>;
}> = ({ title, items }) => {
  const max = Math.max(1, ...items.map((i) => i.value));
  return (
    <div className="card p-5">
      <h3 className="text-sm font-semibold text-slate-900 mb-4">{title}</h3>
      {items.length === 0 ? (
        <p className="text-sm text-slate-500">No data recorded yet.</p>
      ) : (
        <div className="space-y-3">
          {items.map((item) => (
            <div key={item.label}>
              <div className="flex justify-between text-xs font-medium text-slate-700 mb-1">
                <span className="truncate pr-2">{item.label}</span>
                <span>{item.value}</span>
              </div>
              <div className="h-2.5 w-full rounded-full bg-slate-100 overflow-hidden">
                <div
                  className="h-full rounded-full bg-forest-600 transition-all"
                  style={{ width: `${Math.max(4, Math.round((item.value / max) * 100))}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
