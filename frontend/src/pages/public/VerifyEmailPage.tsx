import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { CheckCircle2, MailCheck, RefreshCw } from 'lucide-react';
import { authApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Navbar, dashboardPathForRole } from '../../components/layout/Navbar';

export const VerifyEmailPage: React.FC = () => {
  const { user, refreshUser } = useAuth();
  const { showToast } = useToast();
  const location = useLocation();
  const params = new URLSearchParams(location.search);
  const urlToken = params.get('token') || '';
  const initialEmail = (location.state as { email?: string } | null)?.email || user?.email || '';

  const [email, setEmail] = useState(initialEmail);
  const [code, setCode] = useState('');
  const [verified, setVerified] = useState(false);
  const [loadingToken, setLoadingToken] = useState(Boolean(urlToken));
  const [submitting, setSubmitting] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!urlToken) return;
    setLoadingToken(true);
    authApi
      .verifyEmail({ token: urlToken })
      .then(async () => {
        setVerified(true);
        await refreshUser();
        showToast('Email verified successfully!', 'success');
      })
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoadingToken(false));
  }, [urlToken]);

  const handleVerifyCode = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await authApi.verifyEmail({ email, code });
      setVerified(true);
      await refreshUser();
      showToast('Email verified successfully!', 'success');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleResend = async () => {
    setError(null);
    setResending(true);
    try {
      await authApi.resendVerification(email || undefined);
      showToast('A fresh verification code & link was sent to your inbox.', 'success');
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="relative flex flex-1 items-center justify-center px-4 py-12 mesh-hero">
        <div className="glass-panel w-full max-w-md p-8 animate-fade-in-up">
          <div className="text-center mb-6">
            <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-forest-700 text-white">
              {verified ? <CheckCircle2 className="h-6 w-6" /> : <MailCheck className="h-6 w-6" />}
            </div>
            <h1 className="text-2xl font-bold text-slate-900">
              {verified ? 'Email Verified!' : 'Verify Your Email Address'}
            </h1>
            <p className="mt-1 text-sm text-slate-500">
              {verified
                ? 'Your account email is confirmed and ready for full trading & alerts.'
                : 'Enter the 6-digit verification code sent to your email, or click the verification link inside the message.'}
            </p>
          </div>

          {error && (
            <div className="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {error}
            </div>
          )}

          {loadingToken ? (
            <p className="text-center text-sm text-slate-600 py-4">Confirming verification token...</p>
          ) : verified ? (
            <div className="space-y-3">
              {user ? (
                <Link to={dashboardPathForRole(user.role)} className="btn-primary w-full text-center">
                  Continue to Dashboard
                </Link>
              ) : (
                <Link to="/login" className="btn-primary w-full text-center">
                  Sign In to Continue
                </Link>
              )}
            </div>
          ) : (
            <form onSubmit={handleVerifyCode} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Registered Email</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="input-field"
                  placeholder="you@example.com"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">6-Digit Verification Code</label>
                <input
                  type="text"
                  required
                  maxLength={6}
                  pattern="\d{6}"
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  className="input-field text-center tracking-[0.4em] font-mono text-lg font-bold"
                  placeholder="000000"
                />
              </div>
              <button type="submit" disabled={submitting} className="btn-primary w-full">
                {submitting ? 'Verifying...' : 'Verify Email'}
              </button>
              <div className="flex items-center justify-between pt-2 text-xs">
                <button
                  type="button"
                  onClick={handleResend}
                  disabled={resending}
                  className="inline-flex items-center gap-1 font-semibold text-forest-700 hover:underline"
                >
                  <RefreshCw className="h-3.5 w-3.5" /> {resending ? 'Sending...' : 'Resend verification email'}
                </button>
                {user && (
                  <Link to={dashboardPathForRole(user.role)} className="text-slate-500 hover:underline">
                    Verify later
                  </Link>
                )}
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
