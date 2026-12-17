import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bell, Leaf, LogOut, Menu, User as UserIcon, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { notificationApi } from '../../api/services';

export function dashboardPathForRole(role?: string) {
  switch (role) {
    case 'MATERIAL_OWNER':
      return '/dashboard/owner';
    case 'INDIVIDUAL_COLLECTOR':
      return '/dashboard/collector';
    case 'RECYCLING_COMPANY':
      return '/dashboard/company';
    case 'ADMIN':
      return '/dashboard/admin';
    default:
      return '/';
  }
}

export const Navbar: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    if (!user) {
      setUnreadCount(0);
      return;
    }
    notificationApi.list(10).then((res) => setUnreadCount(res.unreadCount)).catch(() => {});
  }, [user]);

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5 text-forest-800">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-forest-700 text-white">
            <Leaf className="h-5 w-5" />
          </div>
          <div>
            <span className="text-lg font-bold tracking-tight text-slate-900">RecycleConnect</span>
            <span className="hidden sm:inline-block ml-2 rounded bg-forest-50 px-2 py-0.5 text-[11px] font-semibold text-forest-700">
              Ethiopia
            </span>
          </div>
        </Link>

        <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
          <Link to="/materials" className="hover:text-forest-700 transition">Browse Materials</Link>
          <Link to="/about" className="hover:text-forest-700 transition">About</Link>
          {user && (
            <Link to={dashboardPathForRole(user.role)} className="text-forest-700 font-semibold hover:text-forest-800">
              Dashboard
            </Link>
          )}
        </nav>

        <div className="hidden md:flex items-center gap-3">
          {user ? (
            <>
              <Link
                to="/dashboard/notifications"
                className="relative rounded-lg p-2 text-slate-600 hover:bg-slate-100 hover:text-forest-700"
                aria-label="Notifications"
              >
                <Bell className="h-5 w-5" />
                {unreadCount > 0 && (
                  <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-emerald-600 px-1 text-[10px] font-bold text-white">
                    {unreadCount}
                  </span>
                )}
              </Link>
              <Link
                to="/dashboard/profile"
                className="flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                <UserIcon className="h-4 w-4 text-forest-700" />
                <span className="max-w-[140px] truncate">{user.fullName}</span>
              </Link>
              <button onClick={handleLogout} className="btn-secondary px-3 py-1.5 text-xs">
                <LogOut className="h-4 w-4" /> Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn-secondary py-2">Sign In</Link>
              <Link to="/register" className="btn-primary py-2">Get Started</Link>
            </>
          )}
        </div>

        <button
          onClick={() => setMobileOpen(!mobileOpen)}
          className="md:hidden rounded-lg p-2 text-slate-600 hover:bg-slate-100"
          aria-label="Toggle menu"
        >
          {mobileOpen ? <X className="h-6 w-6" /> : <Menu className="h-6 w-6" />}
        </button>
      </div>

      {mobileOpen && (
        <div className="md:hidden border-t border-slate-200 bg-white px-4 py-4 space-y-3">
          <Link to="/materials" onClick={() => setMobileOpen(false)} className="block py-1.5 text-sm font-medium text-slate-700">
            Browse Materials
          </Link>
          <Link to="/about" onClick={() => setMobileOpen(false)} className="block py-1.5 text-sm font-medium text-slate-700">
            About
          </Link>
          {user ? (
            <>
              <Link to={dashboardPathForRole(user.role)} onClick={() => setMobileOpen(false)} className="block py-1.5 text-sm font-semibold text-forest-700">
                Dashboard
              </Link>
              <Link to="/dashboard/notifications" onClick={() => setMobileOpen(false)} className="block py-1.5 text-sm text-slate-700">
                Notifications ({unreadCount})
              </Link>
              <Link to="/dashboard/profile" onClick={() => setMobileOpen(false)} className="block py-1.5 text-sm text-slate-700">
                Profile
              </Link>
              <button onClick={handleLogout} className="btn-secondary w-full justify-center">
                Logout
              </button>
            </>
          ) : (
            <div className="flex gap-2 pt-2">
              <Link to="/login" onClick={() => setMobileOpen(false)} className="btn-secondary flex-1 justify-center">Sign In</Link>
              <Link to="/register" onClick={() => setMobileOpen(false)} className="btn-primary flex-1 justify-center">Register</Link>
            </div>
          )}
        </div>
      )}
    </header>
  );
};
