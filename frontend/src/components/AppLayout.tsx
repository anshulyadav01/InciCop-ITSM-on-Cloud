import React, { useCallback, useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  Bell,
  LayoutDashboard,
  LogOut,
  PlusCircle,
  ShieldAlert,
  User as UserIcon
} from 'lucide-react';
import { notificationApi } from '../api/notificationApi';
import { useAuth } from '../context/AuthContext';

export const AppLayout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState<number>(0);

  const loadUnread = useCallback(async () => {
    if (!user) return;
    try {
      const count = await notificationApi.getUnreadCount();
      setUnreadCount(count);
    } catch {
      // Non-blocking poll
    }
  }, [user]);

  useEffect(() => {
    loadUnread();
    const timer = window.setInterval(loadUnread, 15000);
    const onNotificationsUpdated = () => loadUnread();
    window.addEventListener('incicop:notifications-updated', onNotificationsUpdated);
    return () => {
      window.clearInterval(timer);
      window.removeEventListener('incicop:notifications-updated', onNotificationsUpdated);
    };
  }, [loadUnread]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <div className="topbar-left">
            <NavLink to="/dashboard" className="brand">
              <span className="brand-icon">
                <ShieldAlert size={18} />
              </span>
              <span className="brand-name">InciCop</span>
            </NavLink>

            <nav className="nav-links" aria-label="Primary navigation">
              <NavLink
                to="/dashboard"
                className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
              >
                <LayoutDashboard size={16} />
                <span>Dashboard</span>
              </NavLink>

              {user?.role === 'USER' && (
                <NavLink
                  to="/incidents/new"
                  className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
                >
                  <PlusCircle size={16} />
                  <span>Report Incident</span>
                </NavLink>
              )}

              <NavLink
                to="/notifications"
                className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
              >
                <Bell size={16} />
                <span>Notifications</span>
                {unreadCount > 0 && <span className="nav-badge">{unreadCount}</span>}
              </NavLink>
            </nav>
          </div>

          <div className="topbar-right">
            <NavLink
              to="/profile"
              className={({ isActive }) => `user-chip ${isActive ? 'active' : ''}`}
            >
              <UserIcon size={15} />
              <span className="user-chip-name">{user?.fullName}</span>
              <span className="role-pill">{user?.role}</span>
            </NavLink>

            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={handleLogout}
              title="Sign out"
            >
              <LogOut size={16} />
              <span className="hide-sm">Sign Out</span>
            </button>
          </div>
        </div>
      </header>

      <main className="main-container">{children}</main>
    </div>
  );
};
