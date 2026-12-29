import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';
import { ErroDaApi } from '../api/cliente';
import type { SessaoUsuario } from '../api/modelos';
import { chaves } from './consultas';

function tratarErroGlobal(erro: unknown): void {
  if (erro instanceof ErroDaApi && erro.status === 401) {
    queryClient.setQueryData<SessaoUsuario>(chaves.sessao, {
      autenticado: false,
      usuario: null,
    });
  }
}

export const queryClient = new QueryClient({
  queryCache: new QueryCache({ onError: tratarErroGlobal }),
  mutationCache: new MutationCache({ onError: tratarErroGlobal }),
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      staleTime: 5_000,
    },
  },
});
