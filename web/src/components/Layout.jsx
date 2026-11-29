import React from 'react';
import { Link, NavLink, useParams } from 'react-router-dom';
import { Shield, Wifi, WifiOff } from 'lucide-react';

export function IncidentStepBar({ incidentId }) {
  if (!incidentId) return null;
  const steps = [
    { to: `/incidents/${incidentId}/vendor-recording`, label: '1. Vendor Recording' },
    { to: `/incidents/${incidentId}/passenger-statement`, label: '2. Passenger Statement' },
    { to: `/incidents/${incidentId}/product-evidence`, label: '3. Product Evidence' },
    { to: `/incidents/${incidentId}/analysis`, label: '4. Analysis' },
    { to: `/incidents/${incidentId}/report`, label: '5. Report' }
  ];
  return (
    <nav className="step-nav" aria-label="Incident workflow steps">
      {steps.map((step) => (
        <NavLink
          key={step.to}
          to={step.to}
          className={({ isActive }) => `step-link${isActive ? ' active' : ''}`}
        >
          {step.label}
        </NavLink>
      ))}
    </nav>
  );
}

export function AppLayout({ health, backendReachable, children }) {
  const { incidentId } = useParams();

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <Link to="/" className="brand-group">
            <Shield size={26} aria-hidden="true" />
            <div>
              <div className="brand-title">RailSakshi</div>
              <div className="brand-tagline">Every Passenger Deserves Fair Service.</div>
            </div>
          </Link>

          <div className="topbar-meta">
            <span className={`badge ${backendReachable ? 'badge-green' : 'badge-amber'}`}>
              {backendReachable ? <Wifi size={13} /> : <WifiOff size={13} />}
              {backendReachable ? 'API Connected' : 'Local Offline Mode'}
            </span>
            {health && (
              <span className="badge badge-neutral">
                {health.llmConfigured ? 'AI Analysis Ready' : 'Deterministic / Manual Mode'}
              </span>
            )}
          </div>
        </div>
      </header>

      <main className="main-container">
        {incidentId && <IncidentStepBar incidentId={incidentId} />}
        {children}
      </main>

      <footer className="footer">
        <div className="footer-inner">
          <span>RailSakshi Passenger Evidence Assistant. Not affiliated with Indian Railways or IRCTC.</span>
          <span>Never records covertly or declares guilt.</span>
        </div>
      </footer>
    </div>
  );
}
