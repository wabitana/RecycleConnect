import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Leaf } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../api/client';
import { Navbar } from '../../components/layout/Navbar';
import { dashboardPathForRole } from '../../components/layout/Navbar';

const loginSchema = z.object({
  email: z.string().email('Please enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: LoginFormValues) => {
    setServerError(null);
    try {
      const user = await login(data.email, data.password);
      showToast(`Welcome back, ${user.fullName}`, 'success');
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from || dashboardPathForRole(user.role), { replace: true });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="relative flex flex-1 items-center justify-center px-4 py-12 mesh-hero overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-grid-architectural opacity-60" />
        <div className="glass-panel relative w-full max-w-md p-8 animate-fade-in-up">
          <div className="text-center mb-6">
            <div className="mx-auto mb-3 flex h-11 w-11 items-center justify-center rounded-xl bg-forest-700 text-white">
              <Leaf className="h-6 w-6" />
            </div>
            <h1 className="text-2xl font-bold text-slate-900">Sign In to RecycleConnect</h1>
            <p className="mt-1 text-sm text-slate-500">Access your dashboard, listings, and collection requests.</p>
          </div>

          {serverError && (
            <div className="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {serverError}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div>
              <label htmlFor="email" className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
              <input id="email" type="email" {...register('email')} className="input-field" placeholder="you@example.com" />
              {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
            </div>

            <div>
              <div className="flex justify-between items-center mb-1">
                <label htmlFor="password" className="block text-xs font-semibold text-slate-700">Password</label>
                <Link to="/forgot-password" className="text-xs font-medium text-forest-700 hover:underline">
                  Forgot password?
                </Link>
              </div>
              <input id="password" type="password" {...register('password')} className="input-field" />
              {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
            </div>

            <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
              {isSubmitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-slate-600">
            Don&apos;t have an account?{' '}
            <Link to="/register" className="font-semibold text-forest-700 hover:underline">Register now</Link>
          </p>
        </div>
      </div>
    </div>
  );
};
