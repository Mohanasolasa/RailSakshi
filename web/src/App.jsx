import React, { useEffect, useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from './components/Layout';
import { DashboardPage } from './pages/DashboardPage';
import { JourneyRegistrationPage } from './pages/JourneyRegistrationPage';
import { VendorRecordingPage } from './pages/VendorRecordingPage';
import { PassengerStatementPage } from './pages/PassengerStatementPage';
import { ProductEvidencePage } from './pages/ProductEvidencePage';
import { AnalysisPage } from './pages/AnalysisPage';
import { ReportPage } from './pages/ReportPage';
import { apiClient } from './services/apiClient';

export function AppRoutes() {
  const [health, setHealth] = useState(null);
  const [backendReachable, setBackendReachable] = useState(false);

  useEffect(() => {
    let cancelled = false;
    apiClient
      .getHealth()
      .then((data) => {
        if (!cancelled) {
          setHealth(data);
          setBackendReachable(true);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setBackendReachable(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <Routes>
      <Route
        path="/"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <DashboardPage health={health} backendReachable={backendReachable} />
          </AppLayout>
        }
      />
      <Route
        path="/journey/new"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <JourneyRegistrationPage />
          </AppLayout>
        }
      />
      <Route
        path="/incidents/:incidentId/vendor-recording"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <VendorRecordingPage />
          </AppLayout>
        }
      />
      <Route
        path="/incidents/:incidentId/passenger-statement"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <PassengerStatementPage />
          </AppLayout>
        }
      />
      <Route
        path="/incidents/:incidentId/product-evidence"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <ProductEvidencePage />
          </AppLayout>
        }
      />
      <Route
        path="/incidents/:incidentId/analysis"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <AnalysisPage />
          </AppLayout>
        }
      />
      <Route
        path="/incidents/:incidentId/report"
        element={
          <AppLayout health={health} backendReachable={backendReachable}>
            <ReportPage />
          </AppLayout>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}
