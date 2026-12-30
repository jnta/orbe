import { useQuery } from '@tanstack/react-query';
import { Link } from '@tanstack/react-router';
import { opcoesFocoAtivo } from './consultas';
import { TempoDaSessao } from './foco/TempoDaSessao';
import { IconePausa, IconePlay } from '../design-system/componentes';

export function IndicadorDeFoco() {
  const foco = useQuery(opcoesFocoAtivo);

  if (foco.isPending) {
    return (
      <div className="focus-chip focus-chip--vazio" role="status">
        Carregando foco…
      </div>
    );
  }

  if (foco.isError) {
    return <div className="focus-chip focus-chip--vazio">Foco indisponível</div>;
  }

  const sessao = foco.data.ativa ? foco.data.sessao : null;
  if (sessao === null) {
    return <div className="focus-chip focus-chip--vazio">Sem foco em andamento</div>;
  }

  const ativa = sessao.status === 'ativa';
  const rotulo = ativa ? 'Em foco' : 'Pausada';
  return (
    <Link
      to="/tasks"
      className="focus-chip focus-chip--ativo"
      title={`${rotulo} · ${sessao.tarefaTitulo}`}
    >
      <span className="focus-chip__estado">
        {ativa ? <IconePlay tamanho="sm" /> : <IconePausa tamanho="sm" />}
        <span className="focus-chip__estado-texto">{rotulo}</span>
      </span>
      <span className="focus-chip__tarefa">{sessao.tarefaTitulo}</span>
      <TempoDaSessao sessao={sessao} className="focus-chip__tempo" />
      <span className="sr-only">Abrir Tasks</span>
    </Link>
  );
}
