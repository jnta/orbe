import { keepPreviousData, queryOptions } from '@tanstack/react-query';
import {
  listarHistorico,
  listarTarefas,
  obterHoje,
  obterSessaoAtiva,
  obterSessaoUsuario,
} from '../api/cliente';

export const chaves = {
  sessao: ['sessao'] as const,
  tarefas: ['tarefas'] as const,
  focoAtivo: ['foco', 'ativa'] as const,
  focoHistorico: ['foco', 'historico'] as const,
  hoje: ['hoje'] as const,
};

export const opcoesSessao = queryOptions({
  queryKey: chaves.sessao,
  queryFn: obterSessaoUsuario,
  retry: false,
  staleTime: 30_000,
});

export const opcoesTarefas = queryOptions({
  queryKey: chaves.tarefas,
  queryFn: listarTarefas,
  retry: false,
});

export const opcoesFocoAtivo = queryOptions({
  queryKey: chaves.focoAtivo,
  queryFn: obterSessaoAtiva,
  retry: false,
});

export const opcoesHistorico = queryOptions({
  queryKey: chaves.focoHistorico,
  queryFn: listarHistorico,
  retry: false,
});

export const opcoesHoje = queryOptions({
  queryKey: chaves.hoje,
  queryFn: obterHoje,
  retry: false,
  placeholderData: keepPreviousData,
});
