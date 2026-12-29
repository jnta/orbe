import { useEffect, useState } from 'react';

/**
 * Relógio monotônico de apresentação (performance.now), imune a ajuste do relógio de parede.
 * Só dispara re-renderizações; o tempo exibido vem da base do servidor + delta monotônico.
 */
export function useRelogioMonotonico(intervaloMs = 500): number {
  const [agora, setAgora] = useState<number>(() => performance.now());

  useEffect(() => {
    const id = window.setInterval(() => setAgora(performance.now()), intervaloMs);
    return () => window.clearInterval(id);
  }, [intervaloMs]);

  return agora;
}
