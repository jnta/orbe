import { useQuery } from '@tanstack/react-query';
import { Navigate, Outlet, useRouterState } from '@tanstack/react-router';
import { BlocoErro, EstadoCarregando, MarcaOrbe } from '../design-system/componentes';
import { AppShell } from './AppShell';
import { opcoesSessao } from './consultas';

export function GuardaDeSessao() {
  const sessao = useQuery(opcoesSessao);
  const caminho = useRouterState({ select: (estado) => estado.location.pathname });

  if (sessao.isPending) {
    return (
      <div className="tela-simples" data-orbe="global" data-density="operational">
        <div className="tela-simples__box">
          <MarcaOrbe />
          <EstadoCarregando texto="Carregando sessão…" className="tela-simples__carregando" />
        </div>
      </div>
    );
  }

  if (sessao.isError || sessao.data === undefined) {
    return (
      <div className="tela-simples" data-orbe="global" data-density="operational">
        <div className="tela-simples__box">
          <MarcaOrbe />
          <BlocoErro
            titulo="Não foi possível verificar a sessão."
            descricao="Verifique a conexão e tente novamente."
            aoTentarNovamente={() => void sessao.refetch()}
          />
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
