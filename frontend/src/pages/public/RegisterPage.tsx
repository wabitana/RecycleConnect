import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Building2, Package, Truck } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../api/client';
import { Navbar } from '../../components/layout/Navbar';

const registerSchema = z
  .object({
    role: z.enum(['MATERIAL_OWNER', 'INDIVIDUAL_COLLECTOR', 'RECYCLING_COMPANY']),
    fullName: z.string().min(2, 'Full name is required'),
    email: z.string().email('Valid email is required'),
    password: z
      .string()
      .min(8, 'At least 8 characters')
      .regex(/[A-Za-z]/, 'Include at least one letter')
      .regex(/[0-9]/, 'Include at least one number'),
    phone: z.string().optional(),
    city: z.string().min(2, 'City is required'),
    region: z.string().optional(),
    companyName: z.string().optional(),
    registrationNumber: z.string().optional(),
    businessAddress: z.string().optional(),
    companyDescription: z.string().optional(),
  })
  .superRefine((val, ctx) => {
    if (val.role === 'RECYCLING_COMPANY') {
      if (!val.companyName?.trim()) ctx.addIssue({ code: 'custom', path: ['companyName'], message: 'Company name is required' });
      if (!val.registrationNumber?.trim()) ctx.addIssue({ code: 'custom', path: ['registrationNumber'], message: 'Registration number is required' });
      if (!val.businessAddress?.trim()) ctx.addIssue({ code: 'custom', path: ['businessAddress'], message: 'Business address is required' });
      if (!val.phone?.trim()) ctx.addIssue({ code: 'custom', path: ['phone'], message: 'Phone number is required for companies' });
    }
  });

type RegisterValues = z.infer<typeof registerSchema>;

export const RegisterPage: React.FC = () => {
  const { register: registerAccount } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    watch,
    setValue,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { role: 'MATERIAL_OWNER' },
  });

  const selectedRole = watch('role');

  const onSubmit = async (values: RegisterValues) => {
    setServerError(null);
    try {
      const user = await registerAccount({ ...values, country: 'Ethiopia' });
      showToast('Account created! Please check your email for your 6-digit verification code.', 'success');
      navigate('/verify-email', { state: { email: user.email }, replace: true });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="relative flex flex-1 items-center justify-center px-4 py-10 mesh-hero overflow-hidden">
        <div className="pointer-events-none absolute inset-0 bg-grid-architectural opacity-60" />
        <div className="glass-panel relative w-full max-w-2xl p-6 sm:p-8 animate-fade-in-up">
          <h1 className="text-2xl font-bold text-slate-900">Create Your RecycleConnect Account</h1>
          <p className="mt-1 text-sm text-slate-500">Choose your role in the recyclable material value chain.</p>

          {/* Role Selector */}
          <div className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-3">
            {[
              { id: 'MATERIAL_OWNER', label: 'Material Owner', desc: 'List & sell/donate materials', icon: <Package className="h-5 w-5" /> },
              { id: 'INDIVIDUAL_COLLECTOR', label: 'Individual Collector', desc: 'Discover & request materials', icon: <Truck className="h-5 w-5" /> },
              { id: 'RECYCLING_COMPANY', label: 'Recycling Company', desc: 'Bulk collection & verification', icon: <Building2 className="h-5 w-5" /> },
            ].map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setValue('role', item.id as RegisterValues['role'])}
                className={`rounded-xl border p-3.5 text-left transition ${
                  selectedRole === item.id
                    ? 'border-forest-600 bg-forest-50 text-forest-900 ring-2 ring-forest-500/20'
                    : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                }`}
              >
                <div className="text-forest-700 mb-2">{item.icon}</div>
                <div className="text-sm font-semibold">{item.label}</div>
                <div className="text-xs text-slate-500 mt-0.5">{item.desc}</div>
              </button>
            ))}
          </div>

          {serverError && (
            <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {serverError}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
                <input type="text" {...register('fullName')} className="input-field" placeholder="Abebe Kebede" />
                {errors.fullName && <p className="mt-1 text-xs text-red-600">{errors.fullName.message}</p>}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Email Address</label>
                <input type="email" {...register('email')} className="input-field" placeholder="abebe@example.et" />
                {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Password</label>
                <input type="password" {...register('password')} className="input-field" placeholder="Min 8 chars, letters & numbers" />
                {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                <input type="text" {...register('phone')} className="input-field" placeholder="+251911000000" />
                {errors.phone && <p className="mt-1 text-xs text-red-600">{errors.phone.message}</p>}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                <input type="text" {...register('city')} className="input-field" placeholder="Addis Ababa" />
                {errors.city && <p className="mt-1 text-xs text-red-600">{errors.city.message}</p>}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Region / Sub-City</label>
                <input type="text" {...register('region')} className="input-field" placeholder="Bole" />
              </div>
            </div>

            {selectedRole === 'RECYCLING_COMPANY' && (
              <div className="rounded-xl border border-forest-200 bg-forest-50/50 p-4 space-y-4">
                <h2 className="text-sm font-bold text-forest-900">Recycling Company Details</h2>
                <p className="text-xs text-slate-600">
                  Note: Companies start in PENDING verification status until an administrator reviews uploaded registration documents.
                </p>
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Company Name</label>
                    <input type="text" {...register('companyName')} className="input-field" />
                    {errors.companyName && <p className="mt-1 text-xs text-red-600">{errors.companyName.message}</p>}
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Business Registration / TIN</label>
                    <input type="text" {...register('registrationNumber')} className="input-field" />
                    {errors.registrationNumber && <p className="mt-1 text-xs text-red-600">{errors.registrationNumber.message}</p>}
                  </div>
                  <div className="sm:col-span-2">
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Business Address</label>
                    <input type="text" {...register('businessAddress')} className="input-field" />
                    {errors.businessAddress && <p className="mt-1 text-xs text-red-600">{errors.businessAddress.message}</p>}
                  </div>
                  <div className="sm:col-span-2">
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Company Description</label>
                    <textarea rows={2} {...register('companyDescription')} className="input-field" />
                  </div>
                </div>
              </div>
            )}

            <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
              {isSubmitting ? 'Creating Account...' : 'Create Account'}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-slate-600">
            Already registered?{' '}
            <Link to="/login" className="font-semibold text-forest-700 hover:underline">Sign In</Link>
          </p>
        </div>
      </div>
    </div>
  );
};
