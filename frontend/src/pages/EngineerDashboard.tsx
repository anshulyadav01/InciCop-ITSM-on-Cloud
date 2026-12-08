import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Hand, RefreshCw } from 'lucide-react';
import { extractApiError } from '../api/client';
import { incidentApi } from '../api/incidentApi';
import { PriorityBadge } from '../components/PriorityBadge';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { Incident, IncidentStats, IncidentStatus, Priority } from '../types';
import { formatDateTime, formatRelativeTime } from '../utils/formatters';

type EngineerTab = 'unassigned' | 'assigned' | 'in_progress' | 'resolved';

export const EngineerDashboard: React.FC = () => {
  const [activeTab, setActiveTab] = useState<EngineerTab>('unassigned');
  const [stats, setStats] = useState<IncidentStats | null>(null);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [priorityFilter, setPriorityFilter] = useState<Priority | ''>('');
  const [loading, setLoading] = useState(true);
  const [pickingUpId, setPickingUpId] = useState<number | null>(null);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const statusForTab: Record<EngineerTab, IncidentStatus | undefined> = {
        unassigned: undefined,
        assigned: 'ASSIGNED',
        in_progress: 'IN_PROGRESS',
        resolved: 'RESOLVED'
      };
      const scope = activeTab === 'unassigned' ? 'unassigned' : 'assigned_to_me';

      const [statsRes, listRes] = await Promise.all([
        incidentApi.getStats(),
        incidentApi.list({
          scope,
          status: statusForTab[activeTab],
          priority: priorityFilter,
          size: 50
        })
      ]);

      setStats(statsRes);
      setIncidents(listRes.items);
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setLoading(false);
    }
  }, [activeTab, priorityFilter]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handlePickUp = async (incidentId: number) => {
    setPickingUpId(incidentId);
    setBanner(null);
    try {
      await incidentApi.pickUp(incidentId);
      setBanner({
        type: 'success',
        text: `Incident #${incidentId} assigned to you. View it in My Assigned Incidents.`
      });
      await loadData();
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
      await loadData();
    } finally {
      setPickingUpId(null);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Engineer Workspace</h1>
          <p className="muted">Pick up unassigned incidents, investigate, and resolve tickets.</p>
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
        </div>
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
        <StatCard label="Unassigned" value={stats?.openCount ?? 0} tone="blue" />
        <StatCard label="Assigned to Me" value={stats?.assignedCount ?? 0} tone="indigo" />
        <StatCard label="In Progress" value={stats?.inProgressCount ?? 0} tone="amber" />
        <StatCard label="Resolved" value={stats?.resolvedCount ?? 0} tone="green" />
      </div>

      <div className="card">
        <div className="table-toolbar">
          <div className="tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'unassigned'}
              className={`tab-btn ${activeTab === 'unassigned' ? 'active' : ''}`}
              onClick={() => setActiveTab('unassigned')}
            >
              Unassigned ({stats?.openCount ?? 0})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'assigned'}
              className={`tab-btn ${activeTab === 'assigned' ? 'active' : ''}`}
              onClick={() => setActiveTab('assigned')}
            >
              My Assigned ({stats?.assignedCount ?? 0})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'in_progress'}
              className={`tab-btn ${activeTab === 'in_progress' ? 'active' : ''}`}
              onClick={() => setActiveTab('in_progress')}
            >
              In Progress ({stats?.inProgressCount ?? 0})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'resolved'}
              className={`tab-btn ${activeTab === 'resolved' ? 'active' : ''}`}
              onClick={() => setActiveTab('resolved')}
            >
              Resolved ({stats?.resolvedCount ?? 0})
            </button>
          </div>

          <div className="filter-group">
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
            {activeTab === 'unassigned'
              ? 'No unassigned incidents in the queue right now.'
              : 'No incidents in this view.'}
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Incident</th>
                  <th>Priority</th>
                  {activeTab !== 'unassigned' && <th>Status</th>}
                  <th>Reporter</th>
                  <th>Created</th>
                  <th className="text-right">Action</th>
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
                      {activeTab === 'unassigned' && (
                        <div className="table-subtext">{inc.descriptionPreview}</div>
                      )}
                    </td>
                    <td>
                      <PriorityBadge priority={inc.priority} />
                    </td>
                    {activeTab !== 'unassigned' && (
                      <td>
                        <StatusBadge status={inc.status} />
                      </td>
                    )}
                    <td>{inc.createdByName}</td>
                    <td title={formatDateTime(inc.createdAt)}>
                      {formatRelativeTime(inc.createdAt)}
                    </td>
                    <td className="text-right">
                      {activeTab === 'unassigned' ? (
                        <div className="inline-actions">
                          <Link to={`/incidents/${inc.id}`} className="btn btn-ghost btn-sm">
                            Details
                          </Link>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            disabled={pickingUpId === inc.id}
                            onClick={() => handlePickUp(inc.id)}
                          >
                            <Hand size={14} />
                            <span>{pickingUpId === inc.id ? 'Picking up...' : 'Pick Up'}</span>
                          </button>
                        </div>
                      ) : (
                        <Link to={`/incidents/${inc.id}`} className="btn btn-secondary btn-sm">
                          Open Ticket
                        </Link>
                      )}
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
