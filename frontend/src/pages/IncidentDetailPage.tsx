import React, { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  Clock,
  Hand,
  MessageSquare,
  Play,
  Send,
  UserCheck
} from 'lucide-react';
import { extractApiError } from '../api/client';
import { incidentApi } from '../api/incidentApi';
import { userApi } from '../api/userApi';
import { AppLayout } from '../components/AppLayout';
import { PriorityBadge } from '../components/PriorityBadge';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { IncidentDetail, User } from '../types';
import { formatDateTime } from '../utils/formatters';

export const IncidentDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const incidentId = Number(id);
  const { user } = useAuth();
  const location = useLocation();
  const createdBanner =
    (location.state as { createdSuccess?: string } | null)?.createdSuccess || null;

  const [detail, setDetail] = useState<IncidentDetail | null>(null);
  const [engineers, setEngineers] = useState<User[]>([]);
  const [selectedEngineerId, setSelectedEngineerId] = useState<string>('');
  const [loading, setLoading] = useState(true);
  const [actionBusy, setActionBusy] = useState(false);
  const [commentText, setCommentText] = useState('');
  const [resolutionText, setResolutionText] = useState('');
  const [showResolveBox, setShowResolveBox] = useState(false);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(
    createdBanner ? { type: 'success', text: createdBanner } : null
  );

  const loadDetail = useCallback(async () => {
    if (!Number.isFinite(incidentId)) {
      setBanner({ type: 'error', text: 'Invalid incident ID.' });
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const data = await incidentApi.getById(incidentId);
      setDetail(data);
      if (user?.role === 'ADMIN' && data.incident.status === 'OPEN') {
        const engList = await userApi.listEngineers();
        setEngineers(engList);
        if (engList.length > 0) {
          setSelectedEngineerId(String(engList[0].id));
        }
      }
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setLoading(false);
    }
  }, [incidentId, user?.role]);

  useEffect(() => {
    loadDetail();
  }, [loadDetail]);

  const handlePickUp = async () => {
    setActionBusy(true);
    setBanner(null);
    try {
      const updated = await incidentApi.pickUp(incidentId);
      setDetail(updated);
      setBanner({ type: 'success', text: `Incident #${incidentId} assigned to you.` });
      window.dispatchEvent(new CustomEvent('incicop:notifications-updated'));
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
      await loadDetail();
    } finally {
      setActionBusy(false);
    }
  };

  const handleAdminAssign = async () => {
    const target = engineers.find((e) => String(e.id) === selectedEngineerId);
    if (!target) return;
    setActionBusy(true);
    setBanner(null);
    try {
      const updated = await incidentApi.assign(incidentId, target.id, target.fullName);
      setDetail(updated);
      setBanner({
        type: 'success',
        text: `Incident #${incidentId} assigned to ${target.fullName}.`
      });
      window.dispatchEvent(new CustomEvent('incicop:notifications-updated'));
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setActionBusy(false);
    }
  };

  const handleStartInvestigation = async () => {
    setActionBusy(true);
    setBanner(null);
    try {
      const updated = await incidentApi.updateStatus(incidentId, 'IN_PROGRESS');
      setDetail(updated);
      setBanner({
        type: 'success',
        text: `Incident #${incidentId} is now In Progress.`
      });
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setActionBusy(false);
    }
  };

  const handleResolve = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!resolutionText.trim()) {
      setBanner({ type: 'error', text: 'A resolution comment is required.' });
      return;
    }
    setActionBusy(true);
    setBanner(null);
    try {
      const updated = await incidentApi.resolve(incidentId, resolutionText.trim());
      setDetail(updated);
      setResolutionText('');
      setShowResolveBox(false);
      setBanner({
        type: 'success',
        text: `Incident #${incidentId} has been resolved.`
      });
      window.dispatchEvent(new CustomEvent('incicop:notifications-updated'));
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setActionBusy(false);
    }
  };

  const handleAddComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    setActionBusy(true);
    setBanner(null);
    try {
      await incidentApi.addComment(incidentId, commentText.trim());
      setCommentText('');
      await loadDetail();
    } catch (err) {
      setBanner({ type: 'error', text: extractApiError(err).message });
    } finally {
      setActionBusy(false);
    }
  };

  if (loading && !detail) {
    return (
      <AppLayout>
        <div className="empty-state">Loading incident details...</div>
      </AppLayout>
    );
  }

  if (!detail) {
    return (
      <AppLayout>
        <Link to="/dashboard" className="back-link">
          <ArrowLeft size={16} />
          <span>Back to Dashboard</span>
        </Link>
        {banner && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={16} />
            <span>{banner.text}</span>
          </div>
        )}
      </AppLayout>
    );
  }

  const { incident, comments, activities } = detail;
  const isAssignedEngineer =
    user?.role === 'ENGINEER' && incident.assignedEngineerId === user.id;
  const canOperateStatus = isAssignedEngineer || user?.role === 'ADMIN';
  const canComment =
    user?.role === 'ADMIN' ||
    (user?.role === 'USER' && incident.createdByUserId === user.id) ||
    isAssignedEngineer;

  return (
    <AppLayout>
      <div className="page-header">
        <div>
          <Link to="/dashboard" className="back-link">
            <ArrowLeft size={16} />
            <span>Back to Dashboard</span>
          </Link>
          <div className="ticket-title-row">
            <span className="ticket-id-pill">Incident #{incident.id}</span>
            <StatusBadge status={incident.status} />
            <PriorityBadge priority={incident.priority} />
          </div>
          <h1>{incident.title}</h1>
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

      <div className="detail-grid">
        <div className="detail-main">
          {/* Action bar based on role and current state */}
          {incident.status === 'OPEN' && user?.role === 'ENGINEER' && (
            <div className="card action-banner">
              <div>
                <strong>Unassigned Incident</strong>
                <p className="muted">Pick up this incident to begin investigation.</p>
              </div>
              <button
                type="button"
                className="btn btn-primary"
                disabled={actionBusy}
                onClick={handlePickUp}
              >
                <Hand size={16} />
                <span>{actionBusy ? 'Picking up...' : 'Pick Up Incident'}</span>
              </button>
            </div>
          )}

          {incident.status === 'OPEN' && user?.role === 'ADMIN' && (
            <div className="card action-banner">
              <div>
                <strong>Assign Engineer</strong>
                <p className="muted">Select an active engineer to handle this ticket.</p>
              </div>
              {engineers.length === 0 ? (
                <span className="muted">No engineers available. Create one in Users tab.</span>
              ) : (
                <div className="inline-actions">
                  <select
                    aria-label="Select engineer"
                    value={selectedEngineerId}
                    onChange={(e) => setSelectedEngineerId(e.target.value)}
                  >
                    {engineers.map((eng) => (
                      <option key={eng.id} value={eng.id}>
                        {eng.fullName} ({eng.email})
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    className="btn btn-primary"
                    disabled={actionBusy}
                    onClick={handleAdminAssign}
                  >
                    <UserCheck size={16} />
                    <span>Assign</span>
                  </button>
                </div>
              )}
            </div>
          )}

          {incident.status === 'ASSIGNED' && canOperateStatus && (
            <div className="card action-banner">
              <div>
                <strong>Ready for Investigation</strong>
                <p className="muted">Move this incident to In Progress when you start work.</p>
              </div>
              <button
                type="button"
                className="btn btn-primary"
                disabled={actionBusy}
                onClick={handleStartInvestigation}
              >
                <Play size={16} />
                <span>Start Investigation</span>
              </button>
            </div>
          )}

          {incident.status === 'IN_PROGRESS' && canOperateStatus && (
            <div className="card action-panel">
              <div className="action-banner-inline">
                <div>
                  <strong>Investigation In Progress</strong>
                  <p className="muted">
                    When the root cause is fixed, resolve the incident with a mandatory summary.
                  </p>
                </div>
                {!showResolveBox && (
                  <button
                    type="button"
                    className="btn btn-success"
                    onClick={() => setShowResolveBox(true)}
                  >
                    <CheckCircle2 size={16} />
                    <span>Resolve Incident</span>
                  </button>
                )}
              </div>

              {showResolveBox && (
                <form onSubmit={handleResolve} className="resolve-form">
                  <label htmlFor="resolutionComment">Resolution Summary *</label>
                  <textarea
                    id="resolutionComment"
                    required
                    minLength={3}
                    maxLength={2000}
                    rows={3}
                    placeholder="Explain the fix applied and verification steps..."
                    value={resolutionText}
                    onChange={(e) => setResolutionText(e.target.value)}
                  />
                  <div className="form-actions">
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => setShowResolveBox(false)}
                    >
                      Cancel
                    </button>
                    <button type="submit" className="btn btn-success btn-sm" disabled={actionBusy}>
                      <CheckCircle2 size={15} />
                      <span>{actionBusy ? 'Resolving...' : 'Confirm Resolution'}</span>
                    </button>
                  </div>
                </form>
              )}
            </div>
          )}

          {incident.status === 'RESOLVED' && (
            <div className="alert alert-success">
              <CheckCircle2 size={16} />
              <span>
                This incident was resolved on {formatDateTime(incident.resolvedAt)}
                {incident.assignedEngineerName ? ` by ${incident.assignedEngineerName}` : ''}.
              </span>
            </div>
          )}

          <section className="card">
            <h2>Description</h2>
            <p className="description-body">{incident.description}</p>
          </section>

          <section className="card">
            <div className="section-head">
              <h2>
                <MessageSquare size={17} /> Comments ({comments.length})
              </h2>
            </div>

            <div className="comments-list">
              {comments.map((c) => (
                <div key={c.id} className="comment-item">
                  <div className="comment-meta">
                    <span className="comment-author">{c.authorName}</span>
                    <span className="role-pill">{c.authorRole}</span>
                    <span className="muted">{formatDateTime(c.createdAt)}</span>
                  </div>
                  <p className="comment-body">{c.content}</p>
                </div>
              ))}
            </div>

            {canComment && (
              <form onSubmit={handleAddComment} className="comment-form">
                <label htmlFor="newComment">Add Comment</label>
                <textarea
                  id="newComment"
                  required
                  rows={3}
                  maxLength={2000}
                  placeholder="Share an update, diagnostic note, or question..."
                  value={commentText}
                  onChange={(e) => setCommentText(e.target.value)}
                />
                <div className="form-actions">
                  <button
                    type="submit"
                    className="btn btn-primary btn-sm"
                    disabled={actionBusy || !commentText.trim()}
                  >
                    <Send size={14} />
                    <span>Post Comment</span>
                  </button>
                </div>
              </form>
            )}
          </section>
        </div>

        <aside className="detail-sidebar">
          <section className="card">
            <h2>Incident Details</h2>
            <dl className="meta-list">
              <div>
                <dt>Incident ID</dt>
                <dd className="mono">#{incident.id}</dd>
              </div>
              <div>
                <dt>Status</dt>
                <dd>
                  <StatusBadge status={incident.status} />
                </dd>
              </div>
              <div>
                <dt>Priority</dt>
                <dd>
                  <PriorityBadge priority={incident.priority} />
                </dd>
              </div>
              <div>
                <dt>Reporter</dt>
                <dd>{incident.createdByName}</dd>
              </div>
              <div>
                <dt>Assigned Engineer</dt>
                <dd>
                  {incident.assignedEngineerName || <span className="muted">Unassigned</span>}
                </dd>
              </div>
              <div>
                <dt>Created</dt>
                <dd>{formatDateTime(incident.createdAt)}</dd>
              </div>
              <div>
                <dt>Last Updated</dt>
                <dd>{formatDateTime(incident.updatedAt)}</dd>
              </div>
              {incident.resolvedAt && (
                <div>
                  <dt>Resolved</dt>
                  <dd>{formatDateTime(incident.resolvedAt)}</dd>
                </div>
              )}
            </dl>
          </section>

          <section className="card">
            <h2>
              <Clock size={16} /> Activity Timeline
            </h2>
            <ol className="timeline">
              {activities.map((act) => (
                <li key={act.id} className="timeline-item">
                  <div className="timeline-dot" />
                  <div className="timeline-content">
                    <div className="timeline-desc">{act.description}</div>
                    <div className="timeline-meta">
                      <span>{act.actorName}</span> · <span>{formatDateTime(act.createdAt)}</span>
                    </div>
                  </div>
                </li>
              ))}
            </ol>
          </section>
        </aside>
      </div>
    </AppLayout>
  );
};
