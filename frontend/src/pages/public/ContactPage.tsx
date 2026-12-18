import React, { useState } from 'react';
import { CheckCircle2, Mail, MapPin, Phone, Send } from 'lucide-react';
import { publicApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';

export const ContactPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [name, setName] = useState(user?.fullName || '');
  const [email, setEmail] = useState(user?.email || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [category, setCategory] = useState('GENERAL');
  const [subject, setSubject] = useState('');
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await publicApi.submitContact({ name, email, phone, category, subject, message });
      setSubmitted(true);
      showToast('Message sent! Check your email for confirmation.', 'success');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="flex-1 mx-auto w-full max-w-5xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-8 lg:grid-cols-5">
          <div className="lg:col-span-2 space-y-6">
            <div>
              <span className="rounded-full border border-forest-200 bg-forest-50 px-3 py-1 text-xs font-semibold text-forest-800">
                Direct Email Support
              </span>
              <h1 className="mt-3 font-display text-3xl font-extrabold text-slate-900">Contact RecycleConnect</h1>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Questions about bulk recycling partnerships, pickup coordination, company verification, or technical integrations? Send us a message directly — our team responds by email.
              </p>
            </div>

            <div className="card p-5 space-y-4 text-sm text-slate-700">
              <div className="flex items-start gap-3">
                <MapPin className="h-5 w-5 text-forest-700 shrink-0 mt-0.5" />
                <div>
                  <p className="font-semibold text-slate-900">Addis Ababa Operations Hub</p>
                  <p className="text-xs text-slate-500">Bole Sub-City, Addis Ababa, Ethiopia</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <Mail className="h-5 w-5 text-forest-700 shrink-0 mt-0.5" />
                <div>
                  <p className="font-semibold text-slate-900">Email Inquiries</p>
                  <p className="text-xs text-slate-500">Forwarded straight to our support mailbox with automated confirmation.</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <Phone className="h-5 w-5 text-forest-700 shrink-0 mt-0.5" />
                <div>
                  <p className="font-semibold text-slate-900">Dispatch Line</p>
                  <p className="text-xs text-slate-500">+251 11 000 0000 (Mon–Sat, 08:00–17:00 EAT)</p>
                </div>
              </div>
            </div>
          </div>

          <div className="lg:col-span-3">
            <div className="glass-panel p-6 sm:p-8">
              {submitted ? (
                <div className="py-8 text-center space-y-4">
                  <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
                    <CheckCircle2 className="h-6 w-6" />
                  </div>
                  <h2 className="text-xl font-bold text-slate-900">Inquiry Sent Successfully</h2>
                  <p className="text-sm text-slate-600 max-w-md mx-auto">
                    We emailed your inquiry to our support team and sent an automated confirmation receipt to <strong>{email}</strong>.
                  </p>
                  <button
                    type="button"
                    onClick={() => {
                      setSubmitted(false);
                      setSubject('');
                      setMessage('');
                    }}
                    className="btn-secondary"
                  >
                    Send Another Message
                  </button>
                </div>
              ) : (
                <form onSubmit={handleSubmit} className="space-y-4">
                  <h2 className="text-lg font-bold text-slate-900">Send Us a Message</h2>
                  {error && (
                    <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                      {error}
                    </div>
                  )}
                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
                      <input type="text" required value={name} onChange={(e) => setName(e.target.value)} className="input-field" placeholder="Abebe Kebede" />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Email Address</label>
                      <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="input-field" placeholder="you@example.com" />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Phone (Optional)</label>
                      <input type="text" value={phone} onChange={(e) => setPhone(e.target.value)} className="input-field" placeholder="+251 9..." />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Inquiry Topic</label>
                      <select value={category} onChange={(e) => setCategory(e.target.value)} className="input-field">
                        <option value="GENERAL">General Inquiry</option>
                        <option value="PARTNERSHIP">Recycling Company Partnership</option>
                        <option value="PICKUP_SUPPORT">Pickup &amp; Logistics Support</option>
                        <option value="VERIFICATION">Verification &amp; Compliance</option>
                        <option value="REPORT_ISSUE">Report an Issue</option>
                      </select>
                    </div>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Subject</label>
                    <input type="text" required value={subject} onChange={(e) => setSubject(e.target.value)} className="input-field" placeholder="How can we help?" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Message</label>
                    <textarea rows={4} required value={message} onChange={(e) => setMessage(e.target.value)} className="input-field" placeholder="Describe your request or feedback..." />
                  </div>
                  <button type="submit" disabled={submitting} className="btn-primary w-full">
                    <Send className="h-4 w-4" /> {submitting ? 'Sending Email...' : 'Send Message'}
                  </button>
                </form>
              )}
            </div>
          </div>
        </div>
      </main>
      <Footer />
    </div>
  );
};
