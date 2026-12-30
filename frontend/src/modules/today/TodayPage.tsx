import { useEffect, useRef, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { criarCompromisso, iniciarFoco, removerCompromisso } from '../../api/cliente';
import type {
  Compromisso,
  CriarCompromissoEntrada,
  ProximaTarefa,
  ProximoCompromisso,
  SessaoAtiva,
  SessaoFoco,
} from '../../api/modelos';
import { chaves, opcoesFocoAtivo, opcoesHoje } from '../../app/consultas';
import { mensagemDeErro } from '../../app/foco/duracao';
import { TempoDaSessao } from '../../app/foco/TempoDaSessao';
import { useTituloPagina } from '../../app/titulo';
import {
  Alerta,
  BlocoErro,
  Botao,
  BotaoLink,
  EstadoCarregando,
  EstadoVazio,
  IconeCirculo,
  IconeInfo,
  IconeMais,
  IconePausa,
  IconePlay,
  IconeRelogio,
  RegiaoViva,
  Selo,
} from '../../design-system/componentes';
import {
  CartaoDescoberta,
  FormularioCompromisso,
  IndicadoresHoje,
  ListaCompromissos,
} from './componentes';
import { formatarDataLocalLonga, formatarHoraInstant } from './formato';

function EsqueletoHoje() {
  return (
    <EstadoCarregando texto="Carregando Hoje…" className="bloco-carregando--hoje">
      <div className="hoje-prioridade">
        <div className="orbe-card">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--titulo" />
          <div className="esqueleto esqueleto--linha" />
        </div>
        <div className="orbe-card">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--titulo" />
          <div className="esqueleto esqueleto--linha" />
        </div>
      </div>
      <div className="indicadores">
        <div className="orbe-card indicador">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--titulo" />
          <div className="esqueleto esqueleto--linha" />
        </div>
        <div className="orbe-card indicador">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--titulo" />
          <div className="esqueleto esqueleto--linha" />
        </div>
        <div className="orbe-card indicador">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--titulo" />
          <div className="esqueleto esqueleto--linha" />
        </div>
      </div>
      <div className="hoje-conteudo">
        <div className="orbe-card">
          <div className="esqueleto esqueleto--bloco" />
        </div>
        <div className="orbe-card">
          <div className="esqueleto esqueleto--bloco" />
        </div>
      </div>
    </EstadoCarregando>
  );
}

interface CartaoProximoCompromissoProps {
  proximo: ProximoCompromisso | null;
  destaque: boolean;
  aoAdicionar: () => void;
}

function CartaoProximoCompromisso({
  proximo,
  destaque,
  aoAdicionar,
}: CartaoProximoCompromissoProps) {
  if (proximo === null) {
    return (
      <section
        className={
          destaque
            ? 'orbe-card compromisso-proximo compromisso-proximo--destaque'
            : 'orbe-card compromisso-proximo'
        }
        aria-labelledby="titulo-proximo-compromisso"
      >
        <h2 id="titulo-proximo-compromisso" className="section-title">
          Próximo compromisso
        </h2>
        <EstadoVazio
          descricao="Nenhum compromisso restante hoje."
          acao={
            <Botao variante={destaque ? 'primario' : 'secundario'} onClick={aoAdicionar}>
              <IconeMais />
              Adicionar compromisso
            </Botao>
          }
        />
      </section>
    );
  }

  const compromisso = proximo.compromisso;
  const intervalo =
    compromisso.fim !== null ? `${compromisso.inicio}–${compromisso.fim}` : compromisso.inicio;
  return (
    <section
      className={
        destaque
          ? 'orbe-card compromisso-proximo compromisso-proximo--destaque'
          : 'orbe-card compromisso-proximo'
      }
      id="cartao-proximo-compromisso"
      aria-labelledby="titulo-proximo-compromisso"
    >
      <div className="cabecalho-cartao">
        <h2 id="titulo-proximo-compromisso" className="section-title">
          Próximo compromisso
        </h2>
        <Selo icone={<IconeRelogio tamanho="sm" />}>
          {proximo.emAndamento ? 'Em andamento' : 'Próximo'}
        </Selo>
      </div>
      <p className="compromisso-proximo__hora">{intervalo}</p>
      <p className="compromisso-proximo__titulo">{compromisso.titulo}</p>
      <p className="compromisso-proximo__quando">
        Hoje{compromisso.fim === null ? ' · Fim não informado' : ''}
      </p>
    </section>
  );
}

interface CartaoFocoAtualProps {
  sessao: SessaoFoco | null;
  carregando: boolean;
  erro: boolean;
  aoTentarNovamente: () => void;
}

function CartaoFocoAtual({ sessao, carregando, erro, aoTentarNovamente }: CartaoFocoAtualProps) {
  return (
    <section className="orbe-card foco-atual" aria-labelledby="titulo-foco-atual">
      <h2 id="titulo-foco-atual" className="section-title">
        Foco em andamento
      </h2>
      {carregando ? (
        <EstadoCarregando texto="Carregando foco…" />
      ) : erro ? (
        <BlocoErro
          className="bloco-erro--compacto"
          titulo="Não foi possível carregar o foco em andamento."
          descricao="Tente novamente para atualizar o foco."
          aoTentarNovamente={aoTentarNovamente}
        />
      ) : sessao === null ? (
        <EstadoVazio
          descricao="Nenhuma sessão ativa ou pausada."
          acao={<BotaoLink to="/tasks">Abrir Tasks</BotaoLink>}
        />
      ) : (
        <>
          <Selo
            icone={
              sessao.status === 'ativa' ? <IconePlay tamanho="sm" /> : <IconePausa tamanho="sm" />
            }
          >
            {sessao.status === 'ativa' ? 'Em foco' : 'Pausada'}
          </Selo>
          <p className="foco-atual__titulo">{sessao.tarefaTitulo}</p>
          <TempoDaSessao sessao={sessao} className="foco-atual__timer" />
          <p className="section-hint">O relógio continua ao trocar de rota.</p>
          <div className="foco-atual__acoes">
            <BotaoLink to="/tasks">Abrir Tasks</BotaoLink>
          </div>
        </>
      )}
    </section>
  );
}

interface CartaoProximaTarefaProps {
  tarefa: ProximaTarefa | null;
  sessaoAtiva: SessaoFoco | null;
  iniciando: boolean;
  aoIniciar: (tarefaId: string) => void;
}

function CartaoProximaTarefa({
  tarefa,
  sessaoAtiva,
  iniciando,
  aoIniciar,
}: CartaoProximaTarefaProps) {
  if (tarefa === null) {
    return (
      <section className="orbe-card tarefa-proxima" aria-labelledby="titulo-proxima-tarefa">
        <h2 id="titulo-proxima-tarefa" className="section-title">
          Próxima tarefa
        </h2>
        <EstadoVazio
          descricao="Nenhuma tarefa aberta."
          acao={<BotaoLink to="/tasks">Abrir Tasks</BotaoLink>}
        />
      </section>
    );
  }

  const mesmoFoco = sessaoAtiva !== null && sessaoAtiva.tarefaId === tarefa.id;
  return (
    <section className="orbe-card tarefa-proxima" aria-labelledby="titulo-proxima-tarefa">
      <div className="cabecalho-cartao">
        <h2 id="titulo-proxima-tarefa" className="section-title">
          Próxima tarefa
        </h2>
        <Selo icone={<IconeCirculo tamanho="sm" />}>Aberta</Selo>
      </div>
      <p className="tarefa-proxima__titulo">{tarefa.titulo}</p>
      {mesmoFoco ? (
        <>
          <p className="section-hint">
            Esta tarefa está em foco agora ({sessaoAtiva.status === 'ativa' ? 'Em foco' : 'Pausada'}
            ).
          </p>
          <div className="acoes-linha">
            <BotaoLink to="/tasks">Abrir Tasks</BotaoLink>
          </div>
        </>
      ) : sessaoAtiva !== null ? (
        <>
          <p className="section-hint">
            Há um foco em andamento. Encerre ou continue em Tasks antes de iniciar outro.
          </p>
          <div className="acoes-linha">
            <BotaoLink to="/tasks">Abrir Tasks</BotaoLink>
          </div>
        </>
      ) : (
        <>
          <div className="acoes-linha">
            <Botao variante="primario" onClick={() => aoIniciar(tarefa.id)} disabled={iniciando}>
              <IconePlay />
              {iniciando ? 'Iniciando…' : 'Iniciar foco'}
            </Botao>
            <BotaoLink to="/tasks">Abrir Tasks</BotaoLink>
          </div>
          <p className="section-hint">Prioridade: tarefa aberta mais antiga.</p>
        </>
      )}
    </section>
  );
}

export function TodayPage() {
  useTituloPagina('Hoje');
  const cliente = useQueryClient();
  const hoje = useQuery(opcoesHoje);
  const foco = useQuery(opcoesFocoAtivo);
  const [anuncio, setAnuncio] = useState('');
  const [erroAcao, setErroAcao] = useState<string | null>(null);
  const [ultimoRemovido, setUltimoRemovido] = useState<Compromisso | null>(null);
  const agendaTituloRef = useRef<HTMLHeadingElement>(null);
  const toastRef = useRef<HTMLDivElement>(null);

  const criar = useMutation({ mutationFn: criarCompromisso });
  const remover = useMutation({
    mutationFn: (compromisso: Compromisso) => removerCompromisso(compromisso.id),
    onSuccess: async (_resultado, compromisso) => {
      setErroAcao(null);
      setUltimoRemovido(compromisso);
      setAnuncio(`Compromisso “${compromisso.titulo}” removido. Desfazer disponível.`);
      await cliente.invalidateQueries({ queryKey: chaves.hoje });
      agendaTituloRef.current?.focus();
    },
    onError: (erro) => {
      setErroAcao(mensagemDeErro(erro));
    },
  });
  const desfazer = useMutation({
    mutationFn: (compromisso: Compromisso) =>
      criarCompromisso({
        titulo: compromisso.titulo,
        inicio: compromisso.inicio,
        fim: compromisso.fim,
      }),
    onSuccess: async (restaurado) => {
      setErroAcao(null);
      setUltimoRemovido(null);
      setAnuncio(`Compromisso “${restaurado.titulo}” restaurado.`);
      await cliente.invalidateQueries({ queryKey: chaves.hoje });
    },
    onError: (erro) => {
      setErroAcao(mensagemDeErro(erro));
    },
  });
  const iniciar = useMutation({
    mutationFn: iniciarFoco,
    onSuccess: async (sessao) => {
      setErroAcao(null);
      cliente.setQueryData<SessaoAtiva>(chaves.focoAtivo, { ativa: true, sessao });
      setAnuncio(`Foco iniciado em “${sessao.tarefaTitulo}”.`);
      await Promise.all([
        cliente.invalidateQueries({ queryKey: chaves.focoAtivo }),
        cliente.invalidateQueries({ queryKey: chaves.hoje }),
      ]);
    },
    onError: (erro) => {
      setErroAcao(mensagemDeErro(erro));
    },
  });

  useEffect(() => {
    if (ultimoRemovido === null) return undefined;
    const id = window.setTimeout(() => {
      const focoNoToast = toastRef.current?.contains(document.activeElement) ?? false;
      setUltimoRemovido(null);
      if (focoNoToast) {
        window.setTimeout(() => agendaTituloRef.current?.focus(), 0);
      }
    }, 8_000);
    return () => window.clearTimeout(id);
  }, [ultimoRemovido]);

  const dados = hoje.data;
  const sessaoAtiva = foco.data?.ativa === true ? foco.data.sessao : null;

  async function aoCriar(entrada: CriarCompromissoEntrada) {
    await criar.mutateAsync(entrada);
    await cliente.invalidateQueries({ queryKey: chaves.hoje });
  }

  function focarFormularioCompromisso() {
    const campo = document.getElementById('compromisso-titulo');
    if (campo instanceof HTMLInputElement) {
      campo.scrollIntoView({ block: 'center' });
      campo.focus();
    }
  }

  function aoDesfazerRemocao() {
    if (ultimoRemovido !== null) {
      desfazer.mutate(ultimoRemovido);
    }
  }

  return (
    <div className="page" data-orbe="global" data-density="contemplative">
      <header className="page__header">
        {dados !== undefined ? (
          <p className="eyebrow">{formatarDataLocalLonga(dados.dia)}</p>
        ) : hoje.isPending ? (
          <div className="esqueleto esqueleto--data" aria-hidden="true" />
        ) : (
          <p className="eyebrow">Hoje</p>
        )}
        <h1 className="page-title" tabIndex={-1}>
          Hoje
        </h1>
        <p className="page__subtitle">O que merece sua atenção hoje.</p>
      </header>

      <RegiaoViva mensagem={anuncio} />

      {erroAcao !== null ? <Alerta>{erroAcao}</Alerta> : null}

      {hoje.isError ? (
        <BlocoErro
          titulo="Não foi possível atualizar Hoje."
          descricao={
            dados !== undefined
              ? `Última leitura às ${formatarHoraInstant(dados.geradoEm)}; os dados podem estar desatualizados. Se houver foco em andamento, o relógio continua no chip lateral.`
              : 'Verifique a conexão e tente novamente.'
          }
          aoTentarNovamente={() => void hoje.refetch()}
        />
      ) : null}

      {hoje.isPending && dados === undefined ? <EsqueletoHoje /> : null}

      {dados !== undefined ? (
        <>
          {dados.descoberta !== null ? (
            <CartaoDescoberta descoberta={dados.descoberta} />
          ) : (
            <p className="nota-prioridade">
              <IconeInfo />
              <span>
                Ainda não há histórico comparável suficiente para uma descoberta contextual (pelo
                menos 4 dias com registro em cada uma das duas semanas comparadas). Por isso, o
                próximo compromisso está em destaque.
              </span>
            </p>
          )}

          <div className="hoje-prioridade">
            <CartaoProximoCompromisso
              proximo={dados.proximoCompromisso}
              destaque={dados.descoberta === null}
              aoAdicionar={focarFormularioCompromisso}
            />
            <CartaoFocoAtual
              sessao={sessaoAtiva}
              carregando={foco.isPending}
              erro={foco.isError}
              aoTentarNovamente={() => void foco.refetch()}
            />
          </div>

          <IndicadoresHoje indicadores={dados.indicadores} compromissos={dados.compromissos} />

          <div className="hoje-conteudo">
            <section className="orbe-card" aria-labelledby="titulo-agenda">
              <div className="cabecalho-cartao">
                <h2
                  id="titulo-agenda"
                  ref={agendaTituloRef}
                  tabIndex={-1}
                  className="section-title"
                >
                  Agenda de hoje
                </h2>
                <span className="cabecalho-cartao__contagem">
                  {dados.compromissos.length}{' '}
                  {dados.compromissos.length === 1 ? 'compromisso' : 'compromissos'}
                </span>
              </div>
              {ultimoRemovido !== null ? (
                <div className="today-toast" ref={toastRef}>
                  <span className="today-toast__texto">
                    Compromisso “{ultimoRemovido.titulo}” removido.
                  </span>
                  <Botao
                    variante="secundario"
                    onClick={aoDesfazerRemocao}
                    disabled={desfazer.isPending}
                  >
                    {desfazer.isPending ? 'Restaurando…' : 'Desfazer'}
                  </Botao>
                </div>
              ) : null}
              <ListaCompromissos
                compromissos={dados.compromissos}
                aoRemover={(compromisso) => remover.mutate(compromisso)}
                remocaoPendente={remover.isPending}
              />
              <FormularioCompromisso aoCriar={aoCriar} aoAnunciar={setAnuncio} />
            </section>

            <CartaoProximaTarefa
              tarefa={dados.proximaTarefa}
              sessaoAtiva={sessaoAtiva}
              iniciando={iniciar.isPending}
              aoIniciar={(tarefaId) => iniciar.mutate(tarefaId)}
            />
          </div>
        </>
      ) : null}
    </div>
  );
}
