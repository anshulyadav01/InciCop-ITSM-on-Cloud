import React from 'react';
import { useNavigate } from 'react-router-dom';
import { LogOut, Mail, Shield, User as UserIcon } from 'lucide-react';
import { AppLayout } from '../components/AppLayout';
import { useAuth } from '../context/AuthContext';
import { formatDateTime } from '../utils/formatters';

export const ProfilePage: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <AppLayout>
      <div className="page-header">
        <div>
          <h1>Account Profile</h1>
          <p className="muted">Your identity and role permissions within InciCop.</p>
        </div>
      </div>

      <div className="card profile-card">
        <div className="profile-header">
          <div className="profile-avatar">
            <UserIcon size={28} />
          </div>
          <div>
            <h2>{user?.fullName}</h2>
            <span className="role-pill">{user?.role}</span>
          </div>
        </div>

        <dl className="meta-list">
          <div>
            <dt>User ID</dt>
            <dd className="mono">#{user?.id}</dd>
          </div>
          <div>
            <dt>
              <Mail size={14} /> Email
            </dt>
            <dd>{user?.email}</dd>
          </div>
          <div>
            <dt>
              <Shield size={14} /> Role
            </dt>
            <dd>{user?.role}</dd>
          </div>
          <div>
            <dt>Member Since</dt>
            <dd>{formatDateTime(user?.createdAt)}</dd>
          </div>
        </dl>

        <div className="form-actions">
          <button type="button" className="btn btn-danger" onClick={handleLogout}>
            <LogOut size={16} />
            <span>Sign Out</span>
          </button>
        </div>
      </div>
    </AppLayout>
  );
};
