import { useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  concluirTarefa,
  criarTarefa,
  encerrarFoco,
  iniciarFoco,
  pausarFoco,
  retomarFoco,
} from '../../api/cliente';
import type { SessaoAtiva, SessaoFoco } from '../../api/modelos';
import { chaves, opcoesFocoAtivo, opcoesHistorico, opcoesTarefas } from '../../app/consultas';
import { formatarCronometro, formatarDataHora, mensagemDeErro } from '../../app/foco/duracao';
import { TempoDaSessao } from '../../app/foco/TempoDaSessao';
import {
  Alerta,
  Botao,
  Cartao,
  EstadoVazio,
  IconeCheck,
  IconeCirculo,
  IconeEncerrar,
  IconePausa,
  IconePlay,
  Selo,
} from '../../design-system/componentes';

export function TasksPage() {
  const cliente = useQueryClient();
  const tarefas = useQuery(opcoesTarefas);
  const focoAtivo = useQuery(opcoesFocoAtivo);
  const historico = useQuery(opcoesHistorico);

  const [titulo, setTitulo] = useState('');
  const [erroFormulario, setErroFormulario] = useState<string | null>(null);
  const [erroAcao, setErroAcao] = useState<string | null>(null);

  const sessaoAberta = focoAtivo.data?.ativa === true ? focoAtivo.data.sessao : null;

  function aoErroDaAcao(erro: unknown) {
    setErroAcao(mensagemDeErro(erro));
  }

  function atualizarFoco(sessao: SessaoFoco) {
    setErroAcao(null);
    const estado: SessaoAtiva =
      sessao.status === 'encerrada' ? { ativa: false, sessao: null } : { ativa: true, sessao };
    cliente.setQueryData(chaves.focoAtivo, estado);
    void cliente.invalidateQueries({ queryKey: chaves.focoAtivo });
    void cliente.invalidateQueries({ queryKey: chaves.focoHistorico });
  }

  const criar = useMutation({
    mutationFn: criarTarefa,
    onSuccess: async () => {
      setTitulo('');
      setErroFormulario(null);
      setErroAcao(null);
      await cliente.invalidateQueries({ queryKey: chaves.tarefas });
    },
    onError: (erro) => setErroFormulario(mensagemDeErro(erro)),
  });

  const concluir = useMutation({
    mutationFn: concluirTarefa,
    onSuccess: async () => {
      setErroAcao(null);
      await cliente.invalidateQueries({ queryKey: chaves.tarefas });
    },
    onError: aoErroDaAcao,
  });

  const iniciar = useMutation({
    mutationFn: iniciarFoco,
    onSuccess: atualizarFoco,
    onError: aoErroDaAcao,
  });

  const pausar = useMutation({
    mutationFn: pausarFoco,
    onSuccess: atualizarFoco,
    onError: aoErroDaAcao,
  });

  const retomar = useMutation({
    mutationFn: retomarFoco,
    onSuccess: atualizarFoco,
    onError: aoErroDaAcao,
  });

  const encerrar = useMutation({
    mutationFn: encerrarFoco,
    onSuccess: atualizarFoco,
    onError: aoErroDaAcao,
  });

  function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const limpo = titulo.trim();
    if (limpo.length === 0) {
      setErroFormulario('O título da tarefa é obrigatório.');
      return;
    }
    if (limpo.length > 200) {
      setErroFormulario('O título da tarefa deve ter no máximo 200 caracteres.');
      return;
    }
    setErroFormulario(null);
    criar.mutate(limpo);
  }

  return (
    <div className="page">
      <header className="page__header">
        <p className="eyebrow">Tasks · foco</p>
        <h1 className="page-title">Tasks</h1>
        <p className="page__subtitle">
          Crie tarefas, inicie o foco e acompanhe o tempo trabalhado em cada sessão.
        </p>
      </header>

      {erroAcao !== null ? <Alerta>{erroAcao}</Alerta> : null}

      <div className="tasks-top">
        <Cartao>
          <h2 className="section-title">Nova tarefa</h2>
          <form className="tasks-form" onSubmit={aoSubmeter} noValidate>
            <div className="orbe-field">
              <label htmlFor="titulo-tarefa">Título da tarefa</label>
              <input
                id="titulo-tarefa"
                name="titulo"
                type="text"
                value={titulo}
                onChange={(evento) => setTitulo(evento.target.value)}
                aria-invalid={erroFormulario !== null}
                aria-describedby={
                  erroFormulario !== null ? 'dica-titulo erro-nova-tarefa' : 'dica-titulo'
                }
                maxLength={200}
                required
              />
              <p className="field-hint" id="dica-titulo">
                Obrigatório, até 200 caracteres.
              </p>
            </div>
            {erroFormulario !== null ? (
              <Alerta id="erro-nova-tarefa">{erroFormulario}</Alerta>
            ) : null}
            <Botao type="submit" disabled={criar.isPending}>
              {criar.isPending ? 'Criando…' : 'Criar tarefa'}
            </Botao>
          </form>
        </Cartao>

        <Cartao className="focus-card">
          <h2 className="section-title">Foco</h2>
          {focoAtivo.isPending ? (
            <p role="status">Carregando foco…</p>
          ) : focoAtivo.isError ? (
            <div>
              <Alerta>Não foi possível carregar a sessão de foco.</Alerta>
              <Botao variante="secundario" onClick={() => void focoAtivo.refetch()}>
                Tentar novamente
              </Botao>
            </div>
          ) : sessaoAberta === null ? (
            <EstadoVazio descricao="Nenhuma sessão de foco em andamento. Inicie o foco a partir de uma tarefa aberta." />
          ) : (
            <>
              <Selo icone={sessaoAberta.status === 'ativa' ? <IconePlay /> : <IconePausa />}>
                {sessaoAberta.status === 'ativa' ? 'Em foco' : 'Pausada'}
              </Selo>
              <p className="focus-card__task">{sessaoAberta.tarefaTitulo}</p>
              <TempoDaSessao sessao={sessaoAberta} className="timer" />
              <p className="focus-card__hint">
                {sessaoAberta.status === 'ativa'
                  ? 'O relógio continua ao trocar de rota.'
                  : 'O tempo pausado não conta como trabalhado.'}
              </p>
              <div className="focus-card__actions">
                {sessaoAberta.status === 'ativa' ? (
                  <Botao
                    variante="secundario"
                    onClick={() => pausar.mutate(sessaoAberta.id)}
                    disabled={pausar.isPending}
                  >
                    <IconePausa />
                    {pausar.isPending ? 'Pausando…' : 'Pausar foco'}
                  </Botao>
                ) : (
                  <Botao
                    variante="primario"
                    onClick={() => retomar.mutate(sessaoAberta.id)}
                    disabled={retomar.isPending}
                  >
                    <IconePlay />
                    {retomar.isPending ? 'Retomando…' : 'Retomar foco'}
                  </Botao>
                )}
                <Botao
                  variante="perigo"
                  onClick={() => encerrar.mutate(sessaoAberta.id)}
                  disabled={encerrar.isPending}
                >
                  <IconeEncerrar />
                  {encerrar.isPending ? 'Encerrando…' : 'Encerrar foco'}
                </Botao>
              </div>
            </>
          )}
        </Cartao>
      </div>

      <Cartao>
        <div className="section-heading">
          <h2 className="section-title">Tarefas</h2>
          {sessaoAberta !== null ? (
            <p className="section-hint">
              Há uma sessão em andamento. Encerre-a antes de iniciar outro foco.
            </p>
          ) : null}
        </div>
        {tarefas.isPending ? (
          <p role="status">Carregando tarefas…</p>
        ) : tarefas.isError ? (
          <div>
            <Alerta>Não foi possível carregar as tarefas.</Alerta>
            <Botao variante="secundario" onClick={() => void tarefas.refetch()}>
              Tentar novamente
            </Botao>
          </div>
        ) : tarefas.data.length === 0 ? (
          <EstadoVazio descricao="Nenhuma tarefa criada ainda. Crie a primeira acima." />
        ) : (
          <ul className="task-list">
            {tarefas.data.map((tarefa) => {
              const aberta = tarefa.status === 'aberta';
              const emAndamentoNesta = sessaoAberta !== null && sessaoAberta.tarefaId === tarefa.id;
              const iniciarDesabilitado =
                !aberta || sessaoAberta !== null || iniciar.isPending || concluir.isPending;
              return (
                <li key={tarefa.id} className="task-item">
                  <div className="task-item__info">
                    <p className="task-item__title">{tarefa.titulo}</p>
                    <p className="task-item__meta">Criada em {formatarDataHora(tarefa.criadaEm)}</p>
                  </div>
                  <div className="task-item__status">
                    <Selo icone={aberta ? <IconeCirculo /> : <IconeCheck />}>
                      {aberta ? 'Aberta' : 'Concluída'}
                    </Selo>
                  </div>
                  {aberta ? (
                    <div className="task-item__actions">
                      <Botao
                        variante="secundario"
                        onClick={() => {
                          setErroAcao(null);
                          iniciar.mutate(tarefa.id);
                        }}
                        disabled={iniciarDesabilitado}
                        aria-label={
                          emAndamentoNesta
                            ? `Sessão de foco em andamento: ${tarefa.titulo}`
                            : `Iniciar foco em ${tarefa.titulo}`
                        }
                      >
                        <IconePlay />
                        {emAndamentoNesta
                          ? sessaoAberta.status === 'pausada'
                            ? 'Sessão pausada'
                            : 'Sessão em andamento'
                          : 'Iniciar foco'}
                      </Botao>
                      <Botao
                        variante="secundario"
                        onClick={() => {
                          setErroAcao(null);
                          concluir.mutate(tarefa.id);
                        }}
                        disabled={emAndamentoNesta || concluir.isPending || iniciar.isPending}
                        aria-label={`Concluir tarefa ${tarefa.titulo}`}
                      >
                        <IconeCheck />
                        Concluir
                      </Botao>
                    </div>
                  ) : null}
                </li>
              );
            })}
          </ul>
        )}
      </Cartao>

      <Cartao>
        <h2 className="section-title">Histórico de sessões</h2>
        {historico.isPending ? (
          <p role="status">Carregando histórico…</p>
        ) : historico.isError ? (
          <div>
            <Alerta>Não foi possível carregar o histórico.</Alerta>
            <Botao variante="secundario" onClick={() => void historico.refetch()}>
              Tentar novamente
            </Botao>
          </div>
        ) : historico.data.length === 0 ? (
          <EstadoVazio descricao="Nenhuma sessão encerrada ainda. Encerre um foco para ver a duração aqui." />
        ) : (
          <ul className="history-list">
            {historico.data.map((sessao) => (
              <li key={sessao.id} className="history-item">
                <div>
                  <p className="history-item__title">{sessao.tarefaTitulo}</p>
                  <p className="history-item__meta">
                    Encerrada em {formatarDataHora(sessao.encerradaEm)} · Início{' '}
                    {formatarDataHora(sessao.iniciadaEm)}
                  </p>
                </div>
                <div className="history-item__duration">
                  <span className="history-item__label">Duração trabalhada</span>
                  <span className="history-item__valor">
                    {formatarCronometro(sessao.duracaoTrabalhadaMs)}
                  </span>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Cartao>
    </div>
  );
}
