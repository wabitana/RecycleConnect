import React, { useState } from 'react';
import { BellRing, CheckCircle2, MailCheck, ShieldCheck } from 'lucide-react';
import { authApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatusBadge } from '../../components/common/UI';

export const ProfilePage: React.FC = () => {
  const { user, refreshUser } = useAuth();
  const { showToast } = useToast();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [city, setCity] = useState(user?.city || '');
  const [region, setRegion] = useState(user?.region || '');
  const [country, setCountry] = useState(user?.country || 'Ethiopia');
  const [address, setAddress] = useState(user?.address || '');
  const [bio, setBio] = useState(user?.bio || '');
  const [saving, setSaving] = useState(false);

  const [verifyCode, setVerifyCode] = useState('');
  const [verifyingEmail, setVerifyingEmail] = useState(false);
  const [resendingEmail, setResendingEmail] = useState(false);
  const [toggling2FA, setToggling2FA] = useState(false);
  const [togglingAlerts, setTogglingAlerts] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await authApi.updateProfile({ fullName, phone, city, region, country, address, bio });
      await refreshUser();
      showToast('Profile updated successfully', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleVerifyInline = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    setVerifyingEmail(true);
    try {
      await authApi.verifyEmail({ email: user.email, code: verifyCode });
      await refreshUser();
      setVerifyCode('');
      showToast('Email verified successfully!', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setVerifyingEmail(false);
    }
  };

  const handleResend = async () => {
    setResendingEmail(true);
    try {
      await authApi.resendVerification(user?.email);
      showToast('Verification email sent to your inbox.', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setResendingEmail(false);
    }
  };

  const handleToggle2FA = async () => {
    if (!user) return;
    setToggling2FA(true);
    try {
      await authApi.toggleTwoFactor(!user.twoFactorEnabled);
      await refreshUser();
      showToast(
        !user.twoFactorEnabled ? 'Email 2FA enabled for future sign-ins' : 'Email 2FA disabled',
        'success'
      );
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setToggling2FA(false);
    }
  };

  const handleToggleEmailAlerts = async () => {
    if (!user) return;
    setTogglingAlerts(true);
    const nextVal = user.emailNotificationsEnabled === false;
    try {
      await authApi.updateEmailPreferences(nextVal);
      await refreshUser();
      showToast(nextVal ? 'Email event alerts enabled' : 'Email event alerts paused', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setTogglingAlerts(false);
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">My Profile &amp; Security</h1>
            <p className="text-sm text-slate-500">Manage contact details, email verification, 2FA protection, and alert preferences.</p>
          </div>
          {user && <StatusBadge status={user.accountStatus} />}
        </div>

        <form onSubmit={handleSubmit} className="card p-6 space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
              <input type="text" required value={fullName} onChange={(e) => setFullName(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
              <input type="email" disabled value={user?.email || ''} className="input-field bg-slate-50 text-slate-500" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
              <input type="text" value={phone} onChange={(e) => setPhone(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
              <input type="text" required value={city} onChange={(e) => setCity(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Region</label>
              <input type="text" value={region} onChange={(e) => setRegion(e.target.value)} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Country</label>
              <input type="text" value={country} onChange={(e) => setCountry(e.target.value)} className="input-field" />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Street / District Address</label>
              <input type="text" value={address} onChange={(e) => setAddress(e.target.value)} className="input-field" />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Bio / Notes</label>
              <textarea rows={3} value={bio} onChange={(e) => setBio(e.target.value)} className="input-field" />
            </div>
          </div>

          <div className="flex justify-end pt-2">
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>

        {/* Email Security & Preferences */}
        <div className="card p-6 space-y-5">
          <h2 className="text-lg font-bold text-slate-900">Email Security &amp; Notifications</h2>

          {/* Email Verification */}
          <div className="rounded-xl border border-slate-200 p-4 space-y-3 bg-slate-50/70">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2.5">
                {user?.emailVerified ? (
                  <CheckCircle2 className="h-5 w-5 text-emerald-600" />
                ) : (
                  <MailCheck className="h-5 w-5 text-amber-600" />
                )}
                <div>
                  <p className="text-sm font-bold text-slate-900">
                    Email Verification: {user?.emailVerified ? 'Verified' : 'Pending Verification'}
                  </p>
                  <p className="text-xs text-slate-500">
                    {user?.emailVerified
                      ? 'Your email address is verified and eligible for Email 2FA.'
                      : 'Enter the 6-digit verification code emailed to you or request a new code.'}
                  </p>
                </div>
              </div>
              {!user?.emailVerified && (
                <button
                  type="button"
                  disabled={resendingEmail}
                  onClick={handleResend}
                  className="btn-secondary text-xs px-3 py-1.5"
                >
                  {resendingEmail ? 'Sending...' : 'Resend Code'}
                </button>
              )}
            </div>

            {!user?.emailVerified && (
              <form onSubmit={handleVerifyInline} className="flex flex-wrap gap-2 pt-1">
                <input
                  type="text"
                  required
                  maxLength={6}
                  pattern="\d{6}"
                  placeholder="Enter 6-digit code"
                  value={verifyCode}
                  onChange={(e) => setVerifyCode(e.target.value)}
                  className="input-field w-44 font-mono text-center tracking-widest"
                />
                <button type="submit" disabled={verifyingEmail} className="btn-primary text-xs px-4 py-2">
                  {verifyingEmail ? 'Verifying...' : 'Confirm Code'}
                </button>
              </form>
            )}
          </div>

          {/* Two-Factor Authentication Toggle */}
          <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 p-4">
            <div className="flex items-start gap-3">
              <ShieldCheck className="h-5 w-5 text-forest-700 mt-0.5" />
              <div>
                <p className="text-sm font-bold text-slate-900">Email Two-Factor Authentication (2FA)</p>
                <p className="text-xs text-slate-500">
                  Require a one-time 6-digit verification code sent to <strong>{user?.email}</strong> on every login.
                </p>
              </div>
            </div>
            <button
              type="button"
              disabled={toggling2FA || !user?.emailVerified}
              onClick={handleToggle2FA}
              className={user?.twoFactorEnabled ? 'btn-danger text-xs px-4 py-2' : 'btn-primary text-xs px-4 py-2'}
            >
              {toggling2FA
                ? 'Updating...'
                : user?.twoFactorEnabled
                  ? 'Disable Email 2FA'
                  : 'Enable Email 2FA'}
            </button>
          </div>

          {/* Event Notification Emails Toggle */}
          <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 p-4">
            <div className="flex items-start gap-3">
              <BellRing className="h-5 w-5 text-emerald-600 mt-0.5" />
              <div>
                <p className="text-sm font-bold text-slate-900">Real-Time Email Alerts</p>
                <p className="text-xs text-slate-500">
                  Receive instant emails for new requests, counter-offers, saved search matches, weighbridge tickets, and messages.
                </p>
              </div>
            </div>
            <button
              type="button"
              disabled={togglingAlerts}
              onClick={handleToggleEmailAlerts}
              className={user?.emailNotificationsEnabled !== false ? 'btn-secondary text-xs px-4 py-2' : 'btn-primary text-xs px-4 py-2'}
            >
              {togglingAlerts
                ? 'Saving...'
                : user?.emailNotificationsEnabled !== false
                  ? 'Email Alerts: ON (Pause)'
                  : 'Email Alerts: OFF (Enable)'}
            </button>
          </div>
        </div>
      </div>
    </DashboardLayout>
  );
};
