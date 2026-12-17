import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { authApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { Navbar } from '../../components/layout/Navbar';

export const ForgotPasswordPage: React.FC = () => {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState<string | null>(null);
  const [devToken, setDevToken] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const res = await authApi.forgotPassword(email);
      setMessage('If an account exists for that email, password reset instructions have been issued.');
      if (res?.devResetToken) setDevToken(res.devResetToken);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="flex flex-1 items-center justify-center px-4 py-12">
        <div className="card w-full max-w-md p-8">
          <h1 className="text-xl font-bold text-slate-900">Forgot Password</h1>
          <p className="mt-1 text-sm text-slate-500">Enter your email to generate a password reset token.</p>
          {message && (
            <div className="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900">
              <p>{message}</p>
              {devToken && (
                <p className="mt-2 text-xs break-all">
                  <strong>Development Token:</strong> {devToken}{' '}
                  <Link to={`/reset-password?token=${encodeURIComponent(devToken)}`} className="underline font-semibold">
                    Reset Now
                  </Link>
                </p>
              )}
            </div>
          )}
          {error && <div className="mt-4 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">{error}</div>}
          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="input-field"
            />
            <button type="submit" disabled={submitting} className="btn-primary w-full">
              {submitting ? 'Sending...' : 'Request Password Reset'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};

export const ResetPasswordPage: React.FC = () => {
  const params = new URLSearchParams(window.location.search);
  const [token, setToken] = useState(params.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [done, setDone] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await authApi.resetPassword(token, newPassword);
      setDone(true);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="flex flex-1 items-center justify-center px-4 py-12">
        <div className="card w-full max-w-md p-8">
          <h1 className="text-xl font-bold text-slate-900">Reset Password</h1>
          {done ? (
            <div className="mt-4 space-y-4">
              <p className="text-sm text-emerald-700 font-medium">Password updated successfully.</p>
              <Link to="/login" className="btn-primary w-full">Go to Sign In</Link>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="mt-5 space-y-4">
              {error && <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">{error}</div>}
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Reset Token</label>
                <input type="text" required value={token} onChange={(e) => setToken(e.target.value)} className="input-field" />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">New Password</label>
                <input type="password" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} className="input-field" />
              </div>
              <button type="submit" className="btn-primary w-full">Update Password</button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
