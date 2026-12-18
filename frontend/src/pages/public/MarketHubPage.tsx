import React, { useEffect, useState } from 'react';
import { Award, Calculator, Megaphone, TrendingDown, TrendingUp, Minus } from 'lucide-react';
import { ecosystemApi, materialApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { MaterialCategory } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { LoadingSpinner, Modal, StatusBadge } from '../../components/common/UI';
import { PageTransition } from '../../components/visuals/MotionPrimitives';

const IMPACT_FACTORS: Record<string, { co2: number; water: number; energy: number }> = {
  plastic: { co2: 1.85, water: 38, energy: 5.6 },
  metal: { co2: 8.4, water: 54, energy: 14.2 },
  'paper and cardboard': { co2: 1.15, water: 26.5, energy: 4.1 },
  'electronic waste': { co2: 4.2, water: 45, energy: 9.5 },
  glass: { co2: 0.35, water: 8.5, energy: 1.2 },
  textile: { co2: 3.1, water: 120, energy: 6.2 },
  rubber: { co2: 1.45, water: 18, energy: 3.4 },
};

export const MarketHubPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [tab, setTab] = useState<'prices' | 'wanted' | 'leaderboard' | 'calculator'>('prices');
  const [benchmarks, setBenchmarks] = useState<Array<Record<string, unknown>>>([]);
  const [wanted, setWanted] = useState<Array<Record<string, unknown>>>([]);
  const [leaderboard, setLeaderboard] = useState<Array<Record<string, unknown>>>([]);
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [loading, setLoading] = useState(true);

  const [offerTarget, setOfferTarget] = useState<Record<string, unknown> | null>(null);
  const [offerQty, setOfferQty] = useState('');
  const [offerPrice, setOfferPrice] = useState('');
  const [offerMsg, setOfferMsg] = useState('');

  const [calcCat, setCalcCat] = useState('plastic');
  const [calcKg, setCalcKg] = useState('250');

  const loadAll = async () => {
    setLoading(true);
    try {
      const [b, w, l, cats] = await Promise.all([
        ecosystemApi.getBenchmarks(),
        ecosystemApi.getWanted({ status: 'OPEN' }),
        ecosystemApi.getLeaderboard(),
        materialApi.getCategories(true),
      ]);
      setBenchmarks(b);
      setWanted(w);
      setLeaderboard(l);
      setCategories(cats);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSubmitOffer = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!offerTarget) return;
    try {
      await ecosystemApi.submitWantedOffer(Number(offerTarget.id), {
        offeredQuantity: Number(offerQty),
        unitPrice: Number(offerPrice || 0),
        currency: offerTarget.currency || 'ETB',
        message: offerMsg,
      });
      showToast('Supply offer sent to buyer!', 'success');
      setOfferTarget(null);
      setOfferQty('');
      setOfferPrice('');
      setOfferMsg('');
      loadAll();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const kgNum = Math.max(0, Number(calcKg) || 0);
  const factor = IMPACT_FACTORS[calcCat] || { co2: 1.5, water: 22, energy: 3.8 };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <section className="border-b border-slate-200 mesh-hero py-10">
        <PageTransition className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <h1 className="font-display text-3xl font-extrabold text-slate-900">
            Circular Market Intelligence &amp; Demand Hub
          </h1>
          <p className="mt-2 max-w-2xl text-sm text-slate-600">
            Live Ethiopian recyclable commodity price benchmarks, reverse RFQ wanted tenders, sustainability rankings, and CO₂ impact estimator.
          </p>

          <div className="mt-6 flex flex-wrap gap-2">
            {[
              { id: 'prices', label: 'Spot Price Index' },
              { id: 'wanted', label: `Wanted Materials (${wanted.length})` },
              { id: 'leaderboard', label: 'Sustainability Leaderboard' },
              { id: 'calculator', label: 'CO₂ & Impact Calculator' },
            ].map((item) => (
              <button
                key={item.id}
                onClick={() => setTab(item.id as typeof tab)}
                className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
                  tab === item.id
                    ? 'bg-forest-700 text-white shadow-sm'
                    : 'bg-white/90 text-slate-700 border border-slate-200 hover:bg-forest-50'
                }`}
              >
                {item.label}
              </button>
            ))}
          </div>
        </PageTransition>
      </section>

      <main className="flex-1 mx-auto w-full max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        {loading ? (
          <LoadingSpinner label="Loading market intelligence..." />
        ) : tab === 'prices' ? (
          <div className="card overflow-hidden">
            <div className="border-b border-slate-200 px-5 py-4">
              <h2 className="font-display text-lg font-bold text-slate-900">Commodity Spot Price Benchmarks</h2>
              <p className="text-xs text-slate-500">Reference market prices across Ethiopian recycling hubs (per kg).</p>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">Hub / City</th>
                    <th className="px-4 py-3">Grade</th>
                    <th className="px-4 py-3">Min Price</th>
                    <th className="px-4 py-3">Market Avg</th>
                    <th className="px-4 py-3">Max Price</th>
                    <th className="px-4 py-3">Trend</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {benchmarks.map((b) => (
                    <tr key={String(b.id)} className="hover:bg-slate-50/70">
                      <td className="px-4 py-3 font-semibold text-slate-900">{String(b.category_name)}</td>
                      <td className="px-4 py-3 text-slate-600">{String(b.city)}</td>
                      <td className="px-4 py-3 text-xs font-medium">{String(b.grade).replace(/_/g, ' ')}</td>
                      <td className="px-4 py-3">{String(b.min_price)} {String(b.currency)}</td>
                      <td className="px-4 py-3 font-bold text-forest-700">{String(b.avg_price)} {String(b.currency)}</td>
                      <td className="px-4 py-3">{String(b.max_price)} {String(b.currency)}</td>
                      <td className="px-4 py-3">
                        <span className="inline-flex items-center gap-1 text-xs font-semibold">
                          {b.trend === 'UP' && <><TrendingUp className="h-4 w-4 text-emerald-600" /> Up</>}
                          {b.trend === 'DOWN' && <><TrendingDown className="h-4 w-4 text-red-600" /> Down</>}
                          {b.trend === 'STABLE' && <><Minus className="h-4 w-4 text-slate-500" /> Stable</>}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : tab === 'wanted' ? (
          <div className="space-y-4">
            {wanted.length === 0 ? (
              <div className="card p-8 text-center text-sm text-slate-500">
                No open buyer wanted requests yet. Verified recycling companies and collectors can post RFQs from their dashboard.
              </div>
            ) : (
              <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                {wanted.map((w) => (
                  <div key={String(w.id)} className="card-interactive p-5 flex flex-col justify-between">
                    <div>
                      <div className="flex items-start justify-between gap-2">
                        <span className="rounded-full bg-forest-50 px-2.5 py-0.5 text-xs font-semibold text-forest-800">
                          {String(w.category_name)} &bull; {String(w.frequency).replace(/_/g, ' ')}
                        </span>
                        <StatusBadge status={String(w.status)} />
                      </div>
                      <h3 className="mt-2 font-display text-lg font-bold text-slate-900">{String(w.title)}</h3>
                      <p className="mt-1 text-xs text-slate-600">{String(w.description)}</p>
                      <div className="mt-4 grid grid-cols-2 gap-2 text-xs text-slate-600 border-t border-slate-100 pt-3">
                        <span>Needed: <strong>{String(w.required_quantity)} {String(w.unit)}</strong></span>
                        <span>Target: <strong>{String(w.target_price)} {String(w.currency)}/{String(w.unit)}</strong></span>
                        <span>City: <strong>{String(w.city)}</strong></span>
                        <span>Buyer: <strong>{String(w.company_name || w.requester_name)}</strong></span>
                      </div>
                    </div>
                    {user?.role === 'MATERIAL_OWNER' && (
                      <button
                        onClick={() => {
                          setOfferTarget(w);
                          setOfferQty(String(w.required_quantity));
                          setOfferPrice(String(w.target_price));
                        }}
                        className="mt-4 btn-primary w-full text-xs"
                      >
                        <Megaphone className="h-4 w-4" /> Submit Supply Offer
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        ) : tab === 'leaderboard' ? (
          <div className="card overflow-hidden">
            <div className="border-b border-slate-200 px-5 py-4 flex items-center gap-2">
              <Award className="h-5 w-5 text-emerald-600" />
              <h2 className="font-display text-lg font-bold text-slate-900">Top Circular Economy Contributors</h2>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Rank</th>
                    <th className="px-4 py-3">Participant</th>
                    <th className="px-4 py-3">Role</th>
                    <th className="px-4 py-3">City</th>
                    <th className="px-4 py-3">Diverted (kg)</th>
                    <th className="px-4 py-3">CO₂ Saved (kg)</th>
                    <th className="px-4 py-3">Eco-Points</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {leaderboard.map((row, idx) => (
                    <tr key={String(row.id)}>
                      <td className="px-4 py-3 font-bold text-forest-700">#{idx + 1}</td>
                      <td className="px-4 py-3 font-semibold text-slate-900">{String(row.full_name)}</td>
                      <td className="px-4 py-3 text-xs">{String(row.role).replace(/_/g, ' ')}</td>
                      <td className="px-4 py-3 text-slate-600">{String(row.city || '—')}</td>
                      <td className="px-4 py-3">{Number(row.diverted_kg).toLocaleString()} kg</td>
                      <td className="px-4 py-3 text-emerald-700 font-semibold">{Number(row.co2_saved_kg).toLocaleString()} kg</td>
                      <td className="px-4 py-3 font-bold text-forest-800">{Number(row.eco_points).toLocaleString()} pts</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : (
          <div className="card p-6 max-w-2xl mx-auto space-y-5">
            <div className="flex items-center gap-2.5">
              <Calculator className="h-6 w-6 text-forest-700" />
              <h2 className="font-display text-xl font-bold text-slate-900">Environmental Impact &amp; Carbon Credit Estimator</h2>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Material Stream</label>
                <select value={calcCat} onChange={(e) => setCalcCat(e.target.value)} className="input-field">
                  {categories.map((c) => (
                    <option key={c.id} value={c.name.toLowerCase()}>{c.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Weight (kg)</label>
                <input type="number" min="1" value={calcKg} onChange={(e) => setCalcKg(e.target.value)} className="input-field" />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-4 sm:grid-cols-4 pt-2">
              <div className="rounded-xl bg-forest-50 p-4 text-center">
                <p className="text-xl font-bold text-forest-800">{(kgNum * factor.co2).toFixed(1)} kg</p>
                <p className="text-xs text-slate-600 mt-1">CO₂e Avoided</p>
              </div>
              <div className="rounded-xl bg-emerald-50 p-4 text-center">
                <p className="text-xl font-bold text-emerald-800">{(kgNum * factor.water).toFixed(0)} L</p>
                <p className="text-xs text-slate-600 mt-1">Water Saved</p>
              </div>
              <div className="rounded-xl bg-slate-100 p-4 text-center">
                <p className="text-xl font-bold text-slate-900">{(kgNum * factor.energy).toFixed(1)} kWh</p>
                <p className="text-xs text-slate-600 mt-1">Energy Saved</p>
              </div>
              <div className="rounded-xl bg-forest-900 p-4 text-center text-white">
                <p className="text-xl font-bold text-emerald-300">{((kgNum * factor.co2) / 1000).toFixed(3)}</p>
                <p className="text-xs text-slate-300 mt-1">Carbon Credits</p>
              </div>
            </div>
          </div>
        )}
      </main>

      <Modal open={!!offerTarget} onClose={() => setOfferTarget(null)} title={`Supply Offer: ${String(offerTarget?.title || '')}`}>
        <form onSubmit={handleSubmitOffer} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Offered Quantity ({String(offerTarget?.unit || 'kg')})</label>
            <input type="number" step="0.01" required value={offerQty} onChange={(e) => setOfferQty(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Unit Price ({String(offerTarget?.currency || 'ETB')})</label>
            <input type="number" step="0.01" required value={offerPrice} onChange={(e) => setOfferPrice(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Notes / Availability</label>
            <textarea rows={3} value={offerMsg} onChange={(e) => setOfferMsg(e.target.value)} className="input-field" />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setOfferTarget(null)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Submit Offer</button>
          </div>
        </form>
      </Modal>
      <Footer />
    </div>
  );
};
