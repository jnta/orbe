import { useQuery } from '@tanstack/react-query';
import { Link } from '@tanstack/react-router';
import { opcoesEstudos, opcoesFocoAtivo } from './consultas';
import { TempoDaSessao } from './foco/TempoDaSessao';
import { IconePausa, IconePlay } from '../design-system/componentes';

export function IndicadorDeFoco() {
  const foco = useQuery(opcoesFocoAtivo);
  const sessaoAtiva = foco.data?.ativa === true ? foco.data.sessao : null;
  const estudos = useQuery({ ...opcoesEstudos, enabled: sessaoAtiva !== null });
  const estudoDaSessao =
    sessaoAtiva !== null
      ? (estudos.data?.itens.find((item) => item.tarefaId === sessaoAtiva.tarefaId) ?? null)
      : null;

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

  const sessao = sessaoAtiva;
  if (sessao === null) {
    return <div className="focus-chip focus-chip--vazio">Sem foco em andamento</div>;
  }

  const ativa = sessao.status === 'ativa';
  const rotulo = ativa ? 'Em foco' : 'Pausada';
  const destino = estudoDaSessao !== null ? '/estudos' : '/tasks';
  const destinoNome = estudoDaSessao !== null ? 'Estudos' : 'Tasks';
  return (
    <Link
      to={destino}
      className="focus-chip focus-chip--ativo"
      title={`${rotulo} · ${sessao.tarefaTitulo}`}
    >
      <span className="focus-chip__estado">
        {ativa ? <IconePlay tamanho="sm" /> : <IconePausa tamanho="sm" />}
        <span className="focus-chip__estado-texto">{rotulo}</span>
      </span>
      <span className="focus-chip__tarefa">{sessao.tarefaTitulo}</span>
      <TempoDaSessao sessao={sessao} className="focus-chip__tempo" />
      <span className="sr-only">Abrir {destinoNome}</span>
    </Link>
  );
}
