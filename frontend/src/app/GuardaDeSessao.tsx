import { useQuery } from '@tanstack/react-query';
import { Navigate, Outlet, useRouterState } from '@tanstack/react-router';
import { Alerta, Botao, MarcaOrbe } from '../design-system/componentes';
import { AppShell } from './AppShell';
import { opcoesSessao } from './consultas';

export function GuardaDeSessao() {
  const sessao = useQuery(opcoesSessao);
  const caminho = useRouterState({ select: (estado) => estado.location.pathname });

  if (sessao.isPending) {
    return (
      <div className="tela-simples" data-orbe="global">
        <div className="tela-simples__box">
          <MarcaOrbe />
          <p role="status">Carregando sessão…</p>
        </div>
      </div>
    );
  }

  if (sessao.isError || sessao.data === undefined) {
    return (
      <div className="tela-simples" data-orbe="global">
        <div className="tela-simples__box">
          <MarcaOrbe />
          <Alerta>Não foi possível verificar a sessão.</Alerta>
          <Botao variante="secundario" onClick={() => void sessao.refetch()}>
            Tentar novamente
          </Botao>
        </div>
      </div>
    );
  }

  if (!sessao.data.autenticado) {
    return caminho === '/login' ? <Outlet /> : <Navigate to="/login" replace />;
  }

  if (caminho === '/login') {
    return <Navigate to="/" replace />;
  }

  return (
    <AppShell usuario={sessao.data.usuario}>
      <Outlet />
    </AppShell>
  );
}
