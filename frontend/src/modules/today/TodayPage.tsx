import { useQuery } from '@tanstack/react-query';
import { Link } from '@tanstack/react-router';
import { opcoesFocoAtivo, opcoesTarefas } from '../../app/consultas';
import { formatarDataLonga } from '../../app/foco/duracao';
import { TempoDaSessao } from '../../app/foco/TempoDaSessao';
import {
  Alerta,
  Botao,
  Cartao,
  EstadoVazio,
  IconePausa,
  IconePlay,
  Selo,
} from '../../design-system/componentes';

export function TodayPage() {
  const foco = useQuery(opcoesFocoAtivo);
  const tarefas = useQuery(opcoesTarefas);
  const sessao = foco.data?.ativa === true ? foco.data.sessao : null;
  const abertas = (tarefas.data ?? []).filter((tarefa) => tarefa.status === 'aberta').slice(0, 3);

  return (
    <div className="page">
      <header className="page__header">
        <p className="eyebrow">{formatarDataLonga(new Date())}</p>
        <h1 className="page-title">Hoje</h1>
        <p className="page__subtitle">
          Leitura breve do dia. Neste primeiro recorte, o foco e as tarefas ficam em Tasks.
        </p>
      </header>

      <div className="today-grid">
        <Cartao className="today-focus">
          <h2 className="section-title">Tarefa em foco</h2>
          {foco.isPending ? (
            <p role="status">Carregando foco…</p>
          ) : foco.isError ? (
            <div>
              <Alerta>Não foi possível carregar a sessão de foco.</Alerta>
              <Botao variante="secundario" onClick={() => void foco.refetch()}>
                Tentar novamente
              </Botao>
            </div>
          ) : sessao === null ? (
            <EstadoVazio
              descricao="Nenhuma sessão de foco em andamento."
              acao={
                <Link to="/tasks" className="orbe-button orbe-button--secundario">
                  Ir para Tasks
                </Link>
              }
            />
          ) : (
            <>
              <Selo icone={sessao.status === 'ativa' ? <IconePlay /> : <IconePausa />}>
                {sessao.status === 'ativa' ? 'Em foco' : 'Pausada'}
              </Selo>
              <p className="today-focus__title">{sessao.tarefaTitulo}</p>
              <TempoDaSessao sessao={sessao} className="timer" />
              <div className="today-focus__actions">
                <Link to="/tasks" className="orbe-button orbe-button--primario">
                  Abrir Tasks
                </Link>
              </div>
            </>
          )}
        </Cartao>

        <Cartao>
          <h2 className="section-title">Próximas tarefas</h2>
          {tarefas.isPending ? (
            <p role="status">Carregando tarefas…</p>
          ) : tarefas.isError ? (
            <div>
              <Alerta>Não foi possível carregar as tarefas.</Alerta>
              <Botao variante="secundario" onClick={() => void tarefas.refetch()}>
                Tentar novamente
              </Botao>
            </div>
          ) : abertas.length === 0 ? (
            <EstadoVazio
              descricao="Nenhuma tarefa aberta."
              acao={
                <Link to="/tasks" className="orbe-button orbe-button--secundario">
                  Criar tarefa em Tasks
                </Link>
              }
            />
          ) : (
            <>
              <ul className="today-list">
                {abertas.map((tarefa) => (
                  <li key={tarefa.id} className="today-list__item">
                    <p className="today-list__title">{tarefa.titulo}</p>
                  </li>
                ))}
              </ul>
              <Link to="/tasks" className="orbe-button orbe-button--secundario">
                Ver todas em Tasks
              </Link>
            </>
          )}
        </Cartao>
      </div>
    </div>
  );
}
