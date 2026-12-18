import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Activity,
  Award,
  BarChart3,
  Bell,
  Bookmark,
  Building2,
  CalendarClock,
  ClipboardList,
  FileCheck2,
  FolderTree,
  HelpCircle,
  History,
  LayoutDashboard,
  Megaphone,
  MessageSquare,
  Package,
  PlusCircle,
  Scale,
  Search,
  Settings,
  ShieldAlert,
  Sparkles,
  Truck,
  User,
  Users,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { Navbar } from './Navbar';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
  end?: boolean;
}

export const DashboardLayout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user } = useAuth();

  const roleNav: NavItem[] = (() => {
    switch (user?.role) {
      case 'MATERIAL_OWNER':
        return [
          { to: '/dashboard/owner', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" />, end: true },
          { to: '/dashboard/owner/materials', label: 'My Materials', icon: <Package className="h-4 w-4" /> },
          { to: '/dashboard/owner/materials/new', label: 'Add Material', icon: <PlusCircle className="h-4 w-4" /> },
          { to: '/dashboard/owner/requests', label: 'Incoming Requests', icon: <ClipboardList className="h-4 w-4" /> },
          { to: '/dashboard/smart-matches', label: 'Smart Matches', icon: <Sparkles className="h-4 w-4" /> },
          { to: '/dashboard/wanted', label: 'Wanted Tenders', icon: <Megaphone className="h-4 w-4" /> },
          { to: '/dashboard/schedules', label: 'Pickup Schedules', icon: <CalendarClock className="h-4 w-4" /> },
          { to: '/dashboard/manifests', label: 'E-Manifests', icon: <FileCheck2 className="h-4 w-4" /> },
          { to: '/dashboard/impact', label: 'ESG & Eco-Points', icon: <Award className="h-4 w-4" /> },
        ];
      case 'INDIVIDUAL_COLLECTOR':
        return [
          { to: '/dashboard/collector', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" />, end: true },
          { to: '/materials', label: 'Browse Materials', icon: <Search className="h-4 w-4" /> },
          { to: '/dashboard/collector/requests', label: 'My Requests', icon: <ClipboardList className="h-4 w-4" /> },
          { to: '/dashboard/collector/history', label: 'Collection History', icon: <History className="h-4 w-4" /> },
          { to: '/dashboard/smart-matches', label: 'Smart Matches', icon: <Sparkles className="h-4 w-4" /> },
          { to: '/dashboard/watchlist', label: 'Watchlist & Alerts', icon: <Bookmark className="h-4 w-4" /> },
          { to: '/dashboard/wanted', label: 'Post Wanted RFQ', icon: <Megaphone className="h-4 w-4" /> },
          { to: '/dashboard/schedules', label: 'Routes & Schedules', icon: <CalendarClock className="h-4 w-4" /> },
          { to: '/dashboard/manifests', label: 'Pickup E-Manifests', icon: <FileCheck2 className="h-4 w-4" /> },
          { to: '/dashboard/impact', label: 'ESG & Eco-Points', icon: <Award className="h-4 w-4" /> },
        ];
      case 'RECYCLING_COMPANY':
        return [
          { to: '/dashboard/company', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" />, end: true },
          { to: '/dashboard/company/profile', label: 'Company & Verification', icon: <Building2 className="h-4 w-4" /> },
          { to: '/materials', label: 'Discover Materials', icon: <Search className="h-4 w-4" /> },
          { to: '/dashboard/company/requests', label: 'Bulk Requests', icon: <ClipboardList className="h-4 w-4" /> },
          { to: '/dashboard/smart-matches', label: 'Feedstock Matches', icon: <Sparkles className="h-4 w-4" /> },
          { to: '/dashboard/wanted', label: 'Procurement RFQs', icon: <Megaphone className="h-4 w-4" /> },
          { to: '/dashboard/manifests', label: 'Weighbridge & Manifests', icon: <Scale className="h-4 w-4" /> },
          { to: '/dashboard/company/operations', label: 'Fleet, MRF & Webhooks', icon: <Truck className="h-4 w-4" /> },
          { to: '/dashboard/schedules', label: 'Pickup Schedules', icon: <CalendarClock className="h-4 w-4" /> },
          { to: '/dashboard/impact', label: 'EPR & ESG Reports', icon: <Award className="h-4 w-4" /> },
        ];
      case 'ADMIN':
        return [
          { to: '/dashboard/admin', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" />, end: true },
          { to: '/dashboard/admin/users', label: 'Users', icon: <Users className="h-4 w-4" /> },
          { to: '/dashboard/admin/companies', label: 'Companies', icon: <FileCheck2 className="h-4 w-4" /> },
          { to: '/dashboard/admin/materials', label: 'Materials', icon: <Package className="h-4 w-4" /> },
          { to: '/dashboard/admin/requests', label: 'Requests', icon: <ClipboardList className="h-4 w-4" /> },
          { to: '/dashboard/admin/categories', label: 'Categories', icon: <FolderTree className="h-4 w-4" /> },
          { to: '/dashboard/admin/reports', label: 'Reports & Disputes', icon: <ShieldAlert className="h-4 w-4" /> },
          { to: '/dashboard/admin/ecosystem', label: 'Ecosystem & Compliance', icon: <Scale className="h-4 w-4" /> },
          { to: '/dashboard/admin/analytics', label: 'Analytics', icon: <BarChart3 className="h-4 w-4" /> },
          { to: '/dashboard/admin/audit-logs', label: 'Audit Logs', icon: <Activity className="h-4 w-4" /> },
          { to: '/dashboard/admin/settings', label: 'Settings', icon: <Settings className="h-4 w-4" /> },
        ];
      default:
        return [];
    }
  })();

  const sharedNav: NavItem[] = [
    { to: '/dashboard/messages', label: 'Messages', icon: <MessageSquare className="h-4 w-4" /> },
    { to: '/dashboard/notifications', label: 'Notifications', icon: <Bell className="h-4 w-4" /> },
    { to: '/dashboard/support', label: 'Support Helpdesk', icon: <HelpCircle className="h-4 w-4" /> },
    { to: '/dashboard/profile', label: 'My Profile', icon: <User className="h-4 w-4" /> },
  ];

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition ${
      isActive
        ? 'bg-forest-50 text-forest-800 font-semibold'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <div className="mx-auto flex w-full max-w-7xl flex-1 flex-col lg:flex-row gap-6 px-4 py-6 sm:px-6 lg:px-8">
        <aside className="w-full lg:w-64 shrink-0">
          <div className="card p-4 space-y-5">
            <div>
              <p className="px-3 text-xs font-semibold uppercase tracking-wider text-slate-400">
                {user?.role.replace(/_/g, ' ')}
              </p>
              <nav className="mt-2 space-y-1">
                {roleNav.map((item) => (
                  <NavLink key={item.to} to={item.to} end={item.end} className={linkClass}>
                    {item.icon}
                    <span>{item.label}</span>
                  </NavLink>
                ))}
              </nav>
            </div>

            <div className="border-t border-slate-200 pt-4">
              <p className="px-3 text-xs font-semibold uppercase tracking-wider text-slate-400">Account</p>
              <nav className="mt-2 space-y-1">
                {sharedNav.map((item) => (
                  <NavLink key={item.to} to={item.to} className={linkClass}>
                    {item.icon}
                    <span>{item.label}</span>
                  </NavLink>
                ))}
              </nav>
            </div>
          </div>
        </aside>

        <main className="flex-1 min-w-0 animate-fade-in-up">
          {user && !user.emailVerified && (
            <div className="mb-4 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs text-amber-900">
              <span>
                <strong>Verify your email:</strong> Confirm <strong>{user.email}</strong> to earn +25 Eco-Points and unlock Email 2FA protection.
              </span>
              <NavLink to="/verify-email" className="font-bold text-amber-950 underline">
                Enter Verification Code &rarr;
              </NavLink>
            </div>
          )}
          {children}
        </main>
      </div>
    </div>
  );
};
