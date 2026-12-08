import React from 'react';
import { AppLayout } from '../components/AppLayout';
import { useAuth } from '../context/AuthContext';
import { AdminDashboard } from './AdminDashboard';
import { EngineerDashboard } from './EngineerDashboard';
import { UserDashboard } from './UserDashboard';

export const DashboardPage: React.FC = () => {
  const { user } = useAuth();

  return (
    <AppLayout>
      {user?.role === 'ENGINEER' && <EngineerDashboard />}
      {user?.role === 'ADMIN' && <AdminDashboard />}
      {user?.role === 'USER' && <UserDashboard />}
    </AppLayout>
  );
};
