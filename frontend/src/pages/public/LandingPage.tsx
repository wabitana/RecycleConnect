import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Building2,
  CheckCircle2,
  Factory,
  Leaf,
  Package,
  Recycle,
  Search,
  ShieldCheck,
  Truck,
  Users,
} from 'lucide-react';
import { materialApi, publicApi } from '../../api/services';
import type { Material, MaterialCategory } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { MaterialCard } from '../../components/materials/MaterialCard';

const SAMPLE_TESTIMONIALS = [
  {
    name: 'Hanna Tadesse',
    role: 'Hotel Operations Manager, Addis Ababa (Sample)',
    quote:
      'Instead of discarding sorted PET bottles and cardboard boxes, our facility now connects with reliable collectors every week.',
  },
  {
    name: 'Bereket Girma',
    role: 'Independent Collector, Adama (Sample)',
    quote:
      'Finding consistent aluminum and paper suppliers used to take days of phone calls. RecycleConnect lets me request batches directly.',
  },
  {
    name: 'Selamawit Bekele',
    role: 'Procurement Lead, Verified Plastics Recycler (Sample)',
    quote:
      'Verified company status gives suppliers confidence to reserve bulk quantities with clear timelines and transparent pricing.',
  },
];

export const LandingPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchTerm, setSearchTerm] = useState('');
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [stats, setStats] = useState<{
    availableMaterials: number;
    verifiedCompanies: number;
    completedCollections: number;
    totalRecycledQuantity: number;
  } | null>(null);

  useEffect(() => {
    materialApi.getCategories(true).then(setCategories).catch(() => {});
    materialApi.search({ page: 1, pageSize: 6, sortBy: 'newest' }).then((res) => setMaterials(res.items)).catch(() => {});
    publicApi.getStats().then(setStats).catch(() => {});
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    navigate(searchTerm.trim() ? `/materials?search=${encodeURIComponent(searchTerm.trim())}` : '/materials');
  };

  return (
    <div className="min-h-screen flex flex-col bg-white">
      <Navbar />

      {/* Hero Section */}
      <section className="relative border-b border-slate-200 bg-gradient-to-b from-forest-50/80 to-white">
        <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
          <div className="mx-auto max-w-3xl text-center">
            <span className="inline-flex items-center gap-1.5 rounded-full border border-forest-200 bg-white px-3.5 py-1 text-xs font-semibold text-forest-800 shadow-sm">
              <Recycle className="h-3.5 w-3.5 text-emerald-600" />
              Circular Economy Marketplace for Ethiopia
            </span>
            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl">
              Turn Recyclable Materials into Reliable Value
            </h1>
            <p className="mt-4 text-lg text-slate-600">
              RecycleConnect links households, businesses, independent collectors, and verified recycling companies for transparent collection, fair pricing, and measurable environmental impact.
            </p>

            <form onSubmit={handleSearch} className="mt-8 flex flex-col sm:flex-row gap-3 max-w-2xl mx-auto">
              <div className="relative flex-1">
                <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-5 w-5 text-slate-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Search plastic PET, cardboard, aluminum, Addis Ababa..."
                  className="input-field pl-11 py-3.5 text-base shadow-sm"
                />
              </div>
              <button type="submit" className="btn-primary py-3.5 px-6 text-base">
                Search Materials
              </button>
            </form>

            <div className="mt-6 flex flex-wrap items-center justify-center gap-4 text-sm">
              <Link to="/register" className="font-semibold text-forest-700 hover:text-forest-800 inline-flex items-center gap-1">
                List Your Materials <ArrowRight className="h-4 w-4" />
              </Link>
              <span className="text-slate-300">|</span>
              <Link to="/materials" className="font-medium text-slate-600 hover:text-slate-900">
                Explore All Listings
              </Link>
            </div>
          </div>

          {/* Real Database Impact Statistics */}
          <div className="mt-14 grid grid-cols-2 gap-4 lg:grid-cols-4">
            <div className="card p-5 text-center">
              <p className="text-2xl font-bold text-forest-700">{stats ? stats.availableMaterials : '—'}</p>
              <p className="mt-1 text-xs font-medium text-slate-500">Active Material Listings</p>
            </div>
            <div className="card p-5 text-center">
              <p className="text-2xl font-bold text-forest-700">{stats ? stats.verifiedCompanies : '—'}</p>
              <p className="mt-1 text-xs font-medium text-slate-500">Verified Recycling Companies</p>
            </div>
            <div className="card p-5 text-center">
              <p className="text-2xl font-bold text-forest-700">{stats ? stats.completedCollections : '—'}</p>
              <p className="mt-1 text-xs font-medium text-slate-500">Completed Collections</p>
            </div>
            <div className="card p-5 text-center">
              <p className="text-2xl font-bold text-forest-700">
                {stats ? `${Number(stats.totalRecycledQuantity).toLocaleString()} kg` : '—'}
              </p>
              <p className="mt-1 text-xs font-medium text-slate-500">Material Volume Diverted</p>
            </div>
          </div>
        </div>
      </section>

      {/* Browse Categories */}
      <section className="py-14 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex items-end justify-between mb-8">
            <div>
              <h2 className="text-2xl font-bold text-slate-900">Browse Material Categories</h2>
              <p className="mt-1 text-sm text-slate-600">Discover sorted and raw recyclable streams across Ethiopia.</p>
            </div>
            <Link to="/materials" className="text-sm font-semibold text-forest-700 hover:underline">
              View All
            </Link>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/materials?categoryId=${cat.id}`}
                className="card flex items-start gap-4 p-4 transition hover:border-forest-300 hover:shadow-md"
              >
                <div className="rounded-lg bg-forest-50 p-2.5 text-forest-700">
                  <Package className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="font-semibold text-slate-900 truncate">{cat.name}</h3>
                    <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">
                      {cat.materialCount}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-slate-500 line-clamp-2">{cat.description}</p>
                </div>
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* Featured / Latest Materials */}
      <section className="py-14 bg-slate-50 border-y border-slate-200">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex items-end justify-between mb-8">
            <div>
              <h2 className="text-2xl font-bold text-slate-900">Available Recyclable Materials</h2>
              <p className="mt-1 text-sm text-slate-600">Live listings published by material owners.</p>
            </div>
            <Link to="/materials" className="btn-secondary py-2">
              Browse Marketplace
            </Link>
          </div>

          {materials.length === 0 ? (
            <div className="card p-10 text-center text-sm text-slate-500">
              No active listings found yet. Register as a Material Owner to publish the first listing!
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {materials.map((m) => (
                <MaterialCard key={m.id} material={m} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* How It Works */}
      <section className="py-16 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <h2 className="text-2xl font-bold text-slate-900">How RecycleConnect Works</h2>
            <p className="mt-2 text-sm text-slate-600">A structured, safe workflow from material listing to verified completion.</p>
          </div>
          <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
            <div className="card p-6">
              <div className="mb-4 inline-flex h-10 w-10 items-center justify-center rounded-lg bg-forest-700 text-white font-bold">1</div>
              <h3 className="text-base font-semibold text-slate-900">Publish Available Materials</h3>
              <p className="mt-2 text-sm text-slate-600">
                Households and businesses list material category, weight or units, quality, location, photos, and pricing in ETB or donation status.
              </p>
            </div>
            <div className="card p-6">
              <div className="mb-4 inline-flex h-10 w-10 items-center justify-center rounded-lg bg-forest-700 text-white font-bold">2</div>
              <h3 className="text-base font-semibold text-slate-900">Match & Reserve Safely</h3>
              <p className="mt-2 text-sm text-slate-600">
                Collectors and verified recycling companies submit requests for exact quantities. Accepting a request atomically reserves inventory.
              </p>
            </div>
            <div className="card p-6">
              <div className="mb-4 inline-flex h-10 w-10 items-center justify-center rounded-lg bg-forest-700 text-white font-bold">3</div>
              <h3 className="text-base font-semibold text-slate-900">Coordinate & Complete</h3>
              <p className="mt-2 text-sm text-slate-600">
                Participants message inside the platform, mark collection ready, and confirm completion with full transaction tracking.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Benefits by Actor */}
      <section className="py-16 bg-forest-900 text-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
            <div className="rounded-xl bg-white/5 border border-white/10 p-6">
              <Users className="h-7 w-7 text-emerald-400 mb-3" />
              <h3 className="text-lg font-bold">For Material Owners</h3>
              <ul className="mt-3 space-y-2 text-sm text-slate-200">
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Monetize or donate sorted recyclables</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Compare incoming offers and control approvals</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Track partial and bulk pickups without overbooking</li>
              </ul>
            </div>

            <div className="rounded-xl bg-white/5 border border-white/10 p-6">
              <Truck className="h-7 w-7 text-emerald-400 mb-3" />
              <h3 className="text-lg font-bold">For Individual Collectors</h3>
              <ul className="mt-3 space-y-2 text-sm text-slate-200">
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Search materials by city, category, and price</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Request flexible quantities with transparent status</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Coordinate pickup directly with material owners</li>
              </ul>
            </div>

            <div className="rounded-xl bg-white/5 border border-white/10 p-6">
              <Factory className="h-7 w-7 text-emerald-400 mb-3" />
              <h3 className="text-lg font-bold">For Recycling Companies</h3>
              <ul className="mt-3 space-y-2 text-sm text-slate-200">
                <li className="flex items-start gap-2"><ShieldCheck className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Admin-verified trust badge for bulk procurement</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Filter high-volume industrial and baled feedstock</li>
                <li className="flex items-start gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Centralized team, document, and collection history</li>
              </ul>
            </div>
          </div>
        </div>
      </section>

      {/* Sample Testimonials */}
      <section className="py-14 bg-slate-50 border-t border-slate-200">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="text-center mb-10">
            <h2 className="text-2xl font-bold text-slate-900">Community Voices</h2>
            <p className="mt-1 text-xs font-medium uppercase tracking-wider text-slate-500">
              Sample Demonstration Testimonials
            </p>
          </div>
          <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
            {SAMPLE_TESTIMONIALS.map((t) => (
              <div key={t.name} className="card p-6">
                <p className="text-sm text-slate-600 italic">&ldquo;{t.quote}&rdquo;</p>
                <div className="mt-4 pt-3 border-t border-slate-100">
                  <p className="text-sm font-semibold text-slate-900">{t.name}</p>
                  <p className="text-xs text-slate-500">{t.role}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Final CTA */}
      <section className="py-14 bg-white">
        <div className="mx-auto max-w-4xl px-4 text-center sm:px-6 lg:px-8">
          <div className="rounded-2xl border border-forest-200 bg-forest-50 p-8 sm:p-10">
            <Leaf className="mx-auto h-8 w-8 text-forest-700 mb-3" />
            <h2 className="text-2xl font-bold text-slate-900">Ready to Join the Circular Economy?</h2>
            <p className="mt-2 text-sm text-slate-600">
              Create your account as a Material Owner, Individual Collector, or Recycling Company today.
            </p>
            <div className="mt-6 flex flex-wrap justify-center gap-3">
              <Link to="/register" className="btn-primary">Create Account</Link>
              <Link to="/materials" className="btn-secondary">Browse Materials</Link>
            </div>
          </div>
        </div>
      </section>

      <Footer />
    </div>
  );
};
