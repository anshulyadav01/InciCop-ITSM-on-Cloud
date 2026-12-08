import React from 'react';
import { IncidentStatus } from '../types';
import { statusLabel } from '../utils/formatters';

export const StatusBadge: React.FC<{ status: IncidentStatus }> = ({ status }) => {
  const classMap: Record<IncidentStatus, string> = {
    OPEN: 'badge badge-status-open',
    ASSIGNED: 'badge badge-status-assigned',
    IN_PROGRESS: 'badge badge-status-progress',
    RESOLVED: 'badge badge-status-resolved'
  };

  return <span className={classMap[status]}>{statusLabel(status)}</span>;
};
