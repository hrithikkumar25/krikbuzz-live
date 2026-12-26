import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Activity, Trophy, MessageSquare, Clock, Sparkles, Shield, User, LogOut, LogIn, Radio
} from 'lucide-react';
import BrandLogo from './BrandLogo';
import { useAuth } from '../context/AuthContext';

export default function Layout({ children }) {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const navItems = [
    { to: '/', label: 'Matches', icon: Activity },
    { to: '/matches/demo', label: 'Match Centre', icon: Radio },
    { to: '/matches/demo/predictions', label: 'Predict', icon: Sparkles },
    { to: '/matches/demo/fanzone', label: 'Fan Zone', icon: MessageSquare },
    { to: '/matches/demo/timemachine', label: 'Time Machine', icon: Clock },
    { to: '/leaderboard', label: 'Leaderboard', icon: Trophy },
  ];

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen flex flex-col bg-stadium-950 text-slate-100 pb-16 md:pb-0">
      <header className="sticky top-0 z-40 border-b border-stadium-800 bg-stadium-950/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="shrink-0">
            <BrandLogo />
          </Link>

          <nav className="hidden md:flex items-center gap-1">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    `flex items-center gap-1.5 px-3 py-2 rounded-md text-xs font-semibold tracking-wide transition ${
                      isActive
                        ? 'bg-limepulse-400/15 text-limepulse-400 border border-limepulse-400/30'
                        : 'text-slate-300 hover:text-white hover:bg-stadium-800'
                    }`
                  }
                >
                  <Icon className="w-3.5 h-3.5" />
                  {item.label}
                </NavLink>
              );
            })}
            {isAdmin && (
              <NavLink
                to="/admin"
                className={({ isActive }) =>
                  `flex items-center gap-1.5 px-3 py-2 rounded-md text-xs font-semibold tracking-wide transition ${
                    isActive
                      ? 'bg-amber-400/15 text-amber-300 border border-amber-400/30'
                      : 'text-amber-300/80 hover:text-amber-200 hover:bg-stadium-800'
                  }`
                }
              >
                <Shield className="w-3.5 h-3.5" />
                Admin
              </NavLink>
            )}
          </nav>

          <div className="flex items-center gap-2">
            {isAuthenticated ? (
              <>
                <Link
                  to="/profile"
                  className="flex items-center gap-2 px-3 py-1.5 rounded-md bg-stadium-800 border border-stadium-700 hover:border-limepulse-400/50 text-xs font-medium"
                >
                  <User className="w-3.5 h-3.5 text-limepulse-400" />
                  <span className="hidden sm:inline">{user.name}</span>
                  <span className="px-1.5 py-0.5 rounded bg-stadium-950 text-[10px] font-bold text-limepulse-400">
                    {user.role}
                  </span>
                </Link>
                <button
                  onClick={handleLogout}
                  title="Logout"
                  className="p-2 rounded-md bg-stadium-800 border border-stadium-700 text-slate-300 hover:text-white hover:border-rose-500/50"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </>
            ) : (
              <div className="flex items-center gap-2">
                <Link to="/login" className="kb-btn-secondary py-1.5 px-3 text-xs">
                  <LogIn className="w-3.5 h-3.5" />
                  Login
                </Link>
                <Link to="/signup" className="kb-btn-primary py-1.5 px-3 text-xs">
                  Sign Up
                </Link>
              </div>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 py-6">
        {children}
      </main>

      {/* Mobile Bottom Navigation */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-40 bg-stadium-900/95 backdrop-blur-md border-t border-stadium-800 grid grid-cols-5 h-16">
        {navItems.slice(0, 5).map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                `flex flex-col items-center justify-center gap-1 text-[10px] font-semibold ${
                  isActive ? 'text-limepulse-400' : 'text-slate-400'
                }`
              }
            >
              <Icon className="w-4 h-4" />
              <span className="truncate max-w-[64px]">{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </div>
  );
}
