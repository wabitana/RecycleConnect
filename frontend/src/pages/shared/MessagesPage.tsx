import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Send } from 'lucide-react';
import { messageApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { Conversation, MessageItem } from '../../types';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { EmptyState, LoadingSpinner, StatusBadge } from '../../components/common/UI';

export const MessagesPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();

  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(
    searchParams.get('conversationId') ? Number(searchParams.get('conversationId')) : null
  );
  const [messages, setMessages] = useState<MessageItem[]>([]);
  const [body, setBody] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);

  const loadConversations = async () => {
    try {
      const list = await messageApi.listConversations();
      setConversations(list);
      if (!selectedId && list.length > 0) {
        setSelectedId(list[0].id);
      }
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  const loadMessages = async (convId: number) => {
    try {
      const msgs = await messageApi.getMessages(convId);
      setMessages(msgs);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  useEffect(() => {
    loadConversations();
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    loadMessages(selectedId);
    const timer = setInterval(() => loadMessages(selectedId), 10000);
    return () => clearInterval(timer);
  }, [selectedId]);

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedId || !body.trim()) return;
    setSending(true);
    try {
      const msg = await messageApi.sendMessage(selectedId, body.trim());
      setMessages((prev) => [...prev, msg]);
      setBody('');
      loadConversations();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSending(false);
    }
  };

  const selectedConv = conversations.find((c) => c.id === selectedId);

  return (
    <DashboardLayout>
      <div className="space-y-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Messages</h1>
          <p className="text-sm text-slate-500">Coordinate material pickup schedules and pricing directly with request participants.</p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : conversations.length === 0 ? (
          <EmptyState
            title="No conversations yet"
            description="Conversations are created automatically when a material request is submitted or accepted."
          />
        ) : (
          <div className="card grid grid-cols-1 md:grid-cols-3 overflow-hidden min-h-[520px]">
            <div className="border-r border-slate-200 divide-y divide-slate-100 overflow-y-auto max-h-[520px]">
              {conversations.map((c) => {
                const counterpart = c.ownerId === user?.id ? c.requesterName : c.ownerName;
                return (
                  <button
                    key={c.id}
                    onClick={() => setSelectedId(c.id)}
                    className={`w-full text-left p-4 transition hover:bg-slate-50 ${
                      c.id === selectedId ? 'bg-forest-50/70 border-l-4 border-l-forest-700' : ''
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-sm text-slate-900 truncate">{counterpart}</span>
                      {c.unreadCount > 0 && (
                        <span className="rounded-full bg-emerald-600 px-2 py-0.5 text-[10px] font-bold text-white">
                          {c.unreadCount}
                        </span>
                      )}
                    </div>
                    <p className="mt-0.5 text-xs font-medium text-forest-700 truncate">{c.materialTitle}</p>
                    {c.lastMessageBody && (
                      <p className="mt-1 text-xs text-slate-500 truncate">{c.lastMessageBody}</p>
                    )}
                  </button>
                );
              })}
            </div>

            <div className="md:col-span-2 flex flex-col justify-between bg-slate-50/40">
              {selectedConv ? (
                <>
                  <div className="flex items-center justify-between border-b border-slate-200 bg-white px-5 py-3">
                    <div>
                      <p className="text-sm font-bold text-slate-900">{selectedConv.materialTitle}</p>
                      <p className="text-xs text-slate-500">
                        Request #{selectedConv.requestId} &bull;{' '}
                        {selectedConv.ownerId === user?.id ? selectedConv.requesterName : selectedConv.ownerName}
                      </p>
                    </div>
                    <StatusBadge status={selectedConv.requestStatus} />
                  </div>

                  <div className="flex-1 space-y-3 overflow-y-auto p-5 max-h-[380px]">
                    {messages.length === 0 ? (
                      <p className="text-center text-sm text-slate-400 py-8">No messages yet. Start coordinating below.</p>
                    ) : (
                      messages.map((m) => {
                        const mine = m.senderId === user?.id;
                        return (
                          <div key={m.id} className={`flex flex-col ${mine ? 'items-end' : 'items-start'}`}>
                            <div
                              className={`max-w-[80%] rounded-xl px-4 py-2.5 text-sm shadow-sm ${
                                mine ? 'bg-forest-700 text-white' : 'bg-white border border-slate-200 text-slate-800'
                              }`}
                            >
                              <p>{m.body}</p>
                            </div>
                            <span className="mt-1 text-[11px] text-slate-400">
                              {m.senderName} &bull; {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                            </span>
                          </div>
                        );
                      })
                    )}
                  </div>

                  <form onSubmit={handleSend} className="flex gap-2 border-t border-slate-200 bg-white p-3">
                    <input
                      type="text"
                      value={body}
                      onChange={(e) => setBody(e.target.value)}
                      placeholder="Write a message..."
                      className="input-field flex-1"
                    />
                    <button type="submit" disabled={sending || !body.trim()} className="btn-primary px-4">
                      <Send className="h-4 w-4" /> Send
                    </button>
                  </form>
                </>
              ) : (
                <div className="flex flex-1 items-center justify-center text-sm text-slate-500">
                  Select a conversation to view messages.
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
