import { BotaoLink } from '../design-system/componentes';
import { useTituloPagina } from './titulo';

export function PaginaNaoEncontrada() {
  useTituloPagina('Página não encontrada');
  return (
    <div className="page" data-orbe="global" data-density="operational">
      <header className="page__header">
        <p className="eyebrow">Orbe</p>
        <h1 className="page-title" tabIndex={-1}>
          Página não encontrada
        </h1>
        <p className="page__subtitle">
          O endereço acessado não existe ou ainda não está disponível.
        </p>
      </header>
      <div className="acoes-linha">
        <BotaoLink to="/">Ir para Hoje</BotaoLink>
      </div>
    </div>
  );
}
