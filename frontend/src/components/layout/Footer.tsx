import React from 'react';
import { Link } from 'react-router-dom';
import { Leaf, Mail, MapPin, Phone } from 'lucide-react';

export const Footer: React.FC = () => (
  <footer className="border-t border-slate-200 bg-slate-900 text-slate-300">
    <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
      <div className="grid grid-cols-1 gap-8 md:grid-cols-4">
        <div>
          <div className="flex items-center gap-2 text-white">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-forest-600">
              <Leaf className="h-4 w-4" />
            </div>
            <span className="text-lg font-bold">RecycleConnect</span>
          </div>
          <p className="mt-3 text-sm text-slate-400">
            Connecting households, businesses, independent collectors, and verified recycling companies across Ethiopia to accelerate the circular economy.
          </p>
        </div>

        <div>
          <h4 className="text-sm font-semibold uppercase tracking-wider text-white">Marketplace</h4>
          <ul className="mt-3 space-y-2 text-sm">
            <li><Link to="/materials" className="hover:text-emerald-400">Browse Materials</Link></li>
            <li><Link to="/register" className="hover:text-emerald-400">List Recyclables</Link></li>
            <li><Link to="/register" className="hover:text-emerald-400">Register Recycling Company</Link></li>
          </ul>
        </div>

        <div>
          <h4 className="text-sm font-semibold uppercase tracking-wider text-white">Platform</h4>
          <ul className="mt-3 space-y-2 text-sm">
            <li><Link to="/about" className="hover:text-emerald-400">About & Mission</Link></li>
            <li><Link to="/contact" className="hover:text-emerald-400">Contact Support</Link></li>
            <li><Link to="/privacy" className="hover:text-emerald-400">Privacy Policy</Link></li>
            <li><Link to="/terms" className="hover:text-emerald-400">Terms of Service</Link></li>
          </ul>
        </div>

        <div>
          <h4 className="text-sm font-semibold uppercase tracking-wider text-white">Contact</h4>
          <ul className="mt-3 space-y-2 text-sm text-slate-400">
            <li className="flex items-center gap-2"><MapPin className="h-4 w-4 text-emerald-400" /> Addis Ababa, Ethiopia</li>
            <li className="flex items-center gap-2"><Mail className="h-4 w-4 text-emerald-400" /> support@recycleconnect.et</li>
            <li className="flex items-center gap-2"><Phone className="h-4 w-4 text-emerald-400" /> +251 11 000 0000</li>
          </ul>
        </div>
      </div>

      <div className="mt-10 border-t border-slate-800 pt-6 text-center text-xs text-slate-500">
        &copy; {new Date().getFullYear()} RecycleConnect Ethiopia. Promoting transparent recyclable material recovery.
      </div>
    </div>
  </footer>
);
