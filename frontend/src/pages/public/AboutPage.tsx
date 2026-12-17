import React from 'react';
import { Link } from 'react-router-dom';
import { Globe, Leaf, Recycle, ShieldCheck } from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';

export const AboutPage: React.FC = () => (
  <div className="min-h-screen flex flex-col bg-white">
    <Navbar />
    <main className="flex-1 mx-auto max-w-5xl px-4 py-12 sm:px-6 lg:px-8 space-y-12">
      <section className="text-center max-w-3xl mx-auto">
        <h1 className="text-3xl font-bold text-slate-900 sm:text-4xl">About RecycleConnect</h1>
        <p className="mt-4 text-base text-slate-600">
          RecycleConnect is a digital recyclable material matching marketplace engineered to reduce landfill pollution, formalize recovery supply chains, and empower communities across Ethiopia and beyond.
        </p>
      </section>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="card p-6">
          <Leaf className="h-6 w-6 text-forest-700 mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Our Environmental Mission</h2>
          <p className="mt-2 text-sm text-slate-600">
            Rapid urbanization produces growing streams of recoverable plastic, paper, glass, metal, and e-waste. By connecting material owners directly with collectors and processors, we divert valuable resources away from open dumping and incineration.
          </p>
        </div>

        <div className="card p-6">
          <Recycle className="h-6 w-6 text-forest-700 mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Circular Economy Principles</h2>
          <p className="mt-2 text-sm text-slate-600">
            Instead of a linear &ldquo;take-make-dispose&rdquo; model, RecycleConnect keeps secondary raw materials circulating inside local manufacturing—lowering virgin resource extraction and creating sustainable livelihoods.
          </p>
        </div>

        <div className="card p-6">
          <ShieldCheck className="h-6 w-6 text-forest-700 mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Verified Trust & Transparency</h2>
          <p className="mt-2 text-sm text-slate-600">
            Recycling companies undergo administrator document verification before placing bulk requests, while atomic quantity reservations ensure listed inventory is never double-promised.
          </p>
        </div>

        <div className="card p-6">
          <Globe className="h-6 w-6 text-forest-700 mb-3" />
          <h2 className="text-lg font-bold text-slate-900">Built for Ethiopia, Ready to Scale</h2>
          <p className="mt-2 text-sm text-slate-600">
            Starting with Ethiopian Birr (ETB) and major urban hubs including Addis Ababa, Adama, Hawassa, and Dire Dawa, the platform supports multi-currency and multi-region expansion.
          </p>
        </div>
      </div>

      <div className="text-center">
        <Link to="/materials" className="btn-primary">Explore Available Materials</Link>
      </div>
    </main>
    <Footer />
  </div>
);
