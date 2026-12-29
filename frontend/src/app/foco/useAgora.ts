import { useEffect, useState } from 'react';

/** Marca o relógio local só para re-renderizar a exibição; o tempo vem sempre dos intervalos. */
export function useAgora(intervaloMs = 500): number {
  const [agora, setAgora] = useState<number>(() => Date.now());

  useEffect(() => {
    const id = window.setInterval(() => setAgora(Date.now()), intervaloMs);
    return () => window.clearInterval(id);
  }, [intervaloMs]);

  return agora;
}
