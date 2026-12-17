import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import { notificationApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import type { NotificationItem } from '../../types';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { EmptyState, LoadingSpinner } from '../../components/common/UI';

export const NotificationsPage: React.FC = () => {
  const { showToast } = useToast();
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const res = await notificationApi.list(50);
      setItems(res.items);
      setUnreadCount(res.unreadCount);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const markRead = async (id: number) => {
    await notificationApi.markRead(id);
    setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
    setUnreadCount((c) => Math.max(0, c - 1));
  };

  const markAllRead = async () => {
    await notificationApi.markAllRead();
    setItems((prev) => prev.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
    showToast('All notifications marked as read', 'success');
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Notifications</h1>
            <p className="text-sm text-slate-500">
              {unreadCount} unread update{unreadCount === 1 ? '' : 's'}
            </p>
          </div>
          {unreadCount > 0 && (
            <button onClick={markAllRead} className="btn-secondary text-xs">
              <CheckCheck className="h-4 w-4" /> Mark All Read
            </button>
          )}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : items.length === 0 ? (
          <EmptyState title="No notifications yet" description="Request updates, messages, and verification alerts will appear here." />
        ) : (
          <div className="card divide-y divide-slate-200">
            {items.map((n) => (
              <div key={n.id} className={`flex items-start justify-between gap-4 p-4 ${n.read ? 'bg-white' : 'bg-forest-50/40'}`}>
                <div className="flex items-start gap-3">
                  <div className={`mt-1 rounded-full p-2 ${n.read ? 'bg-slate-100 text-slate-500' : 'bg-forest-100 text-forest-700'}`}>
                    <Bell className="h-4 w-4" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-slate-900">{n.title}</p>
                    <p className="mt-0.5 text-sm text-slate-600">{n.message}</p>
                    <p className="mt-1 text-xs text-slate-400">{new Date(n.createdAt).toLocaleString()}</p>
                  </div>
                </div>
                {!n.read && (
                  <button onClick={() => markRead(n.id)} className="text-xs font-semibold text-forest-700 hover:underline shrink-0">
                    Mark read
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
