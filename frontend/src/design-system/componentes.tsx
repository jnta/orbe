import type { ButtonHTMLAttributes, ReactNode } from 'react';

type Variante = 'primario' | 'secundario' | 'perigo';

interface BotaoProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variante?: Variante | undefined;
  children: ReactNode;
}

export function Botao({
  variante = 'primario',
  className,
  children,
  type = 'button',
  ...resto
}: BotaoProps) {
  const classes = ['orbe-button', `orbe-button--${variante}`, className].filter(Boolean).join(' ');
  return (
    <button type={type} className={classes} {...resto}>
      {children}
    </button>
  );
}

interface CartaoProps {
  children: ReactNode;
  className?: string | undefined;
}

export function Cartao({ children, className }: CartaoProps) {
  return (
    <section className={['orbe-card', className].filter(Boolean).join(' ')}>{children}</section>
  );
}

interface SeloProps {
  icone: ReactNode;
  children: ReactNode;
}

export function Selo({ icone, children }: SeloProps) {
  return (
    <span className="orbe-badge">
      {icone}
      <span>{children}</span>
    </span>
  );
}

interface EstadoVazioProps {
  descricao: string;
  acao?: ReactNode | undefined;
}

export function EstadoVazio({ descricao, acao }: EstadoVazioProps) {
  return (
    <div className="orbe-empty" role="status">
      <p className="orbe-empty__title">Sem registro</p>
      <p className="orbe-empty__text">{descricao}</p>
      {acao !== undefined ? <div className="orbe-empty__acao">{acao}</div> : null}
    </div>
  );
}

interface AlertaProps {
  children: ReactNode;
  id?: string | undefined;
}

export function Alerta({ children, id }: AlertaProps) {
  return (
    <p id={id} className="orbe-alert" role="alert">
      {children}
    </p>
  );
}

interface MarcaOrbeProps {
  grande?: boolean | undefined;
}

export function MarcaOrbe({ grande = false }: MarcaOrbeProps) {
  return (
    <span className={grande ? 'orbe-brand orbe-brand--grande' : 'orbe-brand'}>
      <img
        src="/brand/simbolo-claro.svg"
        alt=""
        aria-hidden="true"
        width={grande ? 40 : 28}
        height={grande ? 40 : 28}
      />
      <span className="orbe-brand__name">Orbe</span>
    </span>
  );
}

interface IconeProps {
  className?: string | undefined;
}

function Icone({ className, children }: IconeProps & { children: ReactNode }) {
  return (
    <svg
      className={className}
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {children}
    </svg>
  );
}

export function IconeHoje({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <circle cx="12" cy="12" r="4" />
      <path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42" />
    </Icone>
  );
}

export function IconeTarefas({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M9 6h11M9 12h11M9 18h11" />
      <path d="M4 6l1 1 2-2M4 12l1 1 2-2M4 18l1 1 2-2" />
    </Icone>
  );
}

export function IconeCheck({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M20 6 9 17l-5-5" />
    </Icone>
  );
}

export function IconeCirculo({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <circle cx="12" cy="12" r="8" />
    </Icone>
  );
}

export function IconePlay({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M8 5v14l11-7z" />
    </Icone>
  );
}

export function IconePausa({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M9 5v14M15 5v14" />
    </Icone>
  );
}

export function IconeEncerrar({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <rect x="6" y="6" width="12" height="12" rx="1" />
    </Icone>
  );
}

export function IconeSair({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
      <path d="M16 17l5-5-5-5M21 12H9" />
    </Icone>
  );
}

export function IconePainel({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <rect x="3" y="4" width="18" height="16" rx="2" />
      <path d="M9 4v16" />
    </Icone>
  );
}

export function IconeOlhoAberto({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z" />
      <circle cx="12" cy="12" r="3" />
    </Icone>
  );
}

export function IconeOlhoFechado({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M9.88 9.88a3 3 0 1 0 4.24 4.24" />
      <path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68" />
      <path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61" />
      <path d="M2 2l20 20" />
    </Icone>
  );
}

export function IconeMais({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M12 5v14M5 12h14" />
    </Icone>
  );
}

export function IconeRelogio({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3 2" />
    </Icone>
  );
}

export function IconeInfo({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 11v6" />
      <circle cx="12" cy="7.5" r="0.5" fill="currentColor" />
    </Icone>
  );
}

export function IconeAlerta({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M12 3 2.5 20h19L12 3Z" />
      <path d="M12 9v5" />
      <circle cx="12" cy="17" r="0.5" fill="currentColor" />
    </Icone>
  );
}

export function IconeLixeira({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M4 7h16" />
      <path d="M9 7V4h6v3" />
      <path d="M6 7l1 13h10l1-13" />
    </Icone>
  );
}

export function IconeLivro({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M4 5a2 2 0 0 1 2-2h13v18H6a2 2 0 0 1-2-2V5Z" />
      <path d="M8 7h7" />
    </Icone>
  );
}

export function IconeX({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M6 6l12 12M18 6 6 18" />
    </Icone>
  );
}

export function IconeAtualizar({ className }: IconeProps) {
  return (
    <Icone className={className}>
      <path d="M20 11a8 8 0 1 0-2.3 6.3" />
      <path d="M20 4v7h-7" />
    </Icone>
  );
}
