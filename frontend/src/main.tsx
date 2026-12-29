import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClientProvider } from '@tanstack/react-query';
import { RouterProvider } from '@tanstack/react-router';
import './design-system/tokens.css';
import './design-system/app.css';
import { router } from './app/router';
import { queryClient } from './app/queryClient';

const raiz = document.getElementById('root');
if (raiz === null) {
  throw new Error('Elemento #root não encontrado.');
}

createRoot(raiz).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>
  </StrictMode>,
);

if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    void navigator.serviceWorker.register('/sw.js').catch(() => {
      // Shell PWA continua funcionando online sem o service worker.
    });
  });
}
