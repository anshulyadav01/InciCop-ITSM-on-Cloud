import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, Send } from 'lucide-react';
import { extractApiError } from '../api/client';
import { incidentApi } from '../api/incidentApi';
import { AppLayout } from '../components/AppLayout';
import { Priority } from '../types';

export const CreateIncidentPage: React.FC = () => {
  const navigate = useNavigate();

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [priority, setPriority] = useState<Priority>('MEDIUM');
  const [initialComment, setInitialComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const detail = await incidentApi.create({
        title: title.trim(),
        description: description.trim(),
        priority,
        initialComment: initialComment.trim()
      });
      navigate(`/incidents/${detail.incident.id}`, {
        replace: true,
        state: {
          createdSuccess: `Incident #${detail.incident.id} submitted with OPEN status.`
        }
      });
    } catch (err) {
      const apiErr = extractApiError(err);
      if (apiErr.fieldErrors) {
        const msg = Object.values(apiErr.fieldErrors)[0];
        setError(msg || apiErr.message);
      } else {
        setError(apiErr.message);
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppLayout>
      <div className="page-header">
        <div>
          <Link to="/dashboard" className="back-link">
            <ArrowLeft size={16} />
            <span>Back to Dashboard</span>
          </Link>
          <h1>Report New Incident</h1>
          <p className="muted">
            Provide clear details so an on-call engineer can pick up and investigate quickly.
          </p>
        </div>
      </div>

      <div className="card form-card">
        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="form-stack">
          <div className="field">
            <label htmlFor="title">Incident Title *</label>
            <input
              id="title"
              type="text"
              required
              minLength={3}
              maxLength={200}
              placeholder="e.g., Payment service returning 502 Bad Gateway"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="field">
            <label htmlFor="priority">Priority *</label>
            <select
              id="priority"
              value={priority}
              onChange={(e) => setPriority(e.target.value as Priority)}
            >
              <option value="LOW">Low — Minor issue or cosmetic defect</option>
              <option value="MEDIUM">Medium — Degraded non-critical workflow</option>
              <option value="HIGH">High — Major functionality impacted</option>
              <option value="CRITICAL">Critical — Production outage or severe impact</option>
            </select>
          </div>

          <div className="field">
            <label htmlFor="description">Description *</label>
            <textarea
              id="description"
              required
              minLength={5}
              maxLength={5000}
              rows={5}
              placeholder="Describe what is happening, affected systems, and reproduction steps..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="field">
            <label htmlFor="initialComment">Initial Comment / Context *</label>
            <textarea
              id="initialComment"
              required
              minLength={2}
              maxLength={2000}
              rows={3}
              placeholder="Add initial observations, timestamps, or error IDs..."
              value={initialComment}
              onChange={(e) => setInitialComment(e.target.value)}
            />
          </div>

          <div className="form-actions">
            <Link to="/dashboard" className="btn btn-secondary">
              Cancel
            </Link>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              <Send size={16} />
              <span>{submitting ? 'Submitting...' : 'Submit Incident'}</span>
            </button>
          </div>
        </form>
      </div>
    </AppLayout>
  );
};
