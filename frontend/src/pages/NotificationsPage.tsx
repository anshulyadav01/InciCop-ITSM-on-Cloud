import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Bell, Check, CheckCheck, RefreshCw } from 'lucide-react';
import { extractApiError } from '../api/client';
import { notificationApi } from '../api/notificationApi';
import { AppLayout } from '../components/AppLayout';
import { NotificationItem } from '../types';
import { formatDateTime } from '../utils/formatters';

export const NotificationsPage: React.FC = () => {
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await notificationApi.list();
      setItems(res.items);
      setUnreadCount(res.unreadCount);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (id: number) => {
    try {
      const updated = await notificationApi.markAsRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? updated : n)));
      setUnreadCount((c) => Math.max(0, c - 1));
      window.dispatchEvent(new CustomEvent('incicop:notifications-updated'));
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllAsRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
      window.dispatchEvent(new CustomEvent('incicop:notifications-updated'));
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  return (
    <AppLayout>
      <div className="page-header">
        <div>
          <h1>Notifications</h1>
          <p className="muted">
            {unreadCount > 0
              ? `You have ${unreadCount} unread notification${unreadCount === 1 ? '' : 's'}.`
              : 'You are all caught up.'}
          </p>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={loadNotifications}
            disabled={loading}
          >
            <RefreshCw size={15} />
            <span>Refresh</span>
          </button>
          {unreadCount > 0 && (
            <button type="button" className="btn btn-primary" onClick={handleMarkAllRead}>
              <CheckCheck size={16} />
              <span>Mark All Read</span>
            </button>
          )}
        </div>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={16} />
          <span>{error}</span>
        </div>
      )}

      <div className="card">
        {loading ? (
          <div className="empty-state">Loading notifications...</div>
        ) : items.length === 0 ? (
          <div className="empty-state">
            <Bell size={24} className="muted" />
            <p>No notifications yet. Events appear here when incidents are assigned or resolved.</p>
          </div>
        ) : (
          <div className="notifications-list">
            {items.map((n) => (
              <div
                key={n.id}
                className={`notification-row ${n.read ? 'is-read' : 'is-unread'}`}
              >
                <div className="notification-body">
                  <div className="notification-title-row">
                    {!n.read && <span className="unread-dot" />}
                    <strong>{n.title}</strong>
                    <span className="muted">{formatDateTime(n.createdAt)}</span>
                  </div>
                  <p>{n.message}</p>
                </div>
                <div className="inline-actions">
                  <Link to={`/incidents/${n.incidentId}`} className="btn btn-secondary btn-sm">
                    View #{n.incidentId}
                  </Link>
                  {!n.read && (
                    <button
                      type="button"
                      className="btn btn-ghost btn-sm"
                      onClick={() => handleMarkRead(n.id)}
                    >
                      <Check size={14} />
                      <span>Mark Read</span>
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </AppLayout>
  );
};
