import React from 'react';
import { Priority } from '../types';
import { priorityLabel } from '../utils/formatters';

export const PriorityBadge: React.FC<{ priority: Priority }> = ({ priority }) => {
  const classMap: Record<Priority, string> = {
    LOW: 'badge badge-priority-low',
    MEDIUM: 'badge badge-priority-medium',
    HIGH: 'badge badge-priority-high',
    CRITICAL: 'badge badge-priority-critical'
  };

  return (
    <span className={classMap[priority]}>
      <span className="priority-dot" />
      {priorityLabel(priority)}
    </span>
  );
};
