import React from 'react';
import { Link } from 'react-router-dom';
import { Globe, Leaf, Recycle, ShieldCheck } from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { PageTransition, ScrollReveal, StaggerGrid } from '../../components/visuals/MotionPrimitives';

export const AboutPage: React.FC = () => (
  <div className="min-h-screen flex flex-col bg-white">
    <Navbar />
    <main className="flex-1">
      <section className="relative border-b border-slate-200/80 mesh-hero overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-grid-architectural opacity-60" />
        <PageTransition className="relative mx-auto max-w-4xl px-4 py-14 text-center sm:px-6 lg:px-8">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-forest-200 bg-white/90 px-3.5 py-1 text-xs font-semibold text-forest-800 shadow-sm">
            <Leaf className="h-3.5 w-3.5 text-emerald-600" /> Our Mission &amp; Vision
          </span>
          <h1 className="mt-4 font-display text-3xl font-extrabold text-slate-900 sm:text-4xl">About RecycleConnect</h1>
          <p className="mt-4 text-base leading-relaxed text-slate-600">
            RecycleConnect is a digital recyclable material matching marketplace engineered to reduce landfill pollution, formalize recovery supply chains, and empower communities across Ethiopia and beyond.
          </p>
        </PageTransition>
      </section>

      <section className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8 space-y-12">
        <StaggerGrid className="grid grid-cols-1 gap-6 md:grid-cols-2">
          <div className="card-interactive p-7">
            <div className="inline-flex rounded-xl bg-forest-50 p-2.5 text-forest-700 mb-3">
              <Leaf className="h-6 w-6" />
            </div>
            <h2 className="font-display text-lg font-bold text-slate-900">Our Environmental Mission</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              Rapid urbanization produces growing streams of recoverable plastic, paper, glass, metal, and e-waste. By connecting material owners directly with collectors and processors, we divert valuable resources away from open dumping and incineration.
            </p>
          </div>

          <div className="card-interactive p-7">
            <div className="inline-flex rounded-xl bg-forest-50 p-2.5 text-forest-700 mb-3">
              <Recycle className="h-6 w-6" />
            </div>
            <h2 className="font-display text-lg font-bold text-slate-900">Circular Economy Principles</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              Instead of a linear &ldquo;take-make-dispose&rdquo; model, RecycleConnect keeps secondary raw materials circulating inside local manufacturing—lowering virgin resource extraction and creating sustainable livelihoods.
            </p>
          </div>

          <div className="card-interactive p-7">
            <div className="inline-flex rounded-xl bg-forest-50 p-2.5 text-forest-700 mb-3">
              <ShieldCheck className="h-6 w-6" />
            </div>
            <h2 className="font-display text-lg font-bold text-slate-900">Verified Trust &amp; Transparency</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              Recycling companies undergo administrator document verification before placing bulk requests, while atomic quantity reservations ensure listed inventory is never double-promised.
            </p>
          </div>

          <div className="card-interactive p-7">
            <div className="inline-flex rounded-xl bg-forest-50 p-2.5 text-forest-700 mb-3">
              <Globe className="h-6 w-6" />
            </div>
            <h2 className="font-display text-lg font-bold text-slate-900">Built for Ethiopia, Ready to Scale</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              Starting with Ethiopian Birr (ETB) and major urban hubs including Addis Ababa, Adama, Hawassa, and Dire Dawa, the platform supports multi-currency and multi-region expansion.
            </p>
          </div>
        </StaggerGrid>

        <ScrollReveal className="text-center">
          <Link to="/materials" className="btn-primary px-6 py-3">Explore Available Materials</Link>
        </ScrollReveal>
      </section>
    </main>
    <Footer />
  </div>
);
