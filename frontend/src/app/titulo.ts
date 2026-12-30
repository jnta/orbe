import { useEffect } from 'react';

export function tituloDocumento(titulo: string): string {
  return `${titulo} · Orbe`;
}

export function useTituloPagina(titulo: string) {
  useEffect(() => {
    document.title = tituloDocumento(titulo);
  }, [titulo]);
}
