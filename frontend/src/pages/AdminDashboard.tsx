import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, CheckCircle2, RefreshCw, UserPlus } from 'lucide-react';
import { extractApiError } from '../api/client';
import { incidentApi } from '../api/incidentApi';
import { userApi } from '../api/userApi';
import { PriorityBadge } from '../components/PriorityBadge';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { Incident, IncidentStats, IncidentStatus, Priority, Role, User } from '../types';
import { formatDateTime } from '../utils/formatters';

export const AdminDashboard: React.FC = () => {
  const [tab, setTab] = useState<'incidents' | 'users'>('incidents');
  const [stats, setStats] = useState<IncidentStats | null>(null);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [users, setUsers] = useState<User[]>([]);
  const [statusFilter, setStatusFilter] = useState<IncidentStatus | ''>('');
  const [priorityFilter, setPriorityFilter] = useState<Priority | ''>('');
  const [loading, setLoading] = useState(true);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // New user form
  const [newFullName, setNewFullName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [newRole, setNewRole] = useState<Role>('ENGINEER');
  const [creating, setCreating] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [statsRes, incRes, usersRes] = await Promise.all([
        incidentApi.getStats(),
        incidentApi.list({
          scope: 'all',
          status: statusFilter,
          priority: priorityFilter,
          size: 50
        }),
        userApi.listAllUsers()
      ]);
      setStats(statsRes);
      setIncidents(incRes.items);
      setUsers(usersRes);
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setLoading(false);
    }
  }, [statusFilter, priorityFilter]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCreateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    setCreating(true);
    setBanner(null);
    try {
      const created = await userApi.createUser({
        fullName: newFullName.trim(),
        email: newEmail.trim(),
        password: newPassword,
        role: newRole
      });
      setBanner({
        type: 'success',
        text: `Created ${created.role} account for ${created.fullName} (${created.email}).`
      });
      setNewFullName('');
      setNewEmail('');
      setNewPassword('');
      await loadData();
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setCreating(false);
    }
  };

  const handleRoleChange = async (userId: number, role: Role) => {
    setBanner(null);
    try {
      const updated = await userApi.updateRole(userId, role);
      setUsers((prev) => prev.map((u) => (u.id === userId ? updated : u)));
      setBanner({
        type: 'success',
        text: `Updated ${updated.fullName}'s role to ${updated.role}.`
      });
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Admin Operations</h1>
          <p className="muted">System-wide incident oversight and engineer account setup.</p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={loadData} disabled={loading}>
          <RefreshCw size={15} />
          <span>Refresh</span>
        </button>
      </div>

      {banner && (
        <div
          className={`alert ${banner.type === 'success' ? 'alert-success' : 'alert-error'}`}
          role="alert"
        >
          {banner.type === 'success' ? <CheckCircle2 size={16} /> : <AlertCircle size={16} />}
          <span>{banner.text}</span>
        </div>
      )}

      <div className="stats-grid">
        <StatCard label="Total Incidents" value={stats?.totalCount ?? 0} tone="neutral" />
        <StatCard label="Open" value={stats?.openCount ?? 0} tone="blue" />
        <StatCard
          label="Active (Assigned / In Progress)"
          value={(stats?.assignedCount ?? 0) + (stats?.inProgressCount ?? 0)}
          tone="amber"
        />
        <StatCard label="Resolved" value={stats?.resolvedCount ?? 0} tone="green" />
      </div>

      <div className="card">
        <div className="table-toolbar">
          <div className="tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'incidents'}
              className={`tab-btn ${tab === 'incidents' ? 'active' : ''}`}
              onClick={() => setTab('incidents')}
            >
              All Incidents ({stats?.totalCount ?? 0})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'users'}
              className={`tab-btn ${tab === 'users' ? 'active' : ''}`}
              onClick={() => setTab('users')}
            >
              Users &amp; Engineers ({users.length})
            </button>
          </div>

          {tab === 'incidents' && (
            <div className="filter-group">
              <select
                aria-label="Filter by status"
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as IncidentStatus | '')}
              >
                <option value="">All Statuses</option>
                <option value="OPEN">Open</option>
                <option value="ASSIGNED">Assigned</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="RESOLVED">Resolved</option>
              </select>
              <select
                aria-label="Filter by priority"
                value={priorityFilter}
                onChange={(e) => setPriorityFilter(e.target.value as Priority | '')}
              >
                <option value="">All Priorities</option>
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </div>
          )}
        </div>

        {tab === 'incidents' ? (
          loading ? (
            <div className="empty-state">Loading incidents...</div>
          ) : incidents.length === 0 ? (
            <div className="empty-state">No incidents found.</div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Title</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Reporter</th>
                    <th>Engineer</th>
                    <th>Created</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {incidents.map((inc) => (
                    <tr key={inc.id}>
                      <td className="mono">#{inc.id}</td>
                      <td>
                        <Link to={`/incidents/${inc.id}`} className="table-link">
                          {inc.title}
                        </Link>
                      </td>
                      <td>
                        <PriorityBadge priority={inc.priority} />
                      </td>
                      <td>
                        <StatusBadge status={inc.status} />
                      </td>
                      <td>{inc.createdByName}</td>
                      <td>{inc.assignedEngineerName || <span className="muted">Unassigned</span>}</td>
                      <td>{formatDateTime(inc.createdAt)}</td>
                      <td className="text-right">
                        <Link to={`/incidents/${inc.id}`} className="btn btn-secondary btn-sm">
                          Manage
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : (
          <div className="admin-users-grid">
            <form onSubmit={handleCreateUser} className="subpanel">
              <h3>
                <UserPlus size={16} /> Create User or Engineer
              </h3>
              <div className="form-stack">
                <div className="field">
                  <label htmlFor="admin-name">Full Name</label>
                  <input
                    id="admin-name"
                    type="text"
                    required
                    minLength={2}
                    value={newFullName}
                    onChange={(e) => setNewFullName(e.target.value)}
                    placeholder="Bob Engineer"
                  />
                </div>
                <div className="field">
                  <label htmlFor="admin-email">Email</label>
                  <input
                    id="admin-email"
                    type="email"
                    required
                    value={newEmail}
                    onChange={(e) => setNewEmail(e.target.value)}
                    placeholder="bob@company.com"
                  />
                </div>
                <div className="field">
                  <label htmlFor="admin-pass">Temporary Password</label>
                  <input
                    id="admin-pass"
                    type="password"
                    required
                    minLength={8}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Min 8 characters"
                  />
                </div>
                <div className="field">
                  <label htmlFor="admin-role">Role</label>
                  <select
                    id="admin-role"
                    value={newRole}
                    onChange={(e) => setNewRole(e.target.value as Role)}
                  >
                    <option value="ENGINEER">ENGINEER</option>
                    <option value="USER">USER</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </div>
                <button type="submit" className="btn btn-primary" disabled={creating}>
                  {creating ? 'Creating...' : 'Create Account'}
                </button>
              </div>
            </form>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {users.map((u) => (
                    <tr key={u.id}>
                      <td className="mono">#{u.id}</td>
                      <td>{u.fullName}</td>
                      <td>{u.email}</td>
                      <td>
                        <select
                          aria-label={`Role for ${u.fullName}`}
                          value={u.role}
                          onChange={(e) => handleRoleChange(u.id, e.target.value as Role)}
                        >
                          <option value="USER">USER</option>
                          <option value="ENGINEER">ENGINEER</option>
                          <option value="ADMIN">ADMIN</option>
                        </select>
                      </td>
                      <td>{formatDateTime(u.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
