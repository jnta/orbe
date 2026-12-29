import type { SessaoFoco } from '../../api/modelos';
import { calcularDuracaoTrabalhadaMs, formatarCronometro } from './duracao';
import { useAgora } from './useAgora';

interface Props {
  sessao: SessaoFoco;
  className?: string | undefined;
}

export function TempoDaSessao({ sessao, className }: Props) {
  const agora = useAgora();
  const duracaoMs = calcularDuracaoTrabalhadaMs(sessao, agora);
  const texto = formatarCronometro(duracaoMs);
  return (
    <span className={className} role="timer" aria-label={`Tempo trabalhado: ${texto}`}>
      {texto}
    </span>
  );
}
