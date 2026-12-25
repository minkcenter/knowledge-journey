import { useState } from 'react';
import { fetchHealth } from './api/client.js';
import CatalogBrowser from './components/CatalogBrowser.jsx';

export default function App() {
  const [activeView, setActiveView] = useState('catalog');
  const [status, setStatus] = useState(null);
  const [error, setError] = useState('');
  const [checking, setChecking] = useState(false);

  async function handleCheckBackend() {
    setChecking(true);
    setError('');
    setStatus(null);

    try {
      const payload = await fetchHealth();
      setStatus(payload.data);
    } catch (err) {
      setError(err.message || 'Unable to reach backend API');
    } finally {
      setChecking(false);
    }
  }

  return (
    <main className="page">
      <header className="card app-header">
        <div>
          <h1>Knowledge Journey</h1>
          <p className="subtitle">
            Multi-domain self-learning library · Phase 2 Catalog
          </p>
        </div>
        <nav className="nav-tabs" aria-label="Primary">
          <button
            type="button"
            className={activeView === 'catalog' ? 'tab-btn active' : 'tab-btn'}
            onClick={() => setActiveView('catalog')}
          >
            Catalog
          </button>
          <button
            type="button"
            className={activeView === 'system' ? 'tab-btn active' : 'tab-btn'}
            onClick={() => setActiveView('system')}
          >
            System Status
          </button>
        </nav>
      </header>

      {activeView === 'catalog' ? (
        <CatalogBrowser />
      ) : (
        <section className="card">
          <h2>Backend Connectivity Check</h2>
          <button
            type="button"
            className="primary-btn"
            onClick={handleCheckBackend}
            disabled={checking}
          >
            {checking ? 'Checking...' : 'Check /api/health'}
          </button>

          {status && (
            <div className="status-box status-ok">
              Service: <strong>{status.service}</strong> | Status:{' '}
              <strong>{status.status}</strong> | Phase:{' '}
              <strong>{status.phase}</strong>
            </div>
          )}

          {error && <div className="status-box status-err">{error}</div>}
        </section>
      )}
    </main>
  );
}
