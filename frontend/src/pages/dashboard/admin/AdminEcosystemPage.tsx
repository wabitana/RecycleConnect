import React, { useEffect, useState } from 'react';
import { Download, Mail, Send } from 'lucide-react';
import { adminApi, ecosystemApi, materialApi } from '../../../api/services';
import { extractApiError } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import { downloadCsv } from '../../../utils/exportCsv';
import type { MaterialCategory } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner, StatusBadge } from '../../../components/common/UI';

export const AdminEcosystemPage: React.FC = () => {
  const { showToast } = useToast();
  const [tab, setTab] = useState<'prices' | 'manifests' | 'tickets' | 'contacts' | 'emails' | 'certificates' | 'reviews'>('prices');
  const [benchmarks, setBenchmarks] = useState<Array<Record<string, unknown>>>([]);
  const [manifests, setManifests] = useState<Array<Record<string, unknown>>>([]);
  const [tickets, setTickets] = useState<Array<Record<string, unknown>>>([]);
  const [contacts, setContacts] = useState<Array<Record<string, unknown>>>([]);
  const [emailLogs, setEmailLogs] = useState<Array<Record<string, unknown>>>([]);
  const [certs, setCerts] = useState<Array<Record<string, unknown>>>([]);
  const [reviews, setReviews] = useState<Array<Record<string, unknown>>>([]);
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [testEmailTo, setTestEmailTo] = useState('');
  const [testEmailSubject, setTestEmailSubject] = useState('RecycleConnect SMTP Check');
  const [contactReplyText, setContactReplyText] = useState<Record<number, string>>({});

  const [priceForm, setPriceForm] = useState({
    categoryId: '',
    city: 'Addis Ababa',
    grade: 'HIGH',
    minPrice: '35',
    avgPrice: '44',
    maxPrice: '52',
    trend: 'UP',
  });

  const [replyText, setReplyText] = useState<Record<number, string>>({});

  const load = async () => {
    setLoading(true);
    try {
      const [b, m, t, c, r, cats, cm, el] = await Promise.all([
        ecosystemApi.getBenchmarks(),
        adminApi.getManifests(),
        adminApi.getSupportTickets(),
        adminApi.getImpactCertificates(),
        adminApi.getReviews(),
        materialApi.getCategories(true),
        adminApi.getContactMessages().catch(() => []),
        adminApi.getEmailLogs().catch(() => []),
      ]);
      setBenchmarks(b);
      setManifests(m);
      setTickets(t);
      setCerts(c);
      setReviews(r);
      setCategories(cats);
      setContacts(cm);
      setEmailLogs(el);
      if (!priceForm.categoryId && cats.length > 0) {
        setPriceForm((prev) => ({ ...prev, categoryId: String(cats[0].id) }));
      }
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Circular Ecosystem &amp; Compliance Console</h1>
          <p className="text-sm text-slate-500">Manage spot price benchmarks, verify manifests, inspect ESG certificates, and resolve support tickets.</p>
        </div>

        <div className="flex flex-wrap gap-2">
          {[
            { id: 'prices', label: 'Commodity Spot Index' },
            { id: 'manifests', label: `Manifests (${manifests.length})` },
            { id: 'tickets', label: `Support Queue (${tickets.length})` },
            { id: 'contacts', label: `Contact Inbox (${contacts.length})` },
            { id: 'emails', label: `Email Logs (${emailLogs.length})` },
            { id: 'certificates', label: `ESG Certificates (${certs.length})` },
            { id: 'reviews', label: `Reviews (${reviews.length})` },
          ].map((item) => (
            <button
              key={item.id}
              onClick={() => setTab(item.id as typeof tab)}
              className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
                tab === item.id ? 'bg-forest-700 text-white' : 'bg-white border border-slate-200 text-slate-700'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : tab === 'prices' ? (
          <div className="space-y-5">
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                await adminApi.upsertBenchmark({
                  ...priceForm,
                  categoryId: Number(priceForm.categoryId),
                  minPrice: Number(priceForm.minPrice),
                  avgPrice: Number(priceForm.avgPrice),
                  maxPrice: Number(priceForm.maxPrice),
                  currency: 'ETB',
                });
                showToast('Benchmark price saved', 'success');
                load();
              }}
              className="card p-5 grid grid-cols-2 gap-3 sm:grid-cols-7 items-end"
            >
              <div className="col-span-2">
                <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
                <select value={priceForm.categoryId} onChange={(e) => setPriceForm({ ...priceForm, categoryId: e.target.value })} className="input-field">
                  {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                <input type="text" value={priceForm.city} onChange={(e) => setPriceForm({ ...priceForm, city: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Min</label>
                <input type="number" value={priceForm.minPrice} onChange={(e) => setPriceForm({ ...priceForm, minPrice: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Avg</label>
                <input type="number" value={priceForm.avgPrice} onChange={(e) => setPriceForm({ ...priceForm, avgPrice: e.target.value })} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Max</label>
                <input type="number" value={priceForm.maxPrice} onChange={(e) => setPriceForm({ ...priceForm, maxPrice: e.target.value })} className="input-field" />
              </div>
              <button type="submit" className="btn-primary text-xs">Update</button>
            </form>

            <div className="card overflow-hidden">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 border-b border-slate-200 uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">City</th>
                    <th className="px-4 py-3">Grade</th>
                    <th className="px-4 py-3">Min / Avg / Max (ETB)</th>
                    <th className="px-4 py-3">Trend</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {benchmarks.map((b) => (
                    <tr key={String(b.id)}>
                      <td className="px-4 py-3 font-semibold">{String(b.category_name)}</td>
                      <td className="px-4 py-3">{String(b.city)}</td>
                      <td className="px-4 py-3">{String(b.grade)}</td>
                      <td className="px-4 py-3">{String(b.min_price)} / <strong>{String(b.avg_price)}</strong> / {String(b.max_price)}</td>
                      <td className="px-4 py-3">{String(b.trend)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : tab === 'manifests' ? (
          <div className="space-y-3">
            {manifests.map((m) => (
              <div key={String(m.id)} className="card p-4 flex flex-wrap items-center justify-between gap-3 text-xs">
                <div>
                  <div className="flex items-center gap-2">
                    <strong className="font-mono">{String(m.manifest_number)}</strong>
                    <StatusBadge status={String(m.status)} />
                  </div>
                  <p className="mt-1 text-slate-600">{String(m.material_title)} &bull; Net: {String(m.net_weight_kg)} kg &bull; Contamination: {String(m.contamination_percent)}%</p>
                </div>
                <div className="flex gap-2">
                  <button onClick={() => adminApi.verifyManifest(Number(m.request_id), 'VERIFIED', 'Verified by admin').then(load)} className="btn-primary px-3 py-1">
                    Verify
                  </button>
                  <button onClick={() => adminApi.verifyManifest(Number(m.request_id), 'DISPUTED', 'Flagged for inspection').then(load)} className="btn-danger px-3 py-1">
                    Flag Dispute
                  </button>
                </div>
              </div>
            ))}
          </div>
        ) : tab === 'tickets' ? (
          <div className="space-y-3">
            {tickets.map((t) => {
              const id = Number(t.id);
              return (
                <div key={id} className="card p-4 space-y-3 text-xs">
                  <div className="flex justify-between">
                    <span className="font-bold text-slate-900">#{id} {String(t.subject)} ({String(t.user_email)})</span>
                    <StatusBadge status={String(t.status)} />
                  </div>
                  <p className="text-slate-600">{String(t.description)}</p>
                  <div className="flex gap-2">
                    <input
                      type="text"
                      placeholder="Write admin reply..."
                      value={replyText[id] || ''}
                      onChange={(e) => setReplyText({ ...replyText, [id]: e.target.value })}
                      className="input-field flex-1 py-1.5 text-xs"
                    />
                    <button
                      onClick={async () => {
                        await adminApi.replySupportTicket(id, 'RESOLVED', replyText[id] || 'Resolved by administrator');
                        showToast('Ticket resolved', 'success');
                        load();
                      }}
                      className="btn-primary px-3 py-1.5 text-xs"
                    >
                      Resolve
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        ) : tab === 'contacts' ? (
          <div className="space-y-3">
            {contacts.length === 0 ? (
              <div className="card p-6 text-center text-sm text-slate-500">No contact inquiries yet.</div>
            ) : contacts.map((cm) => {
              const id = Number(cm.id);
              return (
                <div key={id} className="card p-4 space-y-2 text-xs">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-bold text-slate-900">
                      #{id} {String(cm.subject)} — {String(cm.sender_name)} ({String(cm.sender_email)})
                    </span>
                    <StatusBadge status={String(cm.status)} />
                  </div>
                  <p className="text-slate-600">{String(cm.message)}</p>
                  {Boolean(cm.admin_reply) && (
                    <p className="rounded bg-emerald-50 p-2 text-emerald-900">
                      <strong>Sent Reply:</strong> {String(cm.admin_reply)}
                    </p>
                  )}
                  <div className="flex gap-2">
                    <input
                      type="text"
                      placeholder="Write email reply to inquirer..."
                      value={contactReplyText[id] || ''}
                      onChange={(e) => setContactReplyText({ ...contactReplyText, [id]: e.target.value })}
                      className="input-field flex-1 py-1.5 text-xs"
                    />
                    <button
                      onClick={async () => {
                        await adminApi.replyContactMessage(id, 'REPLIED', contactReplyText[id] || 'Thank you for contacting RecycleConnect Ethiopia.');
                        showToast('Reply emailed to inquirer', 'success');
                        load();
                      }}
                      className="btn-primary px-3 py-1.5 text-xs"
                    >
                      <Mail className="h-3.5 w-3.5" /> Reply via Email
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        ) : tab === 'emails' ? (
          <div className="space-y-4">
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                try {
                  const res = await adminApi.sendTestEmail({ toEmail: testEmailTo || undefined, subject: testEmailSubject });
                  showToast(`SMTP test result: ${res.status} (${res.recipient})`, res.status === 'SENT' ? 'success' : 'error');
                  load();
                } catch (err) {
                  showToast(extractApiError(err).message, 'error');
                }
              }}
              className="card p-4 flex flex-wrap items-end gap-3"
            >
              <div className="flex-1 min-w-[200px]">
                <label className="block text-xs font-semibold text-slate-600 mb-1">Recipient Email (leave empty for Support Inbox)</label>
                <input type="email" value={testEmailTo} onChange={(e) => setTestEmailTo(e.target.value)} placeholder="recipient@example.com" className="input-field text-xs" />
              </div>
              <div className="flex-1 min-w-[200px]">
                <label className="block text-xs font-semibold text-slate-600 mb-1">Subject</label>
                <input type="text" value={testEmailSubject} onChange={(e) => setTestEmailSubject(e.target.value)} className="input-field text-xs" />
              </div>
              <button type="submit" className="btn-primary text-xs px-4 py-2.5">
                <Send className="h-3.5 w-3.5" /> Send Test Email
              </button>
            </form>

            <div className="card overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 border-b border-slate-200 uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Recipient</th>
                    <th className="px-4 py-3">Template</th>
                    <th className="px-4 py-3">Subject</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Time</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {emailLogs.map((el) => (
                    <tr key={String(el.id)}>
                      <td className="px-4 py-2.5 font-medium">{String(el.recipient_email)}</td>
                      <td className="px-4 py-2.5 text-slate-500">{String(el.template_type)}</td>
                      <td className="px-4 py-2.5">{String(el.subject)}</td>
                      <td className="px-4 py-2.5"><StatusBadge status={String(el.status)} /></td>
                      <td className="px-4 py-2.5 text-slate-500">{el.created_at ? new Date(String(el.created_at)).toLocaleString() : ''}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : tab === 'certificates' ? (
          <div className="card p-5 space-y-4">
            <div className="flex justify-between items-center">
              <h2 className="font-bold text-slate-900">ESG Impact Registry</h2>
              <button onClick={() => downloadCsv('all-esg-certificates.csv', certs)} className="btn-secondary text-xs">
                <Download className="h-4 w-4" /> Export CSV
              </button>
            </div>
            {certs.map((c) => (
              <div key={String(c.id)} className="border-b border-slate-100 pb-2 text-xs flex justify-between">
                <span><strong>{String(c.certificate_code)}</strong> &bull; {String(c.user_name)} ({String(c.material_category)})</span>
                <span className="font-semibold text-forest-700">{String(c.diverted_kg)} kg &bull; {String(c.co2_saved_kg)} kg CO₂</span>
              </div>
            ))}
          </div>
        ) : (
          <div className="space-y-3">
            {reviews.map((r) => (
              <div key={String(r.id)} className="card p-4 flex justify-between items-center text-xs">
                <div>
                  <p className="font-bold">{String(r.reviewer_name)} &rarr; {String(r.reviewee_name)} ({String(r.rating)}/5)</p>
                  <p className="text-slate-600">{String(r.comment)}</p>
                </div>
                <button onClick={() => adminApi.deleteReview(Number(r.id)).then(load)} className="btn-danger px-2.5 py-1">Remove</button>
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
