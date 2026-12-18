import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Award,
  Bookmark,
  Building2,
  CalendarClock,
  CheckCircle2,
  Download,
  FileCheck2,
  HelpCircle,
  Scale,
  Sparkles,
  Truck,
  Webhook,
} from 'lucide-react';
import { ecosystemApi, materialApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { downloadCsv } from '../../utils/exportCsv';
import type { MaterialCategory } from '../../types';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { EmptyState, LoadingSpinner, Modal, StatCard, StatusBadge } from '../../components/common/UI';

// 1. SMART MATCHES WORKSPACE
export const SmartMatchesPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [matches, setMatches] = useState<Array<Record<string, unknown>>>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    ecosystemApi.getSmartMatches()
      .then(setMatches)
      .catch((err) => showToast(extractApiError(err).message, 'error'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900 flex items-center gap-2">
            <Sparkles className="h-6 w-6 text-emerald-600" /> AI Smart Material Matchmaker
          </h1>
          <p className="text-sm text-slate-500">
            Ranked matches scored by category compatibility, city proximity, quality grade, and volume fit.
          </p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : matches.length === 0 ? (
          <EmptyState
            title="No smart matches computed yet"
            description={user?.role === 'MATERIAL_OWNER'
              ? 'Publish listings or check the Wanted Board as buyer demand grows.'
              : 'New material listings matching your procurement criteria will appear here.'}
          />
        ) : (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {matches.map((m, i) => (
              <div key={i} className="card-interactive p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="rounded-full bg-emerald-50 border border-emerald-200 px-3 py-0.5 text-xs font-bold text-emerald-800">
                    {String(m.matchScore)}% Match Score
                  </span>
                  <span className="text-xs font-medium text-slate-500">{String(m.city)}</span>
                </div>
                {m.matchType === 'WANTED_TENDER' ? (
                  <>
                    <h3 className="font-bold text-slate-900">{String(m.wantedTitle)}</h3>
                    <p className="text-xs text-slate-600">
                      Matches your listing: <strong>{String(m.materialTitle)}</strong> &bull; Buyer: {String(m.requesterName)}
                    </p>
                    <p className="text-xs text-forest-700 font-semibold">
                      Requested: {String(m.requiredQuantity)} {String(m.unit)}
                    </p>
                    <Link to="/market-hub" className="btn-primary text-xs w-full">Open Wanted Board to Offer</Link>
                  </>
                ) : (
                  <>
                    <h3 className="font-bold text-slate-900">{String(m.title)}</h3>
                    <p className="text-xs text-slate-600">
                      {String(m.category_name)} &bull; {String(m.available_quantity)} {String(m.unit)} &bull; {String(m.quality)}
                    </p>
                    <p className="text-xs font-semibold text-forest-700">
                      {m.pricing_type === 'FREE' ? 'Free / Donation' : `${String(m.expected_price)} ${String(m.currency)}`}
                    </p>
                    <Link to={`/materials/${String(m.id)}`} className="btn-primary text-xs w-full">Inspect &amp; Request</Link>
                  </>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

// 2. WATCHLIST & SAVED SEARCH ALERTS
export const WatchlistAndAlertsPage: React.FC = () => {
  const { showToast } = useToast();
  const [watchlist, setWatchlist] = useState<Array<Record<string, unknown>>>([]);
  const [alerts, setAlerts] = useState<Array<Record<string, unknown>>>([]);
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [alertName, setAlertName] = useState('');
  const [keyword, setKeyword] = useState('');
  const [city, setCity] = useState('');
  const [catId, setCatId] = useState('');
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const [w, a, cats] = await Promise.all([
        ecosystemApi.getWatchlist(),
        ecosystemApi.getSavedSearches(),
        materialApi.getCategories(true),
      ]);
      setWatchlist(w);
      setAlerts(a);
      setCategories(cats);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleSaveAlert = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await ecosystemApi.createSavedSearch({
        name: alertName,
        keyword: keyword || null,
        city: city || null,
        categoryId: catId ? Number(catId) : null,
      });
      showToast('Search alert created', 'success');
      setAlertName('');
      setKeyword('');
      setCity('');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Watchlist &amp; Saved Search Alerts</h1>
          <p className="text-sm text-slate-500">Track bookmarked recyclable batches and configure instant sourcing alerts.</p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <div className="card p-5 space-y-4">
              <h2 className="font-bold text-slate-900 flex items-center gap-2">
                <Bookmark className="h-4 w-4 text-forest-700" /> Saved Materials ({watchlist.length})
              </h2>
              {watchlist.length === 0 ? (
                <p className="text-sm text-slate-500">No materials saved yet. Bookmark listings from Browse Materials.</p>
              ) : (
                <div className="space-y-3">
                  {watchlist.map((item) => (
                    <div key={String(item.id)} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-sm">
                      <div>
                        <Link to={`/materials/${String(item.id)}`} className="font-semibold text-slate-900 hover:text-forest-700">
                          {String(item.title)}
                        </Link>
                        <p className="text-xs text-slate-500">
                          {String(item.city)} &bull; {String(item.available_quantity)} {String(item.unit)}
                        </p>
                      </div>
                      <button
                        onClick={async () => {
                          await ecosystemApi.removeWatchlist(Number(item.id));
                          load();
                        }}
                        className="btn-secondary px-2.5 py-1 text-xs"
                      >
                        Remove
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="card p-5 space-y-4">
              <h2 className="font-bold text-slate-900">Create Search Alert</h2>
              <form onSubmit={handleSaveAlert} className="space-y-3">
                <input type="text" required placeholder="Alert Name (e.g. Addis PET > 200kg)" value={alertName} onChange={(e) => setAlertName(e.target.value)} className="input-field" />
                <div className="grid grid-cols-2 gap-3">
                  <input type="text" placeholder="Keyword" value={keyword} onChange={(e) => setKeyword(e.target.value)} className="input-field" />
                  <input type="text" placeholder="City" value={city} onChange={(e) => setCity(e.target.value)} className="input-field" />
                </div>
                <select value={catId} onChange={(e) => setCatId(e.target.value)} className="input-field">
                  <option value="">Any Category</option>
                  {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
                <button type="submit" className="btn-primary w-full text-xs">Save Search Alert</button>
              </form>

              <div className="border-t border-slate-200 pt-3 space-y-2">
                {alerts.map((a) => (
                  <div key={String(a.id)} className="flex items-center justify-between rounded-lg bg-slate-50 px-3 py-2 text-xs">
                    <div>
                      <p className="font-semibold text-slate-800">{String(a.name)}</p>
                      <p className="text-slate-500">{String(a.category_name || 'All')} &bull; {String(a.city || 'Any city')}</p>
                    </div>
                    <button
                      onClick={async () => {
                        await ecosystemApi.deleteSavedSearch(Number(a.id));
                        load();
                      }}
                      className="text-red-600 font-semibold hover:underline"
                    >
                      Delete
                    </button>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

// 3. WANTED BOARD & REVERSE RFQ MANAGEMENT
export const WantedBoardDashboardPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [items, setItems] = useState<Array<Record<string, unknown>>>([]);
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [loading, setLoading] = useState(true);

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [requiredQuantity, setRequiredQuantity] = useState('500');
  const [targetPrice, setTargetPrice] = useState('40');
  const [city, setCity] = useState('Addis Ababa');
  const [frequency, setFrequency] = useState('WEEKLY');

  const load = async () => {
    setLoading(true);
    try {
      const [w, cats] = await Promise.all([ecosystemApi.getWanted(), materialApi.getCategories(true)]);
      setItems(w);
      setCategories(cats);
      if (!categoryId && cats.length > 0) setCategoryId(String(cats[0].id));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await ecosystemApi.createWanted({
        categoryId: Number(categoryId),
        title,
        description,
        requiredQuantity: Number(requiredQuantity),
        unit: 'kg',
        targetPrice: Number(targetPrice),
        currency: 'ETB',
        city,
        frequency,
      });
      showToast('Wanted material tender published!', 'success');
      setTitle('');
      setDescription('');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Wanted Materials &amp; Reverse RFQs</h1>
          <p className="text-sm text-slate-500">Broadcast recurring or spot procurement demand, or respond with supply offers.</p>
        </div>

        {(user?.role === 'INDIVIDUAL_COLLECTOR' || user?.role === 'RECYCLING_COMPANY') && (
          <form onSubmit={handlePublish} className="card p-5 space-y-4">
            <h2 className="font-bold text-slate-900">Publish Wanted Material Tender</h2>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <input type="text" required placeholder="Tender Title (e.g. Monthly 2-ton Baled PET)" value={title} onChange={(e) => setTitle(e.target.value)} className="input-field sm:col-span-2" />
              <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)} className="input-field">
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
              <input type="number" min="1" required placeholder="Qty (kg)" value={requiredQuantity} onChange={(e) => setRequiredQuantity(e.target.value)} className="input-field" />
              <input type="number" min="0" required placeholder="Target ETB/kg" value={targetPrice} onChange={(e) => setTargetPrice(e.target.value)} className="input-field" />
              <input type="text" required placeholder="City" value={city} onChange={(e) => setCity(e.target.value)} className="input-field" />
              <select value={frequency} onChange={(e) => setFrequency(e.target.value)} className="input-field">
                <option value="ONE_TIME">One-Time</option>
                <option value="WEEKLY">Weekly</option>
                <option value="BIWEEKLY">Biweekly</option>
                <option value="MONTHLY">Monthly</option>
              </select>
              <input type="text" required placeholder="Specifications & pickup notes..." value={description} onChange={(e) => setDescription(e.target.value)} className="input-field sm:col-span-2" />
            </div>
            <button type="submit" className="btn-primary text-xs">Publish Tender</button>
          </form>
        )}

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="space-y-3">
            {items.map((w) => (
              <div key={String(w.id)} className="card p-5 flex flex-wrap items-center justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-bold text-slate-900">{String(w.title)}</h3>
                    <StatusBadge status={String(w.status)} />
                  </div>
                  <p className="text-xs text-slate-600 mt-1">
                    {String(w.category_name)} &bull; {String(w.required_quantity)} {String(w.unit)} &bull; {String(w.target_price)} {String(w.currency)} &bull; {String(w.city)} &bull; Offers: {String(w.offer_count)}
                  </p>
                </div>
                <Link to="/market-hub" className="btn-secondary text-xs">View on Market Hub</Link>
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

// 4. RECURRING PICKUP SCHEDULES & ROUTES
export const SchedulesAndRoutesPage: React.FC = () => {
  const { showToast } = useToast();
  const [schedules, setSchedules] = useState<Array<Record<string, unknown>>>([]);
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [title, setTitle] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [frequency, setFrequency] = useState('WEEKLY');
  const [preferredDay, setPreferredDay] = useState('MONDAY');
  const [timeWindow, setTimeWindow] = useState('09:00 - 12:00');
  const [city, setCity] = useState('Addis Ababa');
  const [address, setAddress] = useState('');
  const [estimatedQuantity, setEstimatedQuantity] = useState('100');

  const load = async () => {
    setLoading(true);
    try {
      const [s, cats] = await Promise.all([ecosystemApi.getSchedules(), materialApi.getCategories(true)]);
      setSchedules(s);
      setCategories(cats);
      if (!categoryId && cats.length > 0) setCategoryId(String(cats[0].id));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await ecosystemApi.createSchedule({
        categoryId: Number(categoryId),
        title,
        frequency,
        preferredDay,
        timeWindow,
        city,
        address,
        estimatedQuantity: Number(estimatedQuantity),
        unit: 'kg',
      });
      showToast('Recurring pickup schedule created', 'success');
      setTitle('');
      setAddress('');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900 flex items-center gap-2">
            <CalendarClock className="h-6 w-6 text-forest-700" /> Recurring Pickup Schedules &amp; Route Planner
          </h1>
          <p className="text-sm text-slate-500">Automate recurring recyclable pickups and sequence collection stops.</p>
        </div>

        <form onSubmit={handleCreate} className="card p-5 grid grid-cols-1 gap-3 sm:grid-cols-4">
          <input type="text" required placeholder="Schedule Title" value={title} onChange={(e) => setTitle(e.target.value)} className="input-field sm:col-span-2" />
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)} className="input-field">
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <select value={frequency} onChange={(e) => setFrequency(e.target.value)} className="input-field">
            <option value="WEEKLY">Weekly</option>
            <option value="BIWEEKLY">Biweekly</option>
            <option value="MONTHLY">Monthly</option>
            <option value="ONCE">One-Time</option>
          </select>
          <select value={preferredDay} onChange={(e) => setPreferredDay(e.target.value)} className="input-field">
            {['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'].map((d) => <option key={d} value={d}>{d}</option>)}
          </select>
          <input type="text" value={timeWindow} onChange={(e) => setTimeWindow(e.target.value)} className="input-field" placeholder="09:00 - 12:00" />
          <input type="text" required value={city} onChange={(e) => setCity(e.target.value)} className="input-field" placeholder="City" />
          <input type="number" min="1" required value={estimatedQuantity} onChange={(e) => setEstimatedQuantity(e.target.value)} className="input-field" placeholder="Est. kg" />
          <input type="text" required value={address} onChange={(e) => setAddress(e.target.value)} className="input-field sm:col-span-3" placeholder="Pickup street address & dock notes" />
          <button type="submit" className="btn-primary text-xs">Create Schedule</button>
        </form>

        {loading ? (
          <LoadingSpinner />
        ) : schedules.length === 0 ? (
          <EmptyState title="No pickup schedules yet" description="Create a recurring pickup schedule above to automate collections." />
        ) : (
          <div className="space-y-3">
            {schedules.map((s) => (
              <div key={String(s.id)} className="card p-4 flex flex-wrap items-center justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-bold text-slate-900">{String(s.title)}</h3>
                    <StatusBadge status={String(s.status)} />
                  </div>
                  <p className="text-xs text-slate-600 mt-1">
                    {String(s.frequency)} on {String(s.preferred_day)} ({String(s.time_window)}) &bull; {String(s.estimated_quantity)} {String(s.unit)} &bull; {String(s.city)} — {String(s.address)}
                  </p>
                </div>
                <div className="flex gap-2">
                  {s.status === 'ACTIVE' && (
                    <button onClick={() => ecosystemApi.updateScheduleStatus(Number(s.id), 'PAUSED').then(load)} className="btn-secondary px-3 py-1 text-xs">
                      Pause
                    </button>
                  )}
                  {s.status === 'PAUSED' && (
                    <button onClick={() => ecosystemApi.updateScheduleStatus(Number(s.id), 'ACTIVE').then(load)} className="btn-primary px-3 py-1 text-xs">
                      Resume
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

// 5. DIGITAL E-MANIFESTS & WEIGHBRIDGE SCALE HOUSE
export const ManifestsAndWeighbridgePage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [manifests, setManifests] = useState<Array<Record<string, unknown>>>([]);
  const [loading, setLoading] = useState(true);
  const [weighTarget, setWeighTarget] = useState<Record<string, unknown> | null>(null);
  const [gross, setGross] = useState('4500');
  const [tare, setTare] = useState('4000');
  const [contam, setContam] = useState('2');
  const [grade, setGrade] = useState('GRADE_A');

  const load = () => {
    setLoading(true);
    ecosystemApi.getManifests()
      .then(setManifests)
      .catch((err) => showToast(extractApiError(err).message, 'error'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleWeighSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!weighTarget) return;
    try {
      await ecosystemApi.recordWeighbridge(Number(weighTarget.request_id), {
        grossWeightKg: Number(gross),
        tareWeightKg: Number(tare),
        contaminationPercent: Number(contam),
        inspectionGrade: grade,
      });
      showToast('Weighbridge scale ticket recorded!', 'success');
      setWeighTarget(null);
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="font-display text-2xl font-bold text-slate-900 flex items-center gap-2">
              <FileCheck2 className="h-6 w-6 text-forest-700" /> Digital E-Manifests &amp; Weighbridge Tickets
            </h1>
            <p className="text-sm text-slate-500">End-to-end chain of custody, handoff codes, safety checklists, and scale house net weights.</p>
          </div>
          {manifests.length > 0 && (
            <button onClick={() => downloadCsv('recycleconnect-manifests.csv', manifests)} className="btn-secondary text-xs">
              <Download className="h-4 w-4" /> Export CSV
            </button>
          )}
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : manifests.length === 0 ? (
          <EmptyState title="No E-Manifests issued yet" description="Digital manifests are automatically generated when a material request is accepted." />
        ) : (
          <div className="space-y-4">
            {manifests.map((m) => (
              <div key={String(m.id)} className="card p-5 space-y-3">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-bold bg-forest-50 text-forest-800 px-2.5 py-1 rounded">
                        {String(m.manifest_number)}
                      </span>
                      <StatusBadge status={String(m.status)} />
                      <span className="text-xs text-slate-500">Handoff Code: <strong>{String(m.handoff_code)}</strong></span>
                    </div>
                    <h3 className="mt-2 font-bold text-slate-900">{String(m.material_title)}</h3>
                    <p className="text-xs text-slate-600">
                      Owner: {String(m.owner_name)} &rarr; Collector: {String(m.requester_name)} &bull; Requested: {String(m.requested_quantity)} {String(m.unit)}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    {user?.id === Number(m.owner_id) && !m.owner_signed_at && (
                      <button
                        onClick={async () => {
                          await ecosystemApi.signOwnerManifest(Number(m.request_id), 'Signed at pickup dock');
                          showToast('Owner handoff signed', 'success');
                          load();
                        }}
                        className="btn-primary px-3 py-1.5 text-xs"
                      >
                        Sign Owner Handoff
                      </button>
                    )}
                    {user?.id === Number(m.requester_id) && !m.collector_signed_at && (
                      <button
                        onClick={async () => {
                          await ecosystemApi.recordCollectorHandoff(Number(m.request_id), {
                            driverName: user.fullName,
                            pickupCoordinates: '9.0192° N, 38.7525° E',
                            safetyChecklistPassed: true,
                          });
                          showToast('Collector pickup handoff & safety checklist recorded', 'success');
                          load();
                        }}
                        className="btn-primary px-3 py-1.5 text-xs"
                      >
                        Record Pickup &amp; Safety Check
                      </button>
                    )}
                    {user?.role === 'RECYCLING_COMPANY' && user.id === Number(m.requester_id) && (
                      <button onClick={() => setWeighTarget(m)} className="btn-secondary px-3 py-1.5 text-xs">
                        <Scale className="h-3.5 w-3.5" /> Log Weighbridge
                      </button>
                    )}
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 border-t border-slate-100 pt-3 text-xs text-slate-600">
                  <span>Owner Signed: <strong>{m.owner_signed_at ? 'Yes' : 'Pending'}</strong></span>
                  <span>Collector Handoff: <strong>{m.collector_signed_at ? 'In Transit / Picked Up' : 'Pending'}</strong></span>
                  <span>Net Weight: <strong>{Number(m.net_weight_kg || 0)} kg</strong></span>
                  <span>Grade / Contam: <strong>{String(m.inspection_grade)} ({String(m.contamination_percent)}%)</strong></span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <Modal open={!!weighTarget} onClose={() => setWeighTarget(null)} title={`Weighbridge Ticket — ${String(weighTarget?.manifest_number || '')}`}>
        <form onSubmit={handleWeighSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Gross Weight (kg)</label>
              <input type="number" step="0.1" required value={gross} onChange={(e) => setGross(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Tare Weight (kg)</label>
              <input type="number" step="0.1" required value={tare} onChange={(e) => setTare(e.target.value)} className="input-field" />
            </div>
          </div>
          <p className="text-xs font-semibold text-forest-700">
            Computed Net Payload: {Math.max(0, Number(gross) - Number(tare)).toFixed(2)} kg
          </p>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Contamination (%)</label>
              <input type="number" step="0.1" min="0" max="100" value={contam} onChange={(e) => setContam(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Inspection Grade</label>
              <select value={grade} onChange={(e) => setGrade(e.target.value)} className="input-field">
                <option value="GRADE_A">Grade A (Clean)</option>
                <option value="GRADE_B">Grade B (Minor Sorting)</option>
                <option value="GRADE_C">Grade C (Mixed)</option>
                <option value="REJECTED">Rejected (Contaminated)</option>
              </select>
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setWeighTarget(null)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Save Weighbridge Ticket</button>
          </div>
        </form>
      </Modal>
    </DashboardLayout>
  );
};

// 6. ESG IMPACT CERTIFICATES & ECO-POINTS
export const ImpactAndRewardsPage: React.FC = () => {
  const [data, setData] = useState<{
    summary: Record<string, unknown>;
    certificates: Array<Record<string, unknown>>;
    ledger: Array<Record<string, unknown>>;
  } | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    ecosystemApi.getMyImpact().then(setData).finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="font-display text-2xl font-bold text-slate-900 flex items-center gap-2">
              <Award className="h-6 w-6 text-emerald-600" /> ESG Impact Certificates &amp; Eco-Rewards
            </h1>
            <p className="text-sm text-slate-500">Verified Scope 3 CO₂ savings, water/energy conservation, carbon credits, and eco-points.</p>
          </div>
          {data && data.certificates.length > 0 && (
            <button onClick={() => downloadCsv('esg-impact-certificates.csv', data.certificates)} className="btn-secondary text-xs">
              <Download className="h-4 w-4" /> Export ESG CSV
            </button>
          )}
        </div>

        {loading || !data ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
              <StatCard title="Diverted Weight" value={`${Number(data.summary.total_diverted_kg || 0).toLocaleString()} kg`} icon={<CheckCircle2 className="h-5 w-5" />} />
              <StatCard title="CO₂e Avoided" value={`${Number(data.summary.total_co2_saved_kg || 0).toLocaleString()} kg`} icon={<Award className="h-5 w-5" />} />
              <StatCard title="Carbon Credits" value={String(data.summary.total_carbon_credits || 0)} icon={<Sparkles className="h-5 w-5" />} />
              <StatCard title="Eco-Points" value={`${Number(data.summary.eco_points || 0).toLocaleString()} pts`} icon={<Award className="h-5 w-5" />} />
            </div>

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <div className="card p-5 space-y-3">
                <h2 className="font-bold text-slate-900">Issued ESG Certificates</h2>
                {data.certificates.length === 0 ? (
                  <p className="text-sm text-slate-500">Complete a material collection to automatically earn your first ESG Impact Certificate.</p>
                ) : (
                  data.certificates.map((c) => (
                    <div key={String(c.id)} className="rounded-xl border border-forest-200 bg-forest-50/50 p-4 text-xs space-y-1">
                      <div className="flex justify-between font-bold text-forest-900">
                        <span>{String(c.certificate_code)}</span>
                        <span>{String(c.material_category)}</span>
                      </div>
                      <p className="text-slate-700">
                        Diverted: <strong>{String(c.diverted_kg)} kg</strong> &bull; CO₂ Saved: <strong>{String(c.co2_saved_kg)} kg</strong> &bull; Water: {String(c.water_saved_l)} L
                      </p>
                    </div>
                  ))
                )}
              </div>

              <div className="card p-5 space-y-3">
                <h2 className="font-bold text-slate-900">Eco-Points Activity Ledger</h2>
                {data.ledger.length === 0 ? (
                  <p className="text-sm text-slate-500">Earn eco-points every time you complete recycling recoveries.</p>
                ) : (
                  data.ledger.map((l) => (
                    <div key={String(l.id)} className="flex items-center justify-between border-b border-slate-100 pb-2 text-xs">
                      <div>
                        <p className="font-semibold text-slate-800">{String(l.description)}</p>
                        <p className="text-slate-400">{new Date(String(l.created_at)).toLocaleDateString()}</p>
                      </div>
                      <span className="font-bold text-emerald-700">+{String(l.points)} pts</span>
                    </div>
                  ))
                )}
              </div>
            </div>
          </>
        )}
      </div>
    </DashboardLayout>
  );
};

// 7. RECYCLING COMPANY OPERATIONS (BRANCHES, FLEET, WEBHOOKS)
export const CompanyOperationsPage: React.FC = () => {
  const { showToast } = useToast();
  const [branches, setBranches] = useState<Array<Record<string, unknown>>>([]);
  const [fleet, setFleet] = useState<Array<Record<string, unknown>>>([]);
  const [webhooks, setWebhooks] = useState<Array<Record<string, unknown>>>([]);
  const [loading, setLoading] = useState(true);

  const [branchForm, setBranchForm] = useState({ branchName: '', city: 'Addis Ababa', address: '', intakeCapacityTons: '50' });
  const [fleetForm, setFleetForm] = useState({ vehicleName: '', plateNumber: '', vehicleType: 'FLATBED_TRUCK', capacityKg: '5000', driverName: '', driverPhone: '' });
  const [hookUrl, setHookUrl] = useState('');
  const [hookEvent, setHookEvent] = useState('COLLECTION_COMPLETED');

  const load = async () => {
    setLoading(true);
    try {
      const [b, f, w] = await Promise.all([
        ecosystemApi.getCompanyBranches(),
        ecosystemApi.getCompanyFleet(),
        ecosystemApi.getWebhooks(),
      ]);
      setBranches(b);
      setFleet(f);
      setWebhooks(w);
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
          <h1 className="font-display text-2xl font-bold text-slate-900">Branches, Fleet Dispatch &amp; API Webhooks</h1>
          <p className="text-sm text-slate-500">Manage Material Recovery Facilities (MRFs), collection trucks, drivers, and ERP webhook integrations.</p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="space-y-6">
            {/* Branches */}
            <div className="card p-5 space-y-4">
              <h2 className="font-bold text-slate-900 flex items-center gap-2"><Building2 className="h-5 w-5 text-forest-700" /> MRF &amp; Branch Facilities</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  await ecosystemApi.createCompanyBranch({ ...branchForm, intakeCapacityTons: Number(branchForm.intakeCapacityTons) });
                  showToast('Branch added', 'success');
                  setBranchForm({ branchName: '', city: 'Addis Ababa', address: '', intakeCapacityTons: '50' });
                  load();
                }}
                className="grid grid-cols-1 gap-3 sm:grid-cols-4"
              >
                <input type="text" required placeholder="Branch Name" value={branchForm.branchName} onChange={(e) => setBranchForm({ ...branchForm, branchName: e.target.value })} className="input-field" />
                <input type="text" required placeholder="City" value={branchForm.city} onChange={(e) => setBranchForm({ ...branchForm, city: e.target.value })} className="input-field" />
                <input type="text" required placeholder="Address" value={branchForm.address} onChange={(e) => setBranchForm({ ...branchForm, address: e.target.value })} className="input-field" />
                <button type="submit" className="btn-primary text-xs">Add Branch</button>
              </form>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {branches.map((b) => (
                  <div key={String(b.id)} className="rounded-xl border border-slate-200 p-3 text-xs">
                    <p className="font-bold text-slate-900">{String(b.branch_name)} ({String(b.city)})</p>
                    <p className="text-slate-600">{String(b.address)} &bull; Capacity: {String(b.intake_capacity_tons)} tons</p>
                  </div>
                ))}
              </div>
            </div>

            {/* Fleet */}
            <div className="card p-5 space-y-4">
              <h2 className="font-bold text-slate-900 flex items-center gap-2"><Truck className="h-5 w-5 text-forest-700" /> Collection Fleet &amp; Drivers</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  await ecosystemApi.createCompanyVehicle({ ...fleetForm, capacityKg: Number(fleetForm.capacityKg) });
                  showToast('Vehicle added to fleet', 'success');
                  setFleetForm({ vehicleName: '', plateNumber: '', vehicleType: 'FLATBED_TRUCK', capacityKg: '5000', driverName: '', driverPhone: '' });
                  load();
                }}
                className="grid grid-cols-1 gap-3 sm:grid-cols-5"
              >
                <input type="text" required placeholder="Truck Name" value={fleetForm.vehicleName} onChange={(e) => setFleetForm({ ...fleetForm, vehicleName: e.target.value })} className="input-field" />
                <input type="text" required placeholder="Plate #" value={fleetForm.plateNumber} onChange={(e) => setFleetForm({ ...fleetForm, plateNumber: e.target.value })} className="input-field" />
                <input type="number" required placeholder="Capacity kg" value={fleetForm.capacityKg} onChange={(e) => setFleetForm({ ...fleetForm, capacityKg: e.target.value })} className="input-field" />
                <input type="text" placeholder="Driver Name" value={fleetForm.driverName} onChange={(e) => setFleetForm({ ...fleetForm, driverName: e.target.value })} className="input-field" />
                <button type="submit" className="btn-primary text-xs">Add Vehicle</button>
              </form>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {fleet.map((v) => (
                  <div key={String(v.id)} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
                    <div>
                      <p className="font-bold text-slate-900">{String(v.vehicle_name)} ({String(v.plate_number)})</p>
                      <p className="text-slate-600">{String(v.capacity_kg)} kg &bull; Driver: {String(v.driver_name || 'Unassigned')}</p>
                    </div>
                    <StatusBadge status={String(v.status)} />
                  </div>
                ))}
              </div>
            </div>

            {/* Webhooks */}
            <div className="card p-5 space-y-4">
              <h2 className="font-bold text-slate-900 flex items-center gap-2"><Webhook className="h-5 w-5 text-forest-700" /> ERP Webhook Integrations</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  await ecosystemApi.createWebhook({ targetUrl: hookUrl, eventType: hookEvent });
                  showToast('Webhook registered', 'success');
                  setHookUrl('');
                  load();
                }}
                className="flex flex-wrap gap-3"
              >
                <input type="url" required placeholder="https://erp.company.et/webhooks/recycleconnect" value={hookUrl} onChange={(e) => setHookUrl(e.target.value)} className="input-field flex-1" />
                <select value={hookEvent} onChange={(e) => setHookEvent(e.target.value)} className="input-field w-56">
                  <option value="COLLECTION_COMPLETED">COLLECTION_COMPLETED</option>
                  <option value="MANIFEST_WEIGHED">MANIFEST_WEIGHED</option>
                  <option value="REQUEST_ACCEPTED">REQUEST_ACCEPTED</option>
                </select>
                <button type="submit" className="btn-primary text-xs">Add Webhook</button>
              </form>
              {webhooks.map((w) => (
                <div key={String(w.id)} className="flex items-center justify-between rounded-lg bg-slate-50 px-3 py-2 text-xs">
                  <span><strong>{String(w.event_type)}</strong> &rarr; {String(w.target_url)}</span>
                  <button onClick={() => ecosystemApi.toggleWebhook(Number(w.id)).then(load)} className="btn-secondary px-2.5 py-1 text-xs">
                    {w.is_active ? 'Active (Disable)' : 'Paused (Enable)'}
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};

// 8. SUPPORT HELPDESK CENTER
export const SupportCenterPage: React.FC = () => {
  const { showToast } = useToast();
  const [tickets, setTickets] = useState<Array<Record<string, unknown>>>([]);
  const [subject, setSubject] = useState('');
  const [category, setCategory] = useState('LOGISTICS');
  const [priority, setPriority] = useState('MEDIUM');
  const [description, setDescription] = useState('');
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    ecosystemApi.getSupportTickets().then(setTickets).finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await ecosystemApi.createSupportTicket({ subject, category, priority, description });
      showToast('Support ticket submitted', 'success');
      setSubject('');
      setDescription('');
      load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900 flex items-center gap-2">
            <HelpCircle className="h-6 w-6 text-forest-700" /> Support &amp; Compliance Helpdesk
          </h1>
          <p className="text-sm text-slate-500">Open support tickets for weight disputes, verification questions, or logistics help.</p>
        </div>

        <form onSubmit={handleSubmit} className="card p-5 space-y-3">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <input type="text" required placeholder="Subject" value={subject} onChange={(e) => setSubject(e.target.value)} className="input-field" />
            <select value={category} onChange={(e) => setCategory(e.target.value)} className="input-field">
              <option value="LOGISTICS">Logistics / Pickup</option>
              <option value="VERIFICATION">Verification</option>
              <option value="WEIGHT_DISPUTE">Weight / Manifest Dispute</option>
              <option value="GENERAL">General</option>
            </select>
            <select value={priority} onChange={(e) => setPriority(e.target.value)} className="input-field">
              <option value="LOW">Low Priority</option>
              <option value="MEDIUM">Medium Priority</option>
              <option value="HIGH">High Priority</option>
              <option value="URGENT">Urgent</option>
            </select>
          </div>
          <textarea rows={3} required placeholder="Describe your issue..." value={description} onChange={(e) => setDescription(e.target.value)} className="input-field" />
          <button type="submit" className="btn-primary text-xs">Submit Ticket</button>
        </form>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <div className="space-y-3">
            {tickets.map((t) => (
              <div key={String(t.id)} className="card p-4 space-y-2 text-sm">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-900">#{String(t.id)} {String(t.subject)}</span>
                  <StatusBadge status={String(t.status)} />
                </div>
                <p className="text-xs text-slate-600">{String(t.description)}</p>
                {Boolean(t.admin_reply) && (
                  <p className="rounded-lg bg-forest-50 p-2.5 text-xs text-forest-900">
                    <strong>Admin Reply:</strong> {String(t.admin_reply)}
                  </p>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  );
};
