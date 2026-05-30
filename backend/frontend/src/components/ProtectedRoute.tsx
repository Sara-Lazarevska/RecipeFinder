import { PropsWithChildren } from 'react';
import { Navigate } from 'react-router-dom';
import LoadingState from './LoadingState';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ children }: PropsWithChildren) {
  const { token, isLoading } = useAuth();

  if (isLoading) {
    return <LoadingState label="Checking session..." />;
  }

  if (!token) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}

