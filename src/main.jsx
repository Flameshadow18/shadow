import React from 'react';
import ReactDOM from 'react-dom/client';
import { App } from './App.jsx';
import './index.css';

const rootEl = document.getElementById('root');
if (rootEl) {
  ReactDOM.createRoot(rootEl).render(
    <React.StrictMode>
      <App />
    </React.StrictMode>
  );
}

if (typeof window !== 'undefined' && 'serviceWorker' in navigator) {
  const isSecureContext =
    window.location.protocol === 'https:' ||
    window.location.hostname === 'localhost' ||
    window.location.hostname === '127.0.0.1';
  if (isSecureContext) {
    window.addEventListener('load', () => {
      const baseUrl = import.meta.env.BASE_URL || '/shadow/';
      navigator.serviceWorker.register(`${baseUrl}sw.js`, { scope: baseUrl }).catch((err) => {
        console.warn('Service worker registration skipped:', err);
      });
    });
  }
}
