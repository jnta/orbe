import type { SessaoFoco } from '../../api/modelos';
import { formatarCronometro, tempoExibidoMs } from './duracao';
import { useRelogioMonotonico } from './useRelogioMonotonico';

interface Props {
  sessao: SessaoFoco;
  className?: string | undefined;
}

export function TempoDaSessao({ sessao, className }: Props) {
  const agoraMonotonicoMs = useRelogioMonotonico();
  const duracaoMs = tempoExibidoMs(sessao, agoraMonotonicoMs);
  const texto = formatarCronometro(duracaoMs);
  return (
    <span className={className} role="timer" aria-label={`Tempo trabalhado: ${texto}`}>
      {texto}
    </span>
  );
}
