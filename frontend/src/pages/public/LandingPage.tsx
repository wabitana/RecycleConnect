import React, { Suspense, lazy, useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import gsap from 'gsap';
import {
  ArrowRight,
  CheckCircle2,
  Factory,
  Leaf,
  Package,
  Recycle,
  Search,
  ShieldCheck,
  Sparkles,
  Truck,
  Users,
} from 'lucide-react';
import { ecosystemApi, materialApi, publicApi } from '../../api/services';
import type { Material, MaterialCategory } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { MaterialCard } from '../../components/materials/MaterialCard';
import { ParticleNetworkCanvas } from '../../components/visuals/ParticleNetworkCanvas';
import { CircularVisualBoundary } from '../../components/visuals/CircularVisualBoundary';
import {
  AnimatedCounter,
  MagneticButton,
  ScrollReveal,
  StaggerGrid,
  usePrefersReducedMotion,
} from '../../components/visuals/MotionPrimitives';

const CircularEconomy3D = lazy(() => import('../../components/visuals/CircularEconomy3D'));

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
  const heroRef = useRef<HTMLDivElement | null>(null);
  const reducedMotion = usePrefersReducedMotion();

  const [searchTerm, setSearchTerm] = useState('');
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [benchmarks, setBenchmarks] = useState<Array<Record<string, unknown>>>([]);
  const [announcements, setAnnouncements] = useState<Array<{ id: number; title: string; content: string }>>([]);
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
    publicApi.getAnnouncements().then(setAnnouncements).catch(() => {});
    ecosystemApi.getBenchmarks().then(setBenchmarks).catch(() => {});
  }, []);

  useEffect(() => {
    const el = heroRef.current;
    if (!el || reducedMotion) return;
    const targets = el.querySelectorAll('.hero-stagger');
    if (targets.length === 0) return;

    const ctx = gsap.context(() => {
      gsap.fromTo(
        targets,
        { opacity: 0, y: 22 },
        {
          opacity: 1,
          y: 0,
          duration: 0.72,
          stagger: 0.09,
          ease: 'power3.out',
          clearProps: 'transform,opacity',
        }
      );
    }, el);
    return () => ctx.revert();
  }, [reducedMotion]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    navigate(searchTerm.trim() ? `/materials?search=${encodeURIComponent(searchTerm.trim())}` : '/materials');
  };

  return (
    <div className="min-h-screen flex flex-col bg-white overflow-x-hidden">
      <Navbar />
      {announcements.length > 0 && (
        <div className="bg-forest-900 text-emerald-100 px-4 py-2 text-center text-xs font-medium">
          <span className="font-bold text-emerald-300 mr-2">{announcements[0].title}:</span>
          {announcements[0].content}
        </div>
      )}
      {benchmarks.length > 0 && (
        <div className="border-b border-slate-200 bg-slate-900/95 text-slate-200 px-4 py-2 overflow-x-auto">
          <div className="mx-auto flex max-w-7xl items-center justify-between gap-6 text-xs whitespace-nowrap">
            <div className="flex items-center gap-5">
              <span className="font-bold uppercase tracking-wider text-emerald-400">Spot Index (ETB/kg):</span>
              {benchmarks.slice(0, 5).map((b) => (
                <span key={String(b.id)} className="text-slate-300">
                  <strong className="text-white">{String(b.category_name)}</strong>: {String(b.avg_price)} {String(b.currency)}
                </span>
              ))}
            </div>
            <Link to="/market-hub" className="font-semibold text-emerald-300 hover:underline shrink-0">
              Market Hub &amp; Wanted Board &rarr;
            </Link>
          </div>
        </div>
      )}

      {/* Hero Section with Mesh Gradient, Architectural Grid, Particle Canvas & 3D Scene */}
      <section className="relative border-b border-slate-200/80 mesh-hero overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-grid-architectural opacity-80" />
        <ParticleNetworkCanvas />
        <div className="pointer-events-none absolute -top-28 -left-28 h-80 w-80 rounded-full bg-emerald-300/20 blur-3xl animate-float-slow" />
        <div className="pointer-events-none absolute -bottom-24 right-10 h-96 w-96 rounded-full bg-forest-300/20 blur-3xl animate-pulse-soft" />

        <div ref={heroRef} className="relative mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8 lg:py-20">
          <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-12">
            <div className="lg:col-span-7 text-center lg:text-left">
              <div className="hero-stagger inline-flex items-center gap-2 rounded-full border border-forest-200/90 bg-white/90 px-4 py-1.5 text-xs font-semibold text-forest-800 shadow-sm backdrop-blur">
                <span className="relative flex h-2 w-2">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75" />
                  <span className="relative inline-flex h-2 w-2 rounded-full bg-emerald-600" />
                </span>
                <Recycle className="h-3.5 w-3.5 text-emerald-600" />
                Circular Economy Marketplace for Ethiopia
              </div>

              <h1 className="hero-stagger mt-6 font-display text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl lg:text-[3.4rem] lg:leading-[1.08]">
                Turn Recyclable Materials into{' '}
                <span className="bg-gradient-to-r from-forest-700 via-emerald-600 to-forest-800 bg-clip-text text-transparent">
                  Reliable Value
                </span>
              </h1>

              <p className="hero-stagger mt-5 max-w-2xl mx-auto lg:mx-0 text-base sm:text-lg leading-relaxed text-slate-600">
                RecycleConnect links households, businesses, independent collectors, and verified recycling companies for transparent collection, fair pricing, and measurable environmental impact.
              </p>

              <form onSubmit={handleSearch} className="hero-stagger mt-8 flex flex-col sm:flex-row gap-3 max-w-xl mx-auto lg:mx-0">
                <div className="relative flex-1">
                  <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-5 w-5 text-slate-400" />
                  <input
                    type="text"
                    value={searchTerm}
                    onChange={(e) => setSearchTerm(e.target.value)}
                    placeholder="Search plastic PET, cardboard, aluminum, Addis Ababa..."
                    className="input-field pl-11 py-3.5 text-base shadow-sm bg-white/95"
                  />
                </div>
                <MagneticButton>
                  <button type="submit" className="btn-primary w-full sm:w-auto py-3.5 px-6 text-base shadow-md shadow-forest-900/15">
                    Search Materials
                  </button>
                </MagneticButton>
              </form>

              <div className="hero-stagger mt-6 flex flex-wrap items-center justify-center lg:justify-start gap-4 text-sm">
                <Link to="/register" className="group font-semibold text-forest-700 hover:text-forest-800 inline-flex items-center gap-1.5">
                  List Your Materials
                  <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-1" />
                </Link>
                <span className="text-slate-300">|</span>
                <Link to="/materials" className="font-medium text-slate-600 hover:text-forest-700 transition">
                  Explore All Listings
                </Link>
              </div>
            </div>

            {/* Lazy-Loaded Interactive 3D Scene */}
            <div className="lg:col-span-5 hero-stagger">
              <CircularVisualBoundary>
                <Suspense
                  fallback={
                    <div className="flex h-[320px] sm:h-[380px] items-center justify-center">
                      <div className="glass-panel h-56 w-56 rounded-full animate-pulse flex items-center justify-center">
                        <Recycle className="h-10 w-10 text-forest-600" />
                      </div>
                    </div>
                  }
                >
                  <CircularEconomy3D />
                </Suspense>
              </CircularVisualBoundary>
            </div>
          </div>

          {/* Glassmorphic Real Database Impact Statistics */}
          <StaggerGrid className="mt-12 grid grid-cols-2 gap-4 lg:grid-cols-4">
            <div className="glass-panel p-5 text-center transition-transform duration-300 hover:-translate-y-1">
              <p className="font-display text-2xl sm:text-3xl font-extrabold text-forest-700">
                <AnimatedCounter value={stats?.availableMaterials} />
              </p>
              <p className="mt-1 text-xs font-semibold uppercase tracking-wider text-slate-500">Active Material Listings</p>
            </div>
            <div className="glass-panel p-5 text-center transition-transform duration-300 hover:-translate-y-1">
              <p className="font-display text-2xl sm:text-3xl font-extrabold text-forest-700">
                <AnimatedCounter value={stats?.verifiedCompanies} />
              </p>
              <p className="mt-1 text-xs font-semibold uppercase tracking-wider text-slate-500">Verified Recycling Companies</p>
            </div>
            <div className="glass-panel p-5 text-center transition-transform duration-300 hover:-translate-y-1">
              <p className="font-display text-2xl sm:text-3xl font-extrabold text-forest-700">
                <AnimatedCounter value={stats?.completedCollections} />
              </p>
              <p className="mt-1 text-xs font-semibold uppercase tracking-wider text-slate-500">Completed Collections</p>
            </div>
            <div className="glass-panel p-5 text-center transition-transform duration-300 hover:-translate-y-1">
              <p className="font-display text-2xl sm:text-3xl font-extrabold text-emerald-700">
                <AnimatedCounter value={stats ? Number(stats.totalRecycledQuantity) : null} suffix=" kg" />
              </p>
              <p className="mt-1 text-xs font-semibold uppercase tracking-wider text-slate-500">Material Volume Diverted</p>
            </div>
          </StaggerGrid>
        </div>
      </section>

      {/* Browse Categories */}
      <section className="py-16 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <ScrollReveal className="flex items-end justify-between mb-8">
            <div>
              <span className="text-xs font-bold uppercase tracking-widest text-emerald-700">Material Streams</span>
              <h2 className="mt-1 font-display text-2xl sm:text-3xl font-bold text-slate-900">Browse Material Categories</h2>
              <p className="mt-1 text-sm text-slate-600">Discover sorted and raw recyclable streams across Ethiopia.</p>
            </div>
            <Link to="/materials" className="text-sm font-semibold text-forest-700 hover:underline inline-flex items-center gap-1">
              View All <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </ScrollReveal>

          <StaggerGrid className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/materials?categoryId=${cat.id}`}
                className="card-interactive group flex items-start gap-4 p-5"
              >
                <div className="rounded-xl bg-gradient-to-br from-forest-50 to-emerald-50 p-3 text-forest-700 ring-1 ring-forest-100 transition-transform duration-300 group-hover:scale-110">
                  <Package className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="font-display font-semibold text-slate-900 truncate group-hover:text-forest-700 transition-colors">
                      {cat.name}
                    </h3>
                    <span className="rounded-full bg-forest-50 border border-forest-100 px-2.5 py-0.5 text-xs font-semibold text-forest-700">
                      {cat.materialCount}
                    </span>
                  </div>
                  <p className="mt-1 text-xs leading-relaxed text-slate-500 line-clamp-2">{cat.description}</p>
                </div>
              </Link>
            ))}
          </StaggerGrid>
        </div>
      </section>

      {/* Featured / Latest Materials */}
      <section className="relative py-16 bg-slate-50 border-y border-slate-200/80 overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-dot-matrix opacity-40" />
        <div className="relative mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <ScrollReveal className="flex flex-wrap items-end justify-between gap-4 mb-8">
            <div>
              <span className="text-xs font-bold uppercase tracking-widest text-emerald-700">Live Marketplace</span>
              <h2 className="mt-1 font-display text-2xl sm:text-3xl font-bold text-slate-900">Available Recyclable Materials</h2>
              <p className="mt-1 text-sm text-slate-600">Live listings published by material owners.</p>
            </div>
            <Link to="/materials" className="btn-secondary py-2">
              Browse Marketplace
            </Link>
          </ScrollReveal>

          {materials.length === 0 ? (
            <div className="card p-10 text-center text-sm text-slate-500">
              No active listings found yet. Register as a Material Owner to publish the first listing!
            </div>
          ) : (
            <StaggerGrid className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {materials.map((m) => (
                <MaterialCard key={m.id} material={m} />
              ))}
            </StaggerGrid>
          )}
        </div>
      </section>

      {/* How It Works */}
      <section className="py-16 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <ScrollReveal className="text-center max-w-2xl mx-auto mb-12">
            <span className="text-xs font-bold uppercase tracking-widest text-emerald-700">Structured Workflow</span>
            <h2 className="mt-1 font-display text-2xl sm:text-3xl font-bold text-slate-900">How RecycleConnect Works</h2>
            <p className="mt-2 text-sm text-slate-600">A structured, safe workflow from material listing to verified completion.</p>
          </ScrollReveal>

          <StaggerGrid className="grid grid-cols-1 gap-6 md:grid-cols-3">
            <div className="card-interactive relative p-7">
              <div className="mb-5 inline-flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br from-forest-600 to-forest-800 text-white font-bold shadow-md shadow-forest-900/15">
                1
              </div>
              <h3 className="font-display text-lg font-bold text-slate-900">Publish Available Materials</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Households and businesses list material category, weight or units, quality, location, photos, and pricing in ETB or donation status.
              </p>
            </div>
            <div className="card-interactive relative p-7">
              <div className="mb-5 inline-flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-600 to-forest-700 text-white font-bold shadow-md shadow-forest-900/15">
                2
              </div>
              <h3 className="font-display text-lg font-bold text-slate-900">Match &amp; Reserve Safely</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Collectors and verified recycling companies submit requests for exact quantities. Accepting a request atomically reserves inventory.
              </p>
            </div>
            <div className="card-interactive relative p-7">
              <div className="mb-5 inline-flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br from-forest-700 to-forest-900 text-white font-bold shadow-md shadow-forest-900/15">
                3
              </div>
              <h3 className="font-display text-lg font-bold text-slate-900">Coordinate &amp; Complete</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Participants message inside the platform, mark collection ready, and confirm completion with full transaction tracking.
              </p>
            </div>
          </StaggerGrid>
        </div>
      </section>

      {/* Benefits by Actor (Dark Mesh Forest Showcase) */}
      <section className="relative py-18 py-16 mesh-dark-forest text-white overflow-hidden">
        <div className="pointer-events-none absolute -top-24 left-1/3 h-72 w-72 rounded-full bg-emerald-400/10 blur-3xl" />
        <div className="relative mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <ScrollReveal className="text-center max-w-2xl mx-auto mb-12">
            <span className="text-xs font-bold uppercase tracking-widest text-emerald-300">Built For Every Participant</span>
            <h2 className="mt-1 font-display text-2xl sm:text-3xl font-bold text-white">Value Across the Entire Recycling Chain</h2>
          </ScrollReveal>

          <StaggerGrid className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            <div className="glass-dark p-7 transition-transform duration-300 hover:-translate-y-1">
              <div className="inline-flex rounded-xl bg-emerald-500/15 p-3 text-emerald-300 mb-4">
                <Users className="h-6 w-6" />
              </div>
              <h3 className="font-display text-lg font-bold">For Material Owners</h3>
              <ul className="mt-4 space-y-2.5 text-sm text-slate-200">
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Monetize or donate sorted recyclables</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Compare incoming offers and control approvals</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Track partial and bulk pickups without overbooking</li>
              </ul>
            </div>

            <div className="glass-dark p-7 transition-transform duration-300 hover:-translate-y-1">
              <div className="inline-flex rounded-xl bg-emerald-500/15 p-3 text-emerald-300 mb-4">
                <Truck className="h-6 w-6" />
              </div>
              <h3 className="font-display text-lg font-bold">For Individual Collectors</h3>
              <ul className="mt-4 space-y-2.5 text-sm text-slate-200">
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Search materials by city, category, and price</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Request flexible quantities with transparent status</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Coordinate pickup directly with material owners</li>
              </ul>
            </div>

            <div className="glass-dark p-7 transition-transform duration-300 hover:-translate-y-1">
              <div className="inline-flex rounded-xl bg-emerald-500/15 p-3 text-emerald-300 mb-4">
                <Factory className="h-6 w-6" />
              </div>
              <h3 className="font-display text-lg font-bold">For Recycling Companies</h3>
              <ul className="mt-4 space-y-2.5 text-sm text-slate-200">
                <li className="flex items-start gap-2.5"><ShieldCheck className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Admin-verified trust badge for bulk procurement</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Filter high-volume industrial and baled feedstock</li>
                <li className="flex items-start gap-2.5"><CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" /> Centralized team, document, and collection history</li>
              </ul>
            </div>
          </StaggerGrid>
        </div>
      </section>

      {/* Sample Testimonials */}
      <section className="py-16 bg-slate-50 border-t border-slate-200/80">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <ScrollReveal className="text-center mb-10">
            <h2 className="font-display text-2xl sm:text-3xl font-bold text-slate-900">Community Voices</h2>
            <p className="mt-1 text-xs font-semibold uppercase tracking-widest text-slate-500">
              Sample Demonstration Testimonials
            </p>
          </ScrollReveal>
          <StaggerGrid className="grid grid-cols-1 gap-6 md:grid-cols-3">
            {SAMPLE_TESTIMONIALS.map((t) => (
              <div key={t.name} className="card-interactive p-6 flex flex-col justify-between">
                <p className="text-sm leading-relaxed text-slate-600 italic">&ldquo;{t.quote}&rdquo;</p>
                <div className="mt-5 pt-4 border-t border-slate-100">
                  <p className="text-sm font-bold text-slate-900">{t.name}</p>
                  <p className="text-xs text-slate-500">{t.role}</p>
                </div>
              </div>
            ))}
          </StaggerGrid>
        </div>
      </section>

      {/* Final CTA */}
      <section className="py-16 bg-white">
        <ScrollReveal className="mx-auto max-w-4xl px-4 text-center sm:px-6 lg:px-8">
          <div className="relative overflow-hidden rounded-3xl border border-forest-200/80 mesh-hero p-8 sm:p-12 shadow-lg shadow-forest-950/5">
            <div className="pointer-events-none absolute inset-0 bg-grid-architectural opacity-50" />
            <div className="relative">
              <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-forest-700 text-white shadow-md shadow-forest-900/20">
                <Sparkles className="h-6 w-6" />
              </div>
              <h2 className="font-display text-2xl sm:text-3xl font-bold text-slate-900">Ready to Join the Circular Economy?</h2>
              <p className="mt-2.5 max-w-xl mx-auto text-sm sm:text-base text-slate-600">
                Create your account as a Material Owner, Individual Collector, or Recycling Company today.
              </p>
              <div className="mt-7 flex flex-wrap justify-center gap-3">
                <MagneticButton>
                  <Link to="/register" className="btn-primary px-6 py-3">Create Account</Link>
                </MagneticButton>
                <Link to="/materials" className="btn-secondary px-6 py-3">Browse Materials</Link>
              </div>
            </div>
          </div>
        </ScrollReveal>
      </section>

      <Footer />
    </div>
  );
};
