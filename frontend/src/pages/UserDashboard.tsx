import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, PlusCircle, RefreshCw } from 'lucide-react';
import { extractApiError } from '../api/client';
import { incidentApi } from '../api/incidentApi';
import { PriorityBadge } from '../components/PriorityBadge';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { Incident, IncidentStats, IncidentStatus, Priority } from '../types';
import { formatDateTime, formatRelativeTime } from '../utils/formatters';

export const UserDashboard: React.FC = () => {
  const [stats, setStats] = useState<IncidentStats | null>(null);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [statusFilter, setStatusFilter] = useState<IncidentStatus | ''>('');
  const [priorityFilter, setPriorityFilter] = useState<Priority | ''>('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [statsRes, listRes] = await Promise.all([
        incidentApi.getStats(),
        incidentApi.list({
          scope: 'mine',
          status: statusFilter,
          priority: priorityFilter,
          size: 50
        })
      ]);
      setStats(statsRes);
      setIncidents(listRes.items);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [statusFilter, priorityFilter]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>My Incidents</h1>
          <p className="muted">Report incidents and track engineer investigation progress.</p>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={loadData}
            disabled={loading}
          >
            <RefreshCw size={15} />
            <span>Refresh</span>
          </button>
          <Link to="/incidents/new" className="btn btn-primary">
            <PlusCircle size={16} />
            <span>Report New Incident</span>
          </Link>
        </div>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={16} />
          <span>{error}</span>
        </div>
      )}

      <div className="stats-grid">
        <StatCard
          label="Total Reported"
          value={stats?.totalCount ?? 0}
          tone="neutral"
        />
        <StatCard
          label="Open"
          value={stats?.openCount ?? 0}
          tone="blue"
          hint="Awaiting engineer pickup"
        />
        <StatCard
          label="In Progress"
          value={(stats?.assignedCount ?? 0) + (stats?.inProgressCount ?? 0)}
          tone="amber"
          hint={
            stats
              ? `${stats.assignedCount} assigned · ${stats.inProgressCount} active`
              : undefined
          }
        />
        <StatCard
          label="Resolved"
          value={stats?.resolvedCount ?? 0}
          tone="green"
        />
      </div>

      <div className="card">
        <div className="table-toolbar">
          <h2>Reported Incidents</h2>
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
        </div>

        {loading ? (
          <div className="empty-state">Loading incidents...</div>
        ) : incidents.length === 0 ? (
          <div className="empty-state">
            <p>No incidents match the selected filters.</p>
            <Link to="/incidents/new" className="btn btn-primary btn-sm">
              Report an Incident
            </Link>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Title</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Assigned Engineer</th>
                  <th>Created</th>
                  <th>Updated</th>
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
                    <td>{inc.assignedEngineerName || <span className="muted">Unassigned</span>}</td>
                    <td title={formatDateTime(inc.createdAt)}>{formatDateTime(inc.createdAt)}</td>
                    <td title={formatDateTime(inc.updatedAt)}>{formatRelativeTime(inc.updatedAt)}</td>
                    <td className="text-right">
                      <Link to={`/incidents/${inc.id}`} className="btn btn-ghost btn-sm">
                        View
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
