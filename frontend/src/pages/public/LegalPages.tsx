import React from 'react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';

export const PrivacyPage: React.FC = () => (
  <div className="min-h-screen flex flex-col bg-white">
    <Navbar />
    <main className="flex-1 mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 space-y-4">
      <h1 className="text-2xl font-bold text-slate-900">Privacy Policy</h1>
      <p className="text-sm text-slate-600">
        RecycleConnect stores only the account, listing, request, and verification records needed to facilitate recyclable material matching safely. Passwords are hashed with BCrypt, sessions use HttpOnly cookies, and company verification documents are strictly restricted to the owning company and authorized platform administrators.
      </p>
    </main>
    <Footer />
  </div>
);

export const TermsPage: React.FC = () => (
  <div className="min-h-screen flex flex-col bg-white">
    <Navbar />
    <main className="flex-1 mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 space-y-4">
      <h1 className="text-2xl font-bold text-slate-900">Terms of Service</h1>
      <p className="text-sm text-slate-600">
        Users must provide accurate recyclable material quantities, quality grades, and business registration information. Prohibited or hazardous materials may be removed by platform administrators, and accounts engaging in fraudulent or abusive activity may be suspended.
      </p>
    </main>
    <Footer />
  </div>
);
