import React from 'react';

interface StatCardProps {
  label: string;
  value: number;
  tone?: 'neutral' | 'blue' | 'amber' | 'green' | 'indigo';
  hint?: string;
}

export const StatCard: React.FC<StatCardProps> = ({
  label,
  value,
  tone = 'neutral',
  hint
}) => {
  return (
    <div className={`stat-card stat-tone-${tone}`}>
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
};
