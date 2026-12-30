import type { ButtonHTMLAttributes, ComponentProps, ComponentPropsWithRef, ReactNode } from 'react';
import { Link } from '@tanstack/react-router';

type VarianteBotao = 'primario' | 'secundario' | 'perigo' | 'texto';

function classesBotao(variante: VarianteBotao, className?: string | undefined): string {
  return ['orbe-button', `orbe-button--${variante}`, className].filter(Boolean).join(' ');
}

interface BotaoProps extends Omit<ComponentPropsWithRef<'button'>, 'className'> {
  variante?: VarianteBotao | undefined;
  className?: string | undefined;
  children: ReactNode;
}

export function Botao({
  variante = 'primario',
  className,
  children,
  type = 'button',
  ...resto
}: BotaoProps) {
  return (
    <button type={type} className={classesBotao(variante, className)} {...resto}>
      {children}
    </button>
  );
}

type LinkRouterProps = ComponentProps<typeof Link>;

interface BotaoLinkProps extends Omit<LinkRouterProps, 'className'> {
  variante?: VarianteBotao | undefined;
  className?: string | undefined;
  children: ReactNode;
}

export function BotaoLink({
  variante = 'secundario',
  className,
  children,
  ...resto
}: BotaoLinkProps) {
  return (
    <Link className={classesBotao(variante, className)} {...resto}>
      {children}
    </Link>
  );
}

interface BotaoIconeProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  rotulo: string;
  children: ReactNode;
  className?: string | undefined;
}

export function BotaoIcone({
  rotulo,
  children,
  className,
  type = 'button',
  ...resto
}: BotaoIconeProps) {
  return (
    <button
      type={type}
      className={['orbe-icon-button', className].filter(Boolean).join(' ')}
      {...resto}
      aria-label={rotulo}
    >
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
    <div className="orbe-empty">
      <div className="orbe-empty__texto" role="status">
        <p className="orbe-empty__title">Sem registro</p>
        <p className="orbe-empty__text">{descricao}</p>
      </div>
      {acao !== undefined ? <div className="orbe-empty__acao">{acao}</div> : null}
    </div>
  );
}

interface EstadoCarregandoProps {
  texto: string;
  className?: string | undefined;
  children?: ReactNode;
}

export function EstadoCarregando({ texto, className, children }: EstadoCarregandoProps) {
  return (
    <div className={['bloco-carregando', className].filter(Boolean).join(' ')}>
      <p role="status" className="section-hint">
        {texto}
      </p>
      <div className="bloco-carregando__esqueleto" aria-hidden="true">
        {children ?? (
          <>
            <div className="esqueleto esqueleto--linha esqueleto--curta" />
            <div className="esqueleto esqueleto--titulo" />
            <div className="esqueleto esqueleto--linha" />
          </>
        )}
      </div>
    </div>
  );
}

interface BlocoErroProps {
  titulo: string;
  descricao: string;
  aoTentarNovamente: () => void;
  textoBotao?: string | undefined;
  className?: string | undefined;
}

export function BlocoErro({
  titulo,
  descricao,
  aoTentarNovamente,
  textoBotao = 'Tentar novamente',
  className,
}: BlocoErroProps) {
  return (
    <div className={['bloco-erro', className].filter(Boolean).join(' ')}>
      <div className="bloco-erro__mensagem" role="alert">
        <p className="section-title bloco-erro__titulo">
          <IconeAlerta />
          {titulo}
        </p>
        <p className="section-hint">{descricao}</p>
      </div>
      <div className="bloco-erro__acoes">
        <Botao variante="secundario" onClick={aoTentarNovamente}>
          <IconeAtualizar />
          {textoBotao}
        </Botao>
      </div>
    </div>
  );
}

interface AlertaProps {
  children: ReactNode;
  id?: string | undefined;
  className?: string | undefined;
}

export function Alerta({ children, id, className }: AlertaProps) {
  return (
    <p id={id} className={['orbe-alert', className].filter(Boolean).join(' ')} role="alert">
      <IconeAlerta tamanho="sm" />
      <span>{children}</span>
    </p>
  );
}

interface RegiaoVivaProps {
  mensagem: string;
  id?: string | undefined;
  className?: string | undefined;
}

export function RegiaoViva({ mensagem, id, className = 'sr-only' }: RegiaoVivaProps) {
  return (
    <p id={id} className={className} role="status" aria-live="polite" aria-atomic="true">
      {mensagem}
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
  tamanho?: 'sm' | 'md' | undefined;
}

function Icone({ className, children, tamanho = 'md' }: IconeProps & { children: ReactNode }) {
  const lado = tamanho === 'sm' ? 16 : 20;
  return (
    <svg
      className={['orbe-icon', tamanho === 'sm' ? 'orbe-icon--sm' : 'orbe-icon--md', className]
        .filter(Boolean)
        .join(' ')}
      width={lado}
      height={lado}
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

export function IconeHoje({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <circle cx="12" cy="12" r="4" />
      <path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42" />
    </Icone>
  );
}

export function IconeTarefas({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M9 6h11M9 12h11M9 18h11" />
      <path d="M4 6l1 1 2-2M4 12l1 1 2-2M4 18l1 1 2-2" />
    </Icone>
  );
}

export function IconeCheck({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M20 6 9 17l-5-5" />
    </Icone>
  );
}

export function IconeCirculo({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <circle cx="12" cy="12" r="8" />
    </Icone>
  );
}

export function IconePlay({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M8 5v14l11-7z" />
    </Icone>
  );
}

export function IconePausa({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M9 5v14M15 5v14" />
    </Icone>
  );
}

export function IconeEncerrar({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <rect x="6" y="6" width="12" height="12" rx="1" />
    </Icone>
  );
}

export function IconeSair({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
      <path d="M16 17l5-5-5-5M21 12H9" />
    </Icone>
  );
}

export function IconePainel({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <rect x="3" y="4" width="18" height="16" rx="2" />
      <path d="M9 4v16" />
    </Icone>
  );
}

export function IconeOlhoAberto({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z" />
      <circle cx="12" cy="12" r="3" />
    </Icone>
  );
}

export function IconeOlhoFechado({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M9.88 9.88a3 3 0 1 0 4.24 4.24" />
      <path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68" />
      <path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61" />
      <path d="M2 2l20 20" />
    </Icone>
  );
}

export function IconeMais({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M12 5v14M5 12h14" />
    </Icone>
  );
}

export function IconeRelogio({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3 2" />
    </Icone>
  );
}

export function IconeInfo({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 11v6" />
      <circle cx="12" cy="7.5" r="0.5" fill="currentColor" />
    </Icone>
  );
}

export function IconeAlerta({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M12 3 2.5 20h19L12 3Z" />
      <path d="M12 9v5" />
      <circle cx="12" cy="17" r="0.5" fill="currentColor" />
    </Icone>
  );
}

export function IconeLixeira({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M4 7h16" />
      <path d="M9 7V4h6v3" />
      <path d="M6 7l1 13h10l1-13" />
    </Icone>
  );
}

export function IconeLivro({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M4 5a2 2 0 0 1 2-2h13v18H6a2 2 0 0 1-2-2V5Z" />
      <path d="M8 7h7" />
    </Icone>
  );
}

export function IconeX({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M6 6l12 12M18 6 6 18" />
    </Icone>
  );
}

export function IconeAtualizar({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M20 11a8 8 0 1 0-2.3 6.3" />
      <path d="M20 4v7h-7" />
    </Icone>
  );
}

export function IconeSetaCima({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="m18 15-6-6-6 6" />
    </Icone>
  );
}

export function IconeSetaBaixo({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="m6 9 6 6 6-6" />
    </Icone>
  );
}

export function IconeLinkExterno({ className, tamanho }: IconeProps) {
  return (
    <Icone className={className} tamanho={tamanho}>
      <path d="M14 4h6v6" />
      <path d="M20 4 10 14" />
      <path d="M19 13v5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2h5" />
    </Icone>
  );
}
