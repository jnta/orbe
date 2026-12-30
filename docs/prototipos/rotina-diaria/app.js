(function () {
  'use strict';

  /* ------------------------------------------------------------------ *
   * Constantes e utilitários
   * ------------------------------------------------------------------ */

  const HOJE_ISO = '2026-12-29';
  const AGORA_MIN = 10 * 60 + 40; // 10:40, horário fixo do cenário fictício

  const ICONES = {
    plus: '<path d="M12 5v14M5 12h14"/>',
    x: '<path d="M6 6l12 12M18 6L6 18"/>',
    check: '<path d="M20 6 9 17l-5-5"/>',
    alerta:
      '<path d="M12 3 2.5 20h19L12 3Z"/><path d="M12 9v5"/><circle cx="12" cy="17" r=".5" fill="currentColor"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6"/><circle cx="12" cy="7.5" r=".5" fill="currentColor"/>',
    play: '<path d="M8 5v14l11-7z"/>',
    pause: '<path d="M9 5v14M15 5v14"/>',
    stop: '<rect x="6" y="6" width="12" height="12" rx="1"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    external:
      '<path d="M14 4h6v6"/><path d="M20 4 10 14"/><path d="M18 13v6a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h6"/>',
    trash:
      '<path d="M4 7h16"/><path d="M9 7V4h6v3"/><path d="M6 7l1 13h10l1-13"/>',
    up: '<path d="m6 14 6-6 6 6"/>',
    down: '<path d="m6 10 6 6 6-6"/>',
    calendar:
      '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 11h18"/>',
    book: '<path d="M4 5a2 2 0 0 1 2-2h13v18H6a2 2 0 0 1-2-2V5Z"/><path d="M8 7h7"/>',
    undo: '<path d="M9 14 4 9l5-5"/><path d="M4 9h11a5 5 0 0 1 0 10h-3"/>',
    refresh:
      '<path d="M20 11a8 8 0 1 0-2.3 6.3"/><path d="M20 4v7h-7"/>',
    sair: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5M21 12H9"/>',
    hoje: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42"/>',
    tarefas:
      '<path d="M9 6h11M9 12h11M9 18h11"/><path d="M4 6l1 1 2-2M4 12l1 1 2-2M4 18l1 1 2-2"/>',
    estudos:
      '<path d="M12 6c-2-1.5-4.5-2-8-2v14c3.5 0 6 .5 8 2 2-1.5 4.5-2 8-2V4c-3.5 0-6 .5-8 2Z"/><path d="M12 6v14"/>',
    circle: '<circle cx="12" cy="12" r="8"/>',
  };

  function icone(nome, extra) {
    const classe = extra ? ` class="${extra}"` : '';
    return `<svg${classe} width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">${ICONES[nome] || ''}</svg>`;
  }

  function esc(valor) {
    return String(valor == null ? '' : valor).replace(/[&<>"']/g, (c) => {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  let sequenciaId = 100;
  function novoId(prefixo) {
    sequenciaId += 1;
    return `${prefixo}${sequenciaId}`;
  }

  function paraMinutos(hhmm) {
    if (!hhmm || !/^\d{2}:\d{2}$/.test(hhmm)) return 0;
    const [h, m] = hhmm.split(':').map(Number);
    return h * 60 + m;
  }

  function formatarMinutos(min) {
    if (min == null || Number.isNaN(Number(min))) return 'Sem registro';
    const total = Math.max(0, Math.round(Number(min)));
    const h = Math.floor(total / 60);
    const m = total % 60;
    if (h === 0) return `${m} min`;
    if (m === 0) return `${h} h`;
    return `${h} h ${m} min`;
  }

  function formatarDuracaoCurta(min) {
    const total = Math.max(0, Math.round(min));
    const h = Math.floor(total / 60);
    const m = total % 60;
    if (h === 0) return `${m}min`;
    if (m === 0) return `${h}h`;
    return `${h}h ${m}min`;
  }

  function formatarCronometro(ms) {
    const totalSegundos = Math.max(0, Math.floor(ms / 1000));
    const horas = Math.floor(totalSegundos / 3600);
    const minutos = Math.floor((totalSegundos % 3600) / 60);
    const segundos = totalSegundos % 60;
    return [horas, minutos, segundos].map((parte) => String(parte).padStart(2, '0')).join(':');
  }

  function formatarDataBR(iso) {
    if (!iso) return '';
    const [ano, mes, dia] = String(iso).split('-');
    if (!ano || !mes || !dia) return iso;
    return `${dia}/${mes}/${ano}`;
  }

  function formatarDiaCurto(iso) {
    if (!iso) return '';
    const [, mes, dia] = String(iso).split('-');
    if (!mes || !dia) return iso;
    return `${dia}/${mes}`;
  }

  function diasAte(iso) {
    const alvo = new Date(`${iso}T00:00:00`);
    const base = new Date(`${HOJE_ISO}T00:00:00`);
    return Math.round((alvo.getTime() - base.getTime()) / 86400000);
  }

  function somarDias(iso, quantidade) {
    const data = new Date(`${iso}T00:00:00`);
    data.setDate(data.getDate() + quantidade);
    const ano = data.getFullYear();
    const mes = String(data.getMonth() + 1).padStart(2, '0');
    const dia = String(data.getDate()).padStart(2, '0');
    return `${ano}-${mes}-${dia}`;
  }

  function descreverRevisao(iso) {
    if (!iso) return 'Sem registro';
    const dias = diasAte(iso);
    if (dias === 0) return `${formatarDataBR(iso)} · hoje`;
    if (dias === 1) return `${formatarDataBR(iso)} · amanhã`;
    if (dias > 1) return `${formatarDataBR(iso)} · em ${dias} dias`;
    if (dias === -1) return `${formatarDataBR(iso)} · atrasada (1 dia)`;
    return `${formatarDataBR(iso)} · atrasada (${Math.abs(dias)} dias)`;
  }

  function hostname(url) {
    try {
      return new URL(url).hostname.replace(/^www\./, '');
    } catch {
      return url;
    }
  }

  function focar(seletor, raiz) {
    const contexto = raiz || document;
    const el = contexto.querySelector(seletor);
    if (el) {
      el.focus();
      return el;
    }
    return null;
  }

  function anunciar(texto) {
    const regiao = document.getElementById('anuncio');
    if (!regiao) return;
    regiao.textContent = '';
    window.setTimeout(() => {
      regiao.textContent = texto;
    }, 40);
  }

  let toastTimer = null;
  let acaoDesfazer = null;

  function mostrarToast(mensagem, opcoes) {
    const cfg = opcoes || {};
    const el = document.getElementById('toast');
    if (!el) return;
    if (!cfg.acao) acaoDesfazer = null;
    const botao = cfg.acao
      ? `<button type="button" class="orbe-button orbe-button--secundario" data-action="desfazer">${esc(cfg.acao)}</button>`
      : '';
    el.innerHTML = `<span>${icone(cfg.icone || 'info')}<span>${esc(mensagem)}</span></span>${botao}`;
    el.style.display = 'flex';
    if (toastTimer) window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      el.innerHTML = '';
      el.style.display = 'none';
      acaoDesfazer = null;
    }, cfg.acao ? 8000 : 4500);
    anunciar(mensagem);
  }

  function esconderToast() {
    const el = document.getElementById('toast');
    if (!el) return;
    el.innerHTML = '';
    el.style.display = 'none';
    if (toastTimer) window.clearTimeout(toastTimer);
    toastTimer = null;
    acaoDesfazer = null;
  }

  /* ------------------------------------------------------------------ *
   * Estado e dados fictícios
   * ------------------------------------------------------------------ */

  function estudo(id, titulo, estimativaMin, refLabel, refUrl, sessoes, proximaRevisao, status) {
    return {
      id,
      titulo,
      estimativaMin,
      refLabel,
      refUrl,
      sessoes: sessoes || [],
      proximaRevisao: proximaRevisao || null,
      status: status || 'na-fila',
    };
  }

  function tarefa(id, titulo, status, criadaEm, concluidaHoje) {
    return { id, titulo, status, criadaEm: criadaEm || 'hoje', concluidaHoje: Boolean(concluidaHoje) };
  }

  function dadosCenario(cenario) {
    if (cenario === 'zerado') {
      return {
        compromissos: [],
        tarefas: [],
        estudos: [],
        indicadores: { focoMin: 0 },
        descoberta: null,
        foco: null,
      };
    }

    if (cenario === 'sem-historico') {
      return {
        compromissos: [{ id: 'c1', titulo: 'Consulta de rotina', inicio: '14:00', fim: '15:30' }],
        tarefas: [
          tarefa('t1', 'Organizar notas do capítulo 4', 'aberta', 'hoje'),
          tarefa('t2', 'Enviar relatório semanal', 'concluida', 'hoje', true),
        ],
        estudos: [
          estudo('e1', 'Estatística — distribuições', 40, null, null, [], null, 'na-fila'),
          estudo('e2', 'Arquitetura — capítulo 4', null, null, 'https://example.com/arquitetura', [], null, 'na-fila'),
        ],
        indicadores: { focoMin: 35 },
        descoberta: null,
        foco: null,
      };
    }

    if (cenario === 'indicadores-indisponiveis') {
      return {
        compromissos: [{ id: 'c1', titulo: 'Consulta de rotina', inicio: '14:00', fim: '15:30' }],
        tarefas: [
          tarefa('t1', 'Organizar notas do capítulo 4', 'aberta', 'hoje'),
          tarefa('t2', 'Enviar relatório semanal', 'concluida', 'hoje', true),
        ],
        estudos: [
          estudo('e1', 'Estatística — distribuições', 40, null, null, [], null, 'na-fila'),
          estudo('e2', 'Arquitetura — capítulo 4', null, null, 'https://example.com/arquitetura', [], null, 'na-fila'),
        ],
        indicadores: { focoMin: null, reservadoIndisponivel: true },
        descoberta: null,
        foco: null,
      };
    }

    const base = {
      compromissos: [
        { id: 'c1', titulo: 'Reunião de alinhamento', inicio: '09:00', fim: '10:00' },
        { id: 'c2', titulo: 'Consulta de rotina', inicio: '14:00', fim: '15:30' },
      ],
      tarefas: [
        tarefa('t1', 'Revisar exercícios de estatística', 'aberta', 'ontem'),
        tarefa('t2', 'Preparar apresentação do projeto', 'aberta', 'hoje'),
        tarefa('t3', 'Enviar relatório semanal', 'concluida', 'hoje', true),
        tarefa('t4', 'Organizar notas da reunião', 'concluida', 'hoje', true),
      ],
      estudos: [
        estudo(
          'e1',
          'Estatística — distribuições',
          40,
          'Material da disciplina',
          'https://example.com/estatistica',
          [
            { data: '2026-12-27', min: 20 },
            { data: '2026-12-28', min: 20 },
          ],
          '2026-12-31',
          'na-fila',
        ),
        estudo(
          'e2',
          'Arquitetura — capítulo 4',
          45,
          'Livro · cap. 4',
          'https://example.com/arquitetura',
          [{ data: '2026-12-26', min: 30 }],
          null,
          'na-fila',
        ),
        estudo('e3', 'Inglês — vocabulário do dia', null, null, null, [], null, 'na-fila'),
      ],
      indicadores: { focoMin: 80 },
      descoberta: {
        titulo:
          'O foco registrado nesta semana somou 12 h 40 min, contra 10 h 40 min na semana anterior.',
        periodo: '22–28 dez',
        comparacao: '15–21 dez',
        comparacaoTotal: '10 h 40 min',
        totalPeriodo: '12 h 40 min',
        registros: [
          { data: '22/12', valor: '2 h 10 min' },
          { data: '23/12', valor: '2 h 40 min' },
          { data: '24/12', valor: '2 h 30 min' },
          { data: '26/12', valor: '1 h 50 min' },
          { data: '27/12', valor: '2 h 00 min' },
          { data: '28/12', valor: '1 h 30 min' },
        ],
        nota: 'Os dados mostram associação nos registros; não indicam causa.',
      },
      foco: {
        contexto: 'tarefa',
        titulo: 'Escrever resumo do capítulo 3',
        status: 'ativo',
        baseMs: 12 * 60000 + 40 * 1000,
        startedAt: performance.now(),
      },
    };

    if (cenario === 'carregando' || cenario === 'erro') {
      if (cenario === 'erro') {
        base.foco = null;
      }
    }
    if (cenario === 'erro') {
      base.foco = null;
    }
    return base;
  }

  const state = {
    view: 'hoje',
    cenario: 'com-dados',
    foco: null,
    compromissos: [],
    tarefas: [],
    estudos: [],
    indicadores: { focoMin: 0 },
    descoberta: null,
    descobertaAberta: false,
    sessoesAbertas: new Set(),
    removerEstudoId: null,
    focoDialogo: null,
    sessaoDialogo: null,
    sessaoTimer: null,
    captura: {
      aberta: false,
      texto: '',
      etapa: 'escrever',
      itens: [],
      resultado: null,
      erro: null,
      erroValidacao: null,
      confirmarDescarte: false,
      timer: null,
      origem: null,
    },
  };

  function aplicarCenario(cenario) {
    state.cenario = cenario;
    const dados = dadosCenario(cenario);
    state.compromissos = dados.compromissos;
    state.tarefas = dados.tarefas;
    state.estudos = dados.estudos;
    state.indicadores = dados.indicadores;
    state.descoberta = dados.descoberta;
    state.foco = dados.foco;
    state.descobertaAberta = false;
    state.sessoesAbertas = new Set();
    state.removerEstudoId = null;
    state.focoDialogo = null;
    state.sessaoDialogo = null;
    const select = document.getElementById('cenario-select');
    if (select) select.value = cenario;
    renderShell();
    renderView();
  }

  /* ------------------------------------------------------------------ *
   * Foco / relógio
   * ------------------------------------------------------------------ */

  function focoTempoMs() {
    const f = state.foco;
    if (!f) return 0;
    if (f.status === 'ativo') {
      return f.baseMs + Math.max(0, performance.now() - f.startedAt);
    }
    return f.baseMs;
  }

  function atualizarRelogios() {
    if (!state.foco) return;
    const texto = formatarCronometro(focoTempoMs());
    document.querySelectorAll('[data-timer-foco]').forEach((el) => {
      el.textContent = texto;
    });
    if (state.sessaoDialogo) {
      document.querySelectorAll('[data-duracao-sessao]').forEach((el) => {
        el.textContent = formatarCronometro(state.sessaoDialogo.duracaoMs);
      });
    }
  }

  function pausarOuRetomarFoco() {
    const f = state.foco;
    if (!f) return;
    if (f.status === 'ativo') {
      f.baseMs = focoTempoMs();
      f.status = 'pausada';
      anunciar('Foco pausado.');
    } else {
      f.startedAt = performance.now();
      f.status = 'ativo';
      anunciar('Foco retomado.');
    }
    renderShell();
    renderView();
    focar('#btn-pausar-foco');
  }

  function encerrarFocoTarefa() {
    if (!state.foco || state.foco.contexto !== 'tarefa') return;
    state.foco = null;
    renderShell();
    renderView();
    mostrarToast('Foco encerrado. A tarefa continua aberta.', { icone: 'check' });
    focar('#conteudo h1');
  }

  /* ------------------------------------------------------------------ *
   * Shell
   * ------------------------------------------------------------------ */

  function contarPendentesCaptura() {
    return state.captura.itens.filter((item) => {
      const chave = statusItemCaptura(item).chave;
      return chave !== 'pronto';
    }).length;
  }

  function badgeCaptura() {
    const pendentes = contarPendentesCaptura();
    if (pendentes > 0) return `${pendentes} ${pendentes === 1 ? 'pendente' : 'pendentes'}`;
    if (state.captura.texto.trim() || state.captura.itens.length > 0) return 'Rascunho';
    return '';
  }

  function renderFocusChip() {
    const f = state.foco;
    if (!f) {
      return `<div class="focus-chip focus-chip--vazio" role="status">${icone('circle')} <span>Sem foco em andamento</span></div>`;
    }
    const ativo = f.status === 'ativo';
    const rotulo = ativo ? 'Em foco' : 'Pausada';
    const contexto = f.contexto === 'estudo' ? 'Estudo' : 'Tarefa';
    const destino = f.contexto === 'estudo' ? 'estudos' : 'tasks';
    return `<button type="button" class="focus-chip focus-chip--ativo" data-action="ir-foco" data-view="${destino}">
      <span class="focus-chip__estado">${icone(ativo ? 'play' : 'pause')} ${rotulo} · ${contexto}</span>
      <span class="focus-chip__tarefa">${esc(f.titulo)}</span>
      <span class="focus-chip__tempo" data-timer-foco>${formatarCronometro(focoTempoMs())}</span>
      <span class="sr-only">Abrir ${destino === 'estudos' ? 'Estudos' : 'Tasks'}</span>
    </button>`;
  }

  function renderShell() {
    const app = document.getElementById('app');
    const aside = document.getElementById('aside');
    if (!app || !aside) return;
    app.dataset.orbe = state.view === 'estudos' ? 'learn' : 'global';
    const badge = badgeCaptura();
    const navItem = (view, rotulo, nomeIcone) => {
      const ativo = state.view === view;
      return `<button type="button" class="shell__link${ativo ? ' shell__link--ativo' : ''}" data-action="ir" data-view="${view}"${ativo ? ' aria-current="page"' : ''}>${icone(nomeIcone)}<span>${rotulo}</span></button>`;
    };
    aside.innerHTML = `
      <div class="shell__topo">
        <button type="button" class="shell__marca" data-action="ir" data-view="hoje">
          <img src="../../design-system/brand/simbolo-claro.svg" width="28" height="28" alt="" aria-hidden="true" />
          <span>Orbe</span>
          <span class="sr-only">— ir para Hoje</span>
        </button>
      </div>
      <button type="button" class="orbe-button orbe-button--primario shell__captura" id="btn-capturar" data-action="abrir-captura" title="Atalho: C (fora de campos de texto)" aria-keyshortcuts="C">
        ${icone('plus')}
        <span>Capturar</span>
        ${badge ? `<span class="captura-badge">${esc(badge)}</span><span class="sr-only">Atalho C</span>` : '<kbd class="kbd">C</kbd>'}
      </button>
      <nav class="shell__nav" aria-label="Navegação principal">
        ${navItem('hoje', 'Hoje', 'hoje')}
        ${navItem('estudos', 'Estudos', 'estudos')}
        ${navItem('tasks', 'Tasks', 'tarefas')}
      </nav>
      ${renderFocusChip()}
      <div class="shell__rodape">
        <span class="shell__usuario">jnta</span>
        <button type="button" class="orbe-button orbe-button--secundario" data-action="sair">${icone('sair')} Sair</button>
      </div>
    `;
  }

  /* ------------------------------------------------------------------ *
   * Hoje
   * ------------------------------------------------------------------ */

  function proximoCompromisso() {
    const ordenados = [...state.compromissos].sort((a, b) => a.inicio.localeCompare(b.inicio));
    const emAndamento = ordenados.find(
      (c) => c.fim && paraMinutos(c.inicio) <= AGORA_MIN && AGORA_MIN < paraMinutos(c.fim),
    );
    if (emAndamento) return { compromisso: emAndamento, estado: 'Em andamento' };
    const futuro = ordenados.find((c) => paraMinutos(c.inicio) >= AGORA_MIN);
    if (!futuro) return null;
    const diff = paraMinutos(futuro.inicio) - AGORA_MIN;
    if (diff === 0) return { compromisso: futuro, estado: 'Começa agora' };
    return { compromisso: futuro, estado: `Começa em ${formatarDuracaoCurta(diff)}` };
  }

  function resumoReservado() {
    let total = 0;
    let comDuracao = 0;
    let semDuracao = 0;
    state.compromissos.forEach((c) => {
      if (c.fim) {
        total += Math.max(0, paraMinutos(c.fim) - paraMinutos(c.inicio));
        comDuracao += 1;
      } else {
        semDuracao += 1;
      }
    });
    return { total, comDuracao, semDuracao };
  }

  function renderSinal() {
    const d = state.descoberta;
    if (!d) return '';
    const aberto = state.descobertaAberta;
    return `
      <section class="orbe-card sinal-card" aria-labelledby="sinal-titulo">
        <div class="sinal-card__topo">
          <span class="sinal-card__marca"><img src="../../design-system/brand/sinal.svg" alt="" aria-hidden="true" /> Orbe · Sinal</span>
        </div>
        <h2 id="sinal-titulo" class="sinal-card__titulo">${esc(d.titulo)}</h2>
        <p class="sinal-card__meta">Período: ${esc(d.periodo)} · Comparação: ${esc(d.comparacao)} (${esc(d.comparacaoTotal)}) · Total: ${esc(d.totalPeriodo)}</p>
        <p class="sinal-card__nota">${esc(d.nota)}</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="alternar-descoberta" aria-expanded="${aberto}" aria-controls="registros-descoberta">
            ${icone(aberto ? 'x' : 'book')} ${aberto ? 'Fechar registros' : 'Abrir registros'}
          </button>
        </div>
        ${
          aberto
            ? `<div class="registros" id="registros-descoberta">
                <table class="tabela">
                  <caption>Registros de origem · ${esc(d.periodo)}</caption>
                  <thead><tr><th scope="col">Dia</th><th scope="col">Tempo de foco</th></tr></thead>
                  <tbody>${d.registros.map((r) => `<tr><th scope="row">${esc(r.data)}</th><td>${esc(r.valor)}</td></tr>`).join('')}</tbody>
                  <tfoot><tr><th scope="row">Total do período</th><td>${esc(d.totalPeriodo)}</td></tr></tfoot>
                </table>
                <p class="sinal-card__meta">Comparação · ${esc(d.comparacao)} · ${esc(d.comparacaoTotal)}</p>
                <p class="sinal-card__nota">${esc(d.nota)} Fonte: sessões de foco encerradas.</p>
              </div>`
            : ''
        }
      </section>
    `;
  }

  function renderProximoCompromisso() {
    const prox = proximoCompromisso();
    const destaque = state.cenario === 'sem-historico' && !state.descoberta;
    if (!prox) {
      return `
        <section class="orbe-card compromisso-proximo" aria-labelledby="titulo-proximo-compromisso">
          <p class="eyebrow" id="titulo-proximo-compromisso">Próximo compromisso</p>
          <div class="orbe-empty orbe-empty--compacta" role="status">
            <p class="orbe-empty__title">Sem registro</p>
            <p class="orbe-empty__text">Nenhum compromisso restante hoje.</p>
            <div class="orbe-empty__acao">
              <button type="button" class="orbe-button orbe-button--primario" data-action="focar-form-compromisso">${icone('plus')} Adicionar compromisso</button>
            </div>
          </div>
        </section>
      `;
    }
    const c = prox.compromisso;
    const intervalo = c.fim ? `${c.inicio}–${c.fim}` : `${c.inicio}`;
    const meta = c.fim ? '' : 'Fim não informado';
    return `
      <section class="orbe-card compromisso-proximo${destaque ? ' compromisso-proximo--destaque' : ''}" id="cartao-proximo-compromisso" aria-labelledby="titulo-proximo-compromisso">
        <div class="cabecalho-cartao">
          <p class="eyebrow" id="titulo-proximo-compromisso">Próximo compromisso</p>
          <span class="orbe-badge">${icone('clock')}<span>${esc(prox.estado)}</span></span>
        </div>
        <p class="compromisso-proximo__hora">${esc(intervalo)}</p>
        <p class="compromisso-proximo__titulo">${esc(c.titulo)}</p>
        <p class="compromisso-proximo__quando">${meta ? `${esc(meta)} · ` : ''}AGORA 10:40 · Hoje, ${esc('29 de dezembro')}</p>
      </section>
    `;
  }

  function renderFocoEmAndamentoHoje() {
    const f = state.foco;
    if (!f) {
      return `
        <section class="orbe-card foco-atual" aria-labelledby="titulo-foco-atual">
          <h2 id="titulo-foco-atual" class="section-title">Foco em andamento</h2>
          <div class="orbe-empty orbe-empty--compacta" role="status">
            <p class="orbe-empty__title">Sem registro</p>
            <p class="orbe-empty__text">Nenhuma sessão ativa ou pausada.</p>
            <div class="orbe-empty__acao">
              <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">${icone('tarefas')} Abrir Tasks</button>
            </div>
          </div>
        </section>
      `;
    }
    const ativo = f.status === 'ativo';
    const rotulo = ativo ? 'Em foco' : 'Pausada';
    const destino = f.contexto === 'estudo' ? 'estudos' : 'tasks';
    const contexto = f.contexto === 'estudo' ? 'Estudo' : 'Tarefa';
    return `
      <section class="orbe-card foco-atual" aria-labelledby="titulo-foco-atual">
        <div class="cabecalho-cartao">
          <h2 id="titulo-foco-atual" class="section-title">Foco em andamento</h2>
          <span class="orbe-badge ${ativo ? 'orbe-badge--sucesso' : 'orbe-badge--atencao'}">${icone(ativo ? 'play' : 'pause')}<span>${rotulo}</span></span>
        </div>
        <p class="eyebrow">${contexto}</p>
        <p class="foco-atual__titulo">${esc(f.titulo)}</p>
        <p class="foco-atual__timer" data-timer-foco>${formatarCronometro(focoTempoMs())}</p>
        <div class="foco-atual__acoes">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="${destino}">${icone(destino === 'estudos' ? 'estudos' : 'tarefas')} Abrir ${destino === 'estudos' ? 'Estudos' : 'Tasks'}</button>
        </div>
      </section>
    `;
  }

  function renderIndicadores() {
    const focoMin = state.indicadores.focoMin;
    const focoSemRegistro = focoMin == null;
    const focoLegenda = focoSemRegistro
      ? 'Dado indisponível nas sessões de foco.'
      : focoMin === 0
        ? 'Nenhuma sessão registrada hoje.'
        : 'Realizado · pausas descontadas.';
    const reservado = resumoReservado();
    const reservadoIndisponivel = state.indicadores.reservadoIndisponivel === true;
    const legendaReservado = reservadoIndisponivel
      ? 'Agenda indisponível para o cálculo do tempo reservado.'
      : reservado.total === 0
        ? 'Nenhum compromisso com duração hoje.'
        : `${reservado.comDuracao} ${reservado.comDuracao === 1 ? 'compromisso' : 'compromissos'} no dia.`;
    const notaSemFim =
      !reservadoIndisponivel && reservado.semDuracao > 0
        ? ` ${reservado.semDuracao} ${reservado.semDuracao === 1 ? 'compromisso sem duração não entra' : 'compromissos sem duração não entram'} no total.`
        : '';
    const concluidas = state.tarefas.filter((t) => t.status === 'concluida' && t.concluidaHoje).length;

    const card = (rotulo, valor, semRegistro, legenda, periodo) => `
      <article class="indicador">
        <h3 class="indicador__rotulo">${rotulo}</h3>
        <p class="indicador__valor${semRegistro ? ' indicador__valor--sem-registro' : ''}">${esc(valor)}</p>
        <p class="indicador__legenda">${legenda}</p>
        <p class="indicador__periodo">${periodo}</p>
      </article>
    `;

    return `
      <section class="indicadores" aria-label="Indicadores de hoje">
        ${card('Tempo de foco hoje', focoSemRegistro ? 'Sem registro' : formatarMinutos(focoMin), focoSemRegistro, focoLegenda, 'Hoje · realizado')}
        ${card('Tempo reservado na agenda', reservadoIndisponivel ? 'Sem registro' : formatarMinutos(reservado.total), reservadoIndisponivel, `${legendaReservado}${notaSemFim}`, 'Hoje · reservado')}
        ${card('Tarefas concluídas', String(concluidas), false, concluidas === 0 ? 'Nenhuma tarefa concluída hoje.' : `${concluidas} ${concluidas === 1 ? 'tarefa concluída' : 'tarefas concluídas'} hoje.`, 'Hoje')}
      </section>
    `;
  }

  function renderAgenda() {
    const lista = [...state.compromissos].sort((a, b) => a.inicio.localeCompare(b.inicio));
    const itens = lista.length
      ? `<ul class="agenda-lista">${lista
          .map((c) => {
            const intervalo = c.fim ? `${c.inicio}–${c.fim}` : c.inicio;
            return `
              <li class="agenda-item">
                <p class="agenda-item__hora">${esc(intervalo)}</p>
                <div class="agenda-item__info">
                  <p class="agenda-item__titulo">${esc(c.titulo)}</p>
                  <p class="agenda-item__meta">${c.fim ? 'Início e fim informados' : 'Fim não informado · fica fora do tempo reservado'}</p>
                </div>
                <button type="button" class="orbe-button orbe-button--texto" data-action="remover-compromisso" data-id="${esc(c.id)}" aria-label="Remover compromisso: ${esc(c.titulo)}">${icone('trash')} Remover</button>
              </li>
            `;
          })
          .join('')}</ul>`
      : `<div class="orbe-empty" role="status">
          <p class="orbe-empty__title">Sem registro</p>
          <p class="orbe-empty__text">Nenhum compromisso cadastrado para hoje.</p>
        </div>`;

    return `
      <section class="orbe-card" aria-labelledby="titulo-agenda">
        <div class="cabecalho-cartao">
          <h2 id="titulo-agenda" class="section-title">Agenda de hoje</h2>
          <span class="cabecalho-cartao__contagem">${lista.length} ${lista.length === 1 ? 'compromisso' : 'compromissos'}</span>
        </div>
        ${itens}
        <form class="agenda-form" data-form="compromisso" novalidate aria-labelledby="titulo-adicionar-compromisso">
          <h3 id="titulo-adicionar-compromisso" class="section-title">Adicionar compromisso</h3>
          <div class="agenda-form__linha">
            <div class="orbe-field">
              <label for="compromisso-titulo">Título</label>
              <input id="compromisso-titulo" name="titulo" type="text" maxlength="120" autocomplete="off" required />
            </div>
            <div class="orbe-field">
              <label for="compromisso-inicio">Início</label>
              <input id="compromisso-inicio" name="inicio" type="time" required />
            </div>
            <div class="orbe-field">
              <label for="compromisso-fim">Fim (opcional)</label>
              <input id="compromisso-fim" name="fim" type="time" />
            </div>
          </div>
          <p class="field-hint">O fim é opcional; sem fim, o compromisso aparece na agenda mas não entra no tempo reservado.</p>
          <p id="erro-compromisso" class="orbe-alert" role="alert" hidden></p>
          <div class="acoes-linha">
            <button type="submit" class="orbe-button orbe-button--primario">${icone('plus')} Adicionar</button>
          </div>
        </form>
      </section>
    `;
  }

  function renderProximaTarefa() {
    const abertas = state.tarefas.filter((t) => t.status === 'aberta');
    const tarefaAtual = abertas[0];
    if (!tarefaAtual) {
      return `
        <section class="orbe-card tarefa-proxima" aria-labelledby="titulo-proxima-tarefa">
          <h2 id="titulo-proxima-tarefa" class="section-title">Próxima tarefa</h2>
          <div class="orbe-empty" role="status">
            <p class="orbe-empty__title">Sem registro</p>
            <p class="orbe-empty__text">Nenhuma tarefa aberta.</p>
            <div class="orbe-empty__acao">
              <button type="button" class="orbe-button orbe-button--primario" data-action="abrir-captura">${icone('plus')} Capturar tarefa</button>
              <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">Abrir Tasks</button>
            </div>
          </div>
        </section>
      `;
    }
    const f = state.foco;
    const mesmoFoco = f && f.contexto === 'tarefa' && f.titulo === tarefaAtual.titulo;
    let acoes = '';
    if (mesmoFoco) {
      acoes = `
        <p class="section-hint">Esta tarefa está em foco agora (${f.status === 'ativo' ? 'Em foco' : 'Pausada'}).</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">${icone('tarefas')} Abrir Tasks</button>
        </div>
      `;
    } else if (f) {
      acoes = `
        <p class="section-hint">Há um foco em andamento. Encerre ou continue em Tasks antes de iniciar outro.</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">${icone('tarefas')} Abrir Tasks</button>
        </div>
      `;
    } else {
      acoes = `
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--primario" data-action="iniciar-foco-tarefa" data-id="${esc(tarefaAtual.id)}">${icone('play')} Iniciar foco</button>
          <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">Abrir Tasks</button>
        </div>
        <p class="field-hint">Regra proposta no plano: primeira tarefa aberta na ordem de criação.</p>
      `;
    }
    return `
      <section class="orbe-card tarefa-proxima" aria-labelledby="titulo-proxima-tarefa">
        <div class="cabecalho-cartao">
          <h2 id="titulo-proxima-tarefa" class="section-title">Próxima tarefa</h2>
          <span class="orbe-badge"><span>Aberta</span></span>
        </div>
        <p class="tarefa-proxima__titulo">${esc(tarefaAtual.titulo)}</p>
        ${acoes}
      </section>
    `;
  }

  function renderCarregandoHoje() {
    return `
      <div class="bloco-carregando" aria-labelledby="titulo-carregando-hoje">
        <p id="titulo-carregando-hoje" role="status" class="section-hint">Carregando Hoje…</p>
        <div aria-hidden="true" class="bloco-carregando">
          <div class="orbe-card"><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
          <div class="hoje-prioridade">
            <div class="orbe-card"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
            <div class="orbe-card"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
          </div>
          <div class="indicadores">
            <div class="indicador"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
            <div class="indicador"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
            <div class="indicador"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
          </div>
          <div class="hoje-conteudo">
            <div class="orbe-card"><div class="esqueleto esqueleto--bloco"></div></div>
            <div class="orbe-card"><div class="esqueleto esqueleto--bloco"></div></div>
          </div>
        </div>
      </div>
    `;
  }

  function renderBlocoErro(tela) {
    return `
      <div class="orbe-card bloco-erro">
        <p role="alert" class="section-title">${icone('alerta')} Não foi possível atualizar ${esc(tela)}.</p>
        <p class="section-hint">A última leitura disponível é de hoje às 08:12; os dados podem estar desatualizados. Se houver foco em andamento, o relógio continua no chip lateral.</p>
        <div class="bloco-erro__acoes">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="tentar-novamente">${icone('refresh')} Tentar novamente</button>
        </div>
      </div>
    `;
  }

  function renderHoje() {
    const header = `
      <header class="page__header">
        <p class="eyebrow">terça-feira, 29 de dezembro de 2026</p>
        <h1 class="page-title" tabindex="-1">Hoje</h1>
        <p class="page__subtitle">O que merece sua atenção hoje.</p>
      </header>
    `;
    if (state.cenario === 'carregando') {
      return `<div class="page" data-orbe="global" data-density="contemplative">${header}${renderCarregandoHoje()}</div>`;
    }
    const erro = state.cenario === 'erro';
    const descoberta = !erro && state.descoberta ? renderSinal() : '';
    const semHistorico = state.cenario === 'sem-historico';
    const nota =
      semHistorico && !erro
        ? `<p class="nota-prioridade">${icone('info')} <span>Ainda não há histórico comparável suficiente para uma descoberta contextual (critério proposto: pelo menos 4 dias com registro em cada uma das duas semanas comparadas). Por isso, o próximo compromisso está em destaque.</span></p>`
        : '';
    return `
      <div class="page" data-orbe="global" data-density="contemplative">
        ${header}
        ${erro ? renderBlocoErro('Hoje') : ''}
        ${descoberta}
        ${nota}
        <div class="hoje-prioridade">
          ${renderProximoCompromisso()}
          ${renderFocoEmAndamentoHoje()}
        </div>
        ${renderIndicadores()}
        <div class="hoje-conteudo">
          ${renderAgenda()}
          ${renderProximaTarefa()}
        </div>
      </div>
    `;
  }

  /* ------------------------------------------------------------------ *
   * Estudos
   * ------------------------------------------------------------------ */

  function primeiroEstudoAtivo() {
    return state.estudos.find((e) => e.status !== 'concluido') || null;
  }

  function renderLinkReferencia(item) {
    if (!item.refUrl) return '<span class="sem-registro-inline">Sem registro</span>';
    const rotulo = item.refLabel ? item.refLabel : hostname(item.refUrl);
    return `<a href="${esc(item.refUrl)}" target="_blank" rel="noopener noreferrer">${icone('external')} ${esc(rotulo)} <span class="sr-only">— abre referência externa em nova aba; mantém a sessão</span></a>`;
  }

  function renderSessaoEstudo() {
    const f = state.foco;
    if (f && f.contexto === 'estudo') {
      const item = state.estudos.find((e) => e.id === f.itemId) || null;
      const ativo = f.status === 'ativo';
      const rotulo = ativo ? 'Em foco' : 'Pausada';
      return `
        <section class="orbe-card sessao-estudo" id="cartao-sessao" aria-labelledby="titulo-sessao-estudo">
          <div class="cabecalho-cartao">
            <div>
              <p class="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" class="section-title" tabindex="-1">${esc(item ? item.titulo : f.titulo)}</h2>
            </div>
            <span class="orbe-badge ${ativo ? 'orbe-badge--sucesso' : 'orbe-badge--atencao'}">${icone(ativo ? 'play' : 'pause')}<span>${rotulo}</span></span>
          </div>
          <p class="sessao-estudo__timer" data-timer-foco>${formatarCronometro(focoTempoMs())}</p>
          <p class="sessao-estudo__meta">${item && item.estimativaMin ? `Estimativa: ${item.estimativaMin} min` : 'Estimativa: Sem registro'} · O relógio continua ao trocar de rota ou abrir a referência.</p>
          <div class="acoes-linha">
            ${item && item.refUrl ? renderLinkReferencia(item) : '<span class="sem-registro-inline">Sem referência externa</span>'}
          </div>
          <div class="acoes-linha">
            <button type="button" class="orbe-button orbe-button--secundario" id="btn-pausar-foco" data-action="alternar-pausa">${icone(ativo ? 'pause' : 'play')} ${ativo ? 'Pausar sessão' : 'Retomar sessão'}</button>
            <button type="button" class="orbe-button orbe-button--secundario" id="btn-encerrar-sessao" data-action="encerrar-sessao">${icone('stop')} Encerrar sessão</button>
            <button type="button" class="orbe-button orbe-button--secundario proto-demo" data-action="demo-20">${icone('clock')} Somar 20 min (demo)</button>
          </div>
          <p class="field-hint">Encerrar abre uma revisão opcional e não conclui o item automaticamente. “Somar 20 min” é um controle de demonstração do protótipo.</p>
        </section>
      `;
    }

    const prox = primeiroEstudoAtivo();
    if (f && f.contexto === 'tarefa') {
      return `
        <section class="orbe-card sessao-estudo" id="cartao-sessao" aria-labelledby="titulo-sessao-estudo">
          <div class="cabecalho-cartao">
            <div>
              <p class="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" class="section-title" tabindex="-1">Foco de tarefa em andamento</h2>
            </div>
            <span class="orbe-badge orbe-badge--sucesso">${icone('play')}<span>Em foco · Tarefa</span></span>
          </div>
          <p class="sessao-estudo__meta">“${esc(f.titulo)}” · <span data-timer-foco>${formatarCronometro(focoTempoMs())}</span></p>
          <p class="section-hint">Iniciar uma sessão de estudo pede para continuar ou encerrar o foco atual. Encerrar o foco não conclui a tarefa.</p>
          ${
            prox
              ? `<p class="sessao-estudo__titulo">Próximo item da fila: ${esc(prox.titulo)}</p>
                 <div class="acoes-linha">
                   <button type="button" class="orbe-button orbe-button--primario" data-action="iniciar-estudo" data-id="${esc(prox.id)}">${icone('play')} Iniciar sessão de estudo</button>
                   <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="tasks">Abrir Tasks</button>
                 </div>`
              : `<div class="orbe-empty orbe-empty--compacta" role="status"><p class="orbe-empty__title">Sem registro</p><p class="orbe-empty__text">Nenhum item ativo na fila de estudos.</p></div>`
          }
        </section>
      `;
    }

    if (!prox) {
      return `
        <section class="orbe-card sessao-estudo" id="cartao-sessao" aria-labelledby="titulo-sessao-estudo">
          <div class="cabecalho-cartao">
            <div>
              <p class="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" class="section-title" tabindex="-1">Sessão de estudo</h2>
            </div>
          </div>
          <div class="orbe-empty" role="status">
            <p class="orbe-empty__title">Sem registro</p>
            <p class="orbe-empty__text">Sua fila de estudos está vazia. Adicione um item para começar.</p>
            <div class="orbe-empty__acao">
              <button type="button" class="orbe-button orbe-button--primario" data-action="focar-form-estudo">${icone('plus')} Adicionar primeiro item</button>
            </div>
          </div>
        </section>
      `;
    }

    return `
      <section class="orbe-card sessao-estudo" id="cartao-sessao" aria-labelledby="titulo-sessao-estudo">
        <div class="cabecalho-cartao">
          <div>
            <p class="eyebrow">Sessão de estudo</p>
            <h2 id="titulo-sessao-estudo" class="section-title" tabindex="-1">Próxima sessão</h2>
          </div>
          <span class="orbe-badge">${icone('book')}<span>Na fila</span></span>
        </div>
        <p class="sessao-estudo__titulo">${esc(prox.titulo)}</p>
        <p class="sessao-estudo__meta">Estimativa: ${prox.estimativaMin ? `${prox.estimativaMin} min` : 'Sem registro'} · ${prox.refUrl ? 'Referência externa disponível' : 'Sem referência externa'}</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--primario" data-action="iniciar-estudo" data-id="${esc(prox.id)}">${icone('play')} Iniciar sessão</button>
          ${prox.refUrl ? renderLinkReferencia(prox) : ''}
        </div>
        <p class="field-hint">Abrir a referência em outra aba não pausa nem encerra o foco.</p>
      </section>
    `;
  }

  function renderEstudoItem(item, indice, total) {
    const f = state.foco;
    const emFoco = f && f.contexto === 'estudo' && f.itemId === item.id;
    const concluido = item.status === 'concluido';
    const totalMin = item.sessoes.reduce((soma, s) => soma + s.min, 0);
    const qtdSessoes = item.sessoes.length;
    const sessoesAbertas = state.sessoesAbertas.has(item.id);
    const totalEstudado =
      qtdSessoes === 0
        ? '0 min estudados · nenhuma sessão'
        : `${formatarMinutos(totalMin)} em ${qtdSessoes} ${qtdSessoes === 1 ? 'sessão' : 'sessões'}`;
    let selo;
    if (emFoco) {
      const ativo = f.status === 'ativo';
      selo = `<span class="orbe-badge ${ativo ? 'orbe-badge--sucesso' : 'orbe-badge--atencao'}">${icone(ativo ? 'play' : 'pause')}<span>${ativo ? 'Em foco' : 'Pausada'}</span></span>`;
    } else if (concluido) {
      selo = `<span class="orbe-badge orbe-badge--sucesso">${icone('check')}<span>Concluído</span></span>`;
    } else {
      selo = `<span class="orbe-badge orbe-badge--neutro">${icone('book')}<span>Na fila</span></span>`;
    }

    const acoes =
      state.removerEstudoId === item.id
        ? `<div class="confirmacao-remocao" role="group" aria-label="Confirmar remoção do item">
            <p>${qtdSessoes > 0 ? `Remover “${esc(item.titulo)}” e o histórico de ${qtdSessoes} ${qtdSessoes === 1 ? 'sessão' : 'sessões'}?` : `Remover “${esc(item.titulo)}” da fila de estudos?`}</p>
            <div class="acoes-linha">
              <button type="button" class="orbe-button orbe-button--perigo" data-action="confirmar-remocao-estudo" data-id="${esc(item.id)}">${icone('trash')} Remover</button>
              <button type="button" class="orbe-button orbe-button--secundario" data-action="cancelar-remocao-estudo" data-id="${esc(item.id)}">Cancelar</button>
            </div>
          </div>`
        : `<div class="estudo-item__acoes">
            ${
              concluido
                ? `<button type="button" class="orbe-button orbe-button--secundario" data-action="reabrir-estudo" data-id="${esc(item.id)}">${icone('undo')} Reabrir</button>`
                : emFoco
                  ? `<button type="button" class="orbe-button orbe-button--secundario" data-action="ir-sessao">${icone('play')} Ir para a sessão</button>`
                  : `<button type="button" class="orbe-button orbe-button--secundario" data-action="iniciar-estudo" data-id="${esc(item.id)}">${icone('play')} Iniciar sessão</button>`
            }
            <span class="espaco"></span>
            <button type="button" class="orbe-icon-button" data-action="mover-estudo" data-id="${esc(item.id)}" data-dir="-1" aria-label="Mover ${esc(item.titulo)} para cima" ${indice === 0 ? 'disabled' : ''}>${icone('up')}</button>
            <button type="button" class="orbe-icon-button" data-action="mover-estudo" data-id="${esc(item.id)}" data-dir="1" aria-label="Mover ${esc(item.titulo)} para baixo" ${indice === total - 1 ? 'disabled' : ''}>${icone('down')}</button>
            <button type="button" class="orbe-button orbe-button--perigo" data-action="pedir-remocao-estudo" data-id="${esc(item.id)}" aria-label="Remover ${esc(item.titulo)}">${icone('trash')} Remover</button>
          </div>`;

    return `
      <li class="estudo-item${emFoco ? ' estudo-item--foco' : ''}${concluido ? ' estudo-item--concluido' : ''}" id="estudo-item-${esc(item.id)}">
        <div class="estudo-item__cabecalho">
          <span class="estudo-item__posicao"><span aria-hidden="true">${String(indice + 1).padStart(2, '0')}</span><span class="sr-only">Posição ${indice + 1} de ${total}</span></span>
          <h3 id="estudo-titulo-${esc(item.id)}" class="estudo-item__titulo" tabindex="-1">${esc(item.titulo)}</h3>
          ${selo}
        </div>
        <dl class="estudo-item__dados">
          <div class="estudo-item__dado">
            <dt>Estimativa</dt>
            <dd>${item.estimativaMin ? `${item.estimativaMin} min` : '<span class="sem-registro-inline">Sem registro</span>'}</dd>
          </div>
          <div class="estudo-item__dado">
            <dt>Referência externa</dt>
            <dd>${renderLinkReferencia(item)}</dd>
          </div>
          <div class="estudo-item__dado">
            <dt>Tempo estudado</dt>
            <dd>${totalEstudado}</dd>
          </div>
          <div class="estudo-item__dado">
            <dt>Próxima revisão</dt>
            <dd>${item.proximaRevisao ? esc(descreverRevisao(item.proximaRevisao)) : '<span class="sem-registro-inline">Sem registro</span>'}</dd>
          </div>
        </dl>
        ${
          qtdSessoes > 0
            ? `<div class="acoes-linha">
                <button type="button" class="orbe-button orbe-button--texto" data-action="alternar-sessoes" data-id="${esc(item.id)}" aria-expanded="${sessoesAbertas}" aria-controls="sessoes-${esc(item.id)}">${icone(sessoesAbertas ? 'up' : 'down')} ${sessoesAbertas ? 'Ocultar' : 'Ver'} sessões (${qtdSessoes})</button>
              </div>
              ${
                sessoesAbertas
                  ? `<div id="sessoes-${esc(item.id)}">
                      <ul class="sessoes-lista">
                        ${item.sessoes.map((s) => `<li><span>${esc(formatarDiaCurto(s.data))}</span><span>${s.min} min</span></li>`).join('')}
                        <li><strong>Total estudado</strong><strong>${formatarMinutos(totalMin)}</strong></li>
                      </ul>
                      <p class="sessoes-lista__nota">Soma apenas sessões realizadas; pausas são descontadas pelo domínio. Tempo estudado não indica domínio do assunto.</p>
                    </div>`
                  : ''
              }`
            : ''
        }
        ${acoes}
      </li>
    `;
  }

  function renderFilaEstudos() {
    const total = state.estudos.length;
    const cabecalho = `
      <div class="cabecalho-cartao">
        <div>
          <h2 id="titulo-fila-estudos" class="section-title" tabindex="-1">Fila de estudos</h2>
          <p class="section-hint">${total ? `${total} ${total === 1 ? 'item' : 'itens'} · referências externas abrem em nova aba e mantêm o foco` : 'Sem itens na fila'}</p>
        </div>
      </div>
    `;
    if (total === 0) {
      return `${cabecalho}
        <div class="orbe-empty" role="status">
          <p class="orbe-empty__title">Sem registro</p>
          <p class="orbe-empty__text">Nenhum item na fila de estudos.</p>
          <div class="orbe-empty__acao">
            <button type="button" class="orbe-button orbe-button--primario" data-action="focar-form-estudo">${icone('plus')} Adicionar primeiro item</button>
          </div>
        </div>`;
    }
    return `${cabecalho}<ol class="fila-estudos">${state.estudos.map((item, idx) => renderEstudoItem(item, idx, total)).join('')}</ol>`;
  }

  function renderResumoEstudo() {
    const totalSessoes = state.estudos.reduce((soma, item) => soma + item.sessoes.length, 0);
    const totalMin = state.estudos.reduce(
      (soma, item) => soma + item.sessoes.reduce((s, sessao) => s + sessao.min, 0),
      0,
    );
    return `
      <section class="orbe-card resumo-estudo" aria-labelledby="titulo-resumo-estudo">
        <h2 id="titulo-resumo-estudo" class="section-title">Resumo de estudo</h2>
        <p class="resumo-estudo__valor">${formatarMinutos(totalMin)}</p>
        <p class="resumo-estudo__detalhe">${totalSessoes === 0 ? 'Nenhuma sessão registrada.' : `${totalSessoes} ${totalSessoes === 1 ? 'sessão realizada' : 'sessões realizadas'} · tempo efetivo, pausas descontadas.`}</p>
        <p class="nota-discreta">Tempo estudado mede dedicação, não domínio do assunto.</p>
      </section>
    `;
  }

  function renderFormEstudo() {
    return `
      <section class="orbe-card" aria-labelledby="titulo-adicionar-estudo">
        <h2 id="titulo-adicionar-estudo" class="section-title">Adicionar item</h2>
        <form class="estudo-form" data-form="estudo" novalidate>
          <div class="orbe-field">
            <label for="estudo-titulo">Título</label>
            <input id="estudo-titulo" name="titulo" type="text" maxlength="200" autocomplete="off" required aria-describedby="dica-estudo-titulo" />
          </div>
          <p id="dica-estudo-titulo" class="field-hint">Obrigatório, até 200 caracteres.</p>
          <div class="form-grade">
            <div class="orbe-field">
              <label for="estudo-estimativa">Duração estimada (min)</label>
              <input id="estudo-estimativa" name="estimativa" type="number" min="1" max="1440" step="1" inputmode="numeric" aria-describedby="dica-estudo-opcionais" />
            </div>
            <div class="orbe-field">
              <label for="estudo-revisao">Próxima revisão</label>
              <input id="estudo-revisao" name="revisao" type="date" aria-describedby="dica-estudo-opcionais" />
            </div>
            <div class="orbe-field form-grade__largo">
              <label for="estudo-referencia">Referência externa (URL)</label>
              <input id="estudo-referencia" name="referencia" type="url" placeholder="https://..." aria-describedby="dica-estudo-opcionais" />
            </div>
          </div>
          <p id="dica-estudo-opcionais" class="field-hint">Estimativa, referência e revisão são opcionais; ausentes aparecem como “Sem registro”.</p>
          <p id="erro-estudo" class="orbe-alert" role="alert" hidden></p>
          <div class="acoes-linha">
            <button type="submit" class="orbe-button orbe-button--primario">${icone('plus')} Adicionar à fila</button>
          </div>
        </form>
      </section>
    `;
  }

  function renderCarregandoEstudos() {
    return `
      <div class="bloco-carregando" aria-labelledby="titulo-carregando-estudos">
        <p id="titulo-carregando-estudos" role="status" class="section-hint">Carregando Estudos…</p>
        <div aria-hidden="true" class="bloco-carregando">
          <div class="orbe-card"><div class="esqueleto esqueleto--linha esqueleto--curta"></div><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
          <div class="estudos-grid">
            <div class="orbe-card"><div class="esqueleto esqueleto--bloco"></div><div class="esqueleto esqueleto--bloco"></div><div class="esqueleto esqueleto--bloco"></div></div>
            <div class="bloco-carregando">
              <div class="orbe-card"><div class="esqueleto esqueleto--titulo"></div><div class="esqueleto esqueleto--linha"></div></div>
              <div class="orbe-card"><div class="esqueleto esqueleto--alto"></div></div>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  function renderEstudos() {
    const header = `
      <header class="page__header">
        <p class="eyebrow">Estudos · mesa de estudos</p>
        <h1 class="page-title" tabindex="-1">Estudos</h1>
        <p class="page__subtitle">Uma sessão de cada vez. O conteúdo e a tutoria ficam na fonte externa; o Orbe organiza e registra a rotina.</p>
      </header>
    `;
    if (state.cenario === 'carregando') {
      return `<div class="page estudos-page" data-orbe="learn" data-density="immersive">${header}${renderCarregandoEstudos()}</div>`;
    }
    const erro = state.cenario === 'erro';
    return `
      <div class="page estudos-page" data-orbe="learn" data-density="immersive">
        ${header}
        ${erro ? renderBlocoErro('Estudos') : ''}
        ${renderSessaoEstudo()}
        <div class="estudos-grid">
          <section class="orbe-card" aria-labelledby="titulo-fila-estudos">
            ${renderFilaEstudos()}
          </section>
          <aside class="estudos-lateral" aria-label="Resumo e adicionar item de estudo">
            ${renderResumoEstudo()}
            ${renderFormEstudo()}
          </aside>
        </div>
      </div>
    `;
  }

  /* ------------------------------------------------------------------ *
   * Tasks (recorte mínimo para o protótipo)
   * ------------------------------------------------------------------ */

  function renderTasks() {
    const f = state.foco;
    let focoHtml = '';
    if (!f) {
      focoHtml = `
        <div class="orbe-empty" role="status">
          <p class="orbe-empty__title">Sem registro</p>
          <p class="orbe-empty__text">Nenhuma sessão de foco em andamento.</p>
          <div class="orbe-empty__acao">
            <button type="button" class="orbe-button orbe-button--secundario" data-action="ir" data-view="hoje">Voltar para Hoje</button>
          </div>
        </div>
      `;
    } else if (f.contexto === 'estudo') {
      focoHtml = `
        <div class="section-heading">
          <p class="eyebrow">Sessão de estudo</p>
          <h2 class="section-title">${esc(f.titulo)}</h2>
        </div>
        <span class="orbe-badge ${f.status === 'ativo' ? 'orbe-badge--sucesso' : 'orbe-badge--atencao'}">${icone(f.status === 'ativo' ? 'play' : 'pause')}<span>${f.status === 'ativo' ? 'Em foco' : 'Pausada'}</span></span>
        <p class="foco-atual__timer" data-timer-foco>${formatarCronometro(focoTempoMs())}</p>
        <p class="field-hint">Esta sessão pertence a Estudos. Abra Estudos para pausar, retomar ou encerrar com revisão.</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--primario" data-action="ir" data-view="estudos">${icone('estudos')} Abrir Estudos</button>
        </div>
      `;
    } else {
      const ativo = f.status === 'ativo';
      focoHtml = `
        <div class="section-heading">
          <p class="eyebrow">Tarefa em foco</p>
          <h2 class="section-title">${esc(f.titulo)}</h2>
        </div>
        <span class="orbe-badge ${ativo ? 'orbe-badge--sucesso' : 'orbe-badge--atencao'}">${icone(ativo ? 'play' : 'pause')}<span>${ativo ? 'Em foco' : 'Pausada'}</span></span>
        <p class="foco-atual__timer" data-timer-foco>${formatarCronometro(focoTempoMs())}</p>
        <div class="acoes-linha">
          <button type="button" class="orbe-button orbe-button--secundario" id="btn-pausar-foco" data-action="alternar-pausa">${icone(ativo ? 'pause' : 'play')} ${ativo ? 'Pausar foco' : 'Retomar foco'}</button>
          <button type="button" class="orbe-button orbe-button--perigo" data-action="encerrar-foco-tarefa">${icone('stop')} Encerrar foco</button>
        </div>
        <p class="field-hint">Encerrar o foco preserva a tarefa aberta; concluir é uma ação separada.</p>
      `;
    }

    const abertas = state.tarefas.filter((t) => t.status === 'aberta');
    const lista = abertas.length
      ? `<ul class="agenda-lista">${abertas.map((t) => `<li class="agenda-item"><div class="agenda-item__info"><p class="agenda-item__titulo">${esc(t.titulo)}</p><p class="agenda-item__meta">Aberta</p></div></li>`).join('')}</ul>`
      : `<div class="orbe-empty orbe-empty--compacta" role="status"><p class="orbe-empty__title">Sem registro</p><p class="orbe-empty__text">Nenhuma tarefa aberta.</p></div>`;

    return `
      <div class="page" data-orbe="global" data-density="operational">
        <header class="page__header">
          <p class="eyebrow">Tasks · foco</p>
          <h1 class="page-title" tabindex="-1">Tasks</h1>
          <p class="page__subtitle">Recorte do protótipo: o foco global e as tarefas criadas pela captura. A tela completa de Tasks permanece a do walking skeleton.</p>
        </header>
        <section class="orbe-card" aria-labelledby="titulo-foco-tasks">
          <h2 id="titulo-foco-tasks" class="section-title">Foco</h2>
          ${focoHtml}
        </section>
        <section class="orbe-card" aria-labelledby="titulo-tarefas-abertas">
          <h2 id="titulo-tarefas-abertas" class="section-title">Tarefas abertas</h2>
          <p class="section-hint">Itens criados pela captura aparecem aqui e na próxima tarefa de Hoje.</p>
          ${lista}
        </section>
      </div>
    `;
  }

  /* ------------------------------------------------------------------ *
   * Render geral
   * ------------------------------------------------------------------ */

  function renderView() {
    const root = document.getElementById('view-root');
    if (!root) return;
    if (state.view === 'hoje') root.innerHTML = renderHoje();
    else if (state.view === 'estudos') root.innerHTML = renderEstudos();
    else root.innerHTML = renderTasks();
    atualizarRelogios();
  }

  function renderAll() {
    renderShell();
    renderView();
  }

  /* ------------------------------------------------------------------ *
   * Captura textual
   * ------------------------------------------------------------------ */

  function errosCamposCaptura(item) {
    const erros = {};
    const titulo = item.titulo.trim();
    if (!titulo) {
      erros.titulo = 'Informe um título para o item.';
    } else if (titulo.length > 200) {
      erros.titulo = 'O título deve ter no máximo 200 caracteres.';
    } else {
      const letras = titulo.replace(/[^\p{L}\p{N}]/gu, '');
      if (letras.length < 3) erros.titulo = 'Informe um título com pelo menos 3 letras ou números.';
    }
    if (item.tipo === 'estudo') {
      if (item.estimativa !== '') {
        const n = Number(item.estimativa);
        if (!Number.isFinite(n) || !Number.isInteger(n) || n <= 0 || n > 1440) {
          erros.estimativa = 'Informe um número inteiro de minutos entre 1 e 1440.';
        }
      }
      if (item.refUrl.trim()) {
        try {
          const u = new URL(item.refUrl.trim());
          if (u.protocol !== 'http:' && u.protocol !== 'https:') throw new Error('protocolo');
        } catch {
          erros.refUrl = 'Informe uma URL http(s) válida ou deixe em branco.';
        }
      }
    }
    return erros;
  }

  function itemDuplicado(item) {
    const titulo = item.titulo.trim().toLowerCase();
    if (!titulo) return null;
    const tarefaIgual = state.tarefas.find((t) => t.titulo.trim().toLowerCase() === titulo);
    if (tarefaIgual) return { tipo: 'tarefa', titulo: tarefaIgual.titulo };
    const estudoIgual = state.estudos.find((e) => e.titulo.trim().toLowerCase() === titulo);
    if (estudoIgual) return { tipo: 'estudo', titulo: estudoIgual.titulo };
    return null;
  }

  function statusItemCaptura(item) {
    const erros = errosCamposCaptura(item);
    if (Object.keys(erros).length > 0) {
      return {
        chave: 'invalido',
        rotulo: 'Inválido',
        motivo: 'Corrija os campos marcados para confirmar este item.',
      };
    }
    const dup = itemDuplicado(item);
    if (dup && !item.forcarNovo) {
      return {
        chave: 'duplicata',
        rotulo: 'Pendente · possível duplicata',
        motivo: `Já existe ${dup.tipo === 'tarefa' ? 'uma tarefa' : 'um item de estudo'} com este título: “${dup.titulo}”. Confira antes de criar outro registro.`,
      };
    }
    if (item.origem === 'ambiguo' && !item.ambiguidadeResolvida) {
      return {
        chave: 'ambiguo',
        rotulo: 'Pendente · revisar interpretação',
        motivo: 'A frase tem mais de uma leitura possível. Confirme o tipo e o título antes de criar.',
      };
    }
    return { chave: 'pronto', rotulo: 'Pronto para confirmar', motivo: '' };
  }

  function classeBadge(chave) {
    if (chave === 'pronto') return 'orbe-badge--sucesso';
    if (chave === 'invalido') return 'orbe-badge--perigo';
    return 'orbe-badge--atencao';
  }

  function iconeStatus(chave) {
    return chave === 'pronto' ? 'check' : 'alerta';
  }

  function parsearCaptura(texto) {
    const partes = texto
      .split(/[\n;]+/)
      .map((p) => p.trim())
      .filter(Boolean);
    const itens = [];
    partes.forEach((parte) => {
      if (!/[A-Za-zÀ-ÿ]/.test(parte)) return;
      let titulo = parte;
      let estimativa = '';
      const m = parte.match(/\b(\d+)\s*(min|minutos?|h|horas?)\b/i);
      if (m) {
        let q = parseInt(m[1], 10);
        if (/^h/i.test(m[2])) q = q * 60;
        estimativa = String(q);
        const regex = new RegExp(`\\b${m[1]}\\s*${m[2]}(?:\\s+de)?\\b`, 'i');
        titulo = titulo.replace(regex, ' ').replace(/\s+/g, ' ').trim();
      }
      titulo = titulo.replace(/\s+/g, ' ').trim();
      if (titulo) titulo = titulo.charAt(0).toUpperCase() + titulo.slice(1);
      const estudo = /\b(estudar|estudo|ler|leitura|revisar|assistir|cap[ií]tulo|mat[eé]ria|estat[ií]stica|arquitetura|qu[ií]mica)\b/i.test(
        parte,
      );
      const ambiguo = /\b(talvez|acho que|n[aã]o sei)\b/i.test(parte) || /\?$/.test(parte);
      itens.push({
        id: novoId('cap'),
        trecho: parte,
        tipo: estudo ? 'estudo' : 'tarefa',
        titulo,
        estimativa,
        refUrl: '',
        origem: ambiguo ? 'ambiguo' : 'normal',
        forcarNovo: false,
        ambiguidadeResolvida: false,
      });
    });
    return itens;
  }

  function tituloEtapaCaptura() {
    const etapa = state.captura.etapa;
    if (etapa === 'interpretando') return 'Interpretando…';
    if (etapa === 'revisar') return 'Revisar itens';
    if (etapa === 'confirmado') return 'Itens confirmados';
    return 'Captura rápida';
  }

  function contagemProntos() {
    return state.captura.itens.filter((item) => statusItemCaptura(item).chave === 'pronto').length;
  }

  function textoBotaoConfirmar(qtd) {
    if (qtd === 0) return 'Nenhum item pronto';
    return `Confirmar ${qtd} ${qtd === 1 ? 'item pronto' : 'itens prontos'}`;
  }

  function renderItemCaptura(item, indice, total) {
    const status = statusItemCaptura(item);
    const erros = errosCamposCaptura(item);
    const st = status.chave;
    return `
      <li class="item-captura" data-item-id="${esc(item.id)}" data-status="${st}">
        <div class="item-captura__cabecalho">
          <span class="item-captura__indice">Item ${indice + 1} de ${total}</span>
          <span class="orbe-badge ${classeBadge(st)}" data-status-badge>${icone(iconeStatus(st))}<span data-status-rotulo>${esc(status.rotulo)}</span></span>
        </div>
        <div class="item-captura__campos">
          <div class="orbe-field campo-titulo">
            <label for="cap-${esc(item.id)}-titulo">Título</label>
            <input id="cap-${esc(item.id)}-titulo" class="campo-input" type="text" maxlength="200" data-captura-campo="titulo" data-item-id="${esc(item.id)}" value="${esc(item.titulo)}" aria-invalid="${erros.titulo ? 'true' : 'false'}" aria-describedby="cap-${esc(item.id)}-erro-titulo" />
            <p class="campo__erro" id="cap-${esc(item.id)}-erro-titulo" data-erro-campo="titulo" ${erros.titulo ? '' : 'hidden'}>${esc(erros.titulo || '')}</p>
          </div>
          <div class="orbe-field">
            <label for="cap-${esc(item.id)}-tipo">Tipo</label>
            <select id="cap-${esc(item.id)}-tipo" class="campo-input" data-captura-campo="tipo" data-item-id="${esc(item.id)}">
              <option value="tarefa" ${item.tipo === 'tarefa' ? 'selected' : ''}>Tarefa</option>
              <option value="estudo" ${item.tipo === 'estudo' ? 'selected' : ''}>Estudo</option>
            </select>
          </div>
          <div class="campos-estudo" ${item.tipo === 'estudo' ? '' : 'hidden'}>
            <div class="orbe-field">
              <label for="cap-${esc(item.id)}-estimativa">Duração estimada (min)</label>
              <input id="cap-${esc(item.id)}-estimativa" class="campo-input" type="number" min="1" max="1440" step="1" inputmode="numeric" data-captura-campo="estimativa" data-item-id="${esc(item.id)}" value="${esc(item.estimativa)}" aria-invalid="${erros.estimativa ? 'true' : 'false'}" aria-describedby="cap-${esc(item.id)}-erro-estimativa" />
              <p class="campo__erro" id="cap-${esc(item.id)}-erro-estimativa" data-erro-campo="estimativa" ${erros.estimativa ? '' : 'hidden'}>${esc(erros.estimativa || '')}</p>
            </div>
            <div class="orbe-field">
              <label for="cap-${esc(item.id)}-ref">Referência externa (URL)</label>
              <input id="cap-${esc(item.id)}-ref" class="campo-input" type="url" placeholder="https://..." data-captura-campo="refUrl" data-item-id="${esc(item.id)}" value="${esc(item.refUrl)}" aria-invalid="${erros.refUrl ? 'true' : 'false'}" aria-describedby="cap-${esc(item.id)}-erro-ref" />
              <p class="campo__erro" id="cap-${esc(item.id)}-erro-ref" data-erro-campo="refUrl" ${erros.refUrl ? '' : 'hidden'}>${esc(erros.refUrl || '')}</p>
            </div>
          </div>
        </div>
        <p class="item-captura__trecho">Trecho original: “${esc(item.trecho)}”</p>
        <div class="aviso-pendencia" data-status-aviso ${st === 'pronto' ? 'hidden' : ''}>
          <p class="aviso-pendencia__linha">${icone('alerta')}<span data-status-texto>${esc(status.motivo || '')}</span></p>
          <div class="aviso-pendencia__acoes">
            <button type="button" class="orbe-button orbe-button--secundario" data-action="manter-novo" data-item-id="${esc(item.id)}" ${st === 'duplicata' ? '' : 'hidden'}>Manter como novo</button>
            <button type="button" class="orbe-button orbe-button--secundario" data-action="confirmar-interpretacao" data-item-id="${esc(item.id)}" ${st === 'ambiguo' ? '' : 'hidden'}>Confirmar interpretação</button>
          </div>
        </div>
        <div class="item-captura__acoes">
          <button type="button" class="orbe-button orbe-button--texto" data-action="descartar-item" data-item-id="${esc(item.id)}">${icone('trash')} Descartar item</button>
        </div>
      </li>
    `;
  }

  function renderCaptura() {
    const dlg = document.getElementById('dialogo-captura');
    if (!dlg) return;
    const c = state.captura;
    const titulo = tituloEtapaCaptura();
    let corpo = '';
    let rodape = '';

    if (c.etapa === 'escrever') {
      const exemplo1 = 'Estudar 40 min de estatística; ligar para o dentista; revisar exercícios de estatística';
      const exemplo2 = 'Talvez estudar química amanhã; ligar para o dentista';
      const exemplo3 = '123 456';
      const idErroTexto = c.erro ? 'erro-captura' : c.erroValidacao ? 'erro-captura-texto' : '';
      const descricaoTexto = idErroTexto ? `captura-dica ${idErroTexto}` : 'captura-dica';
      corpo = `
        ${c.erro ? `<p class="orbe-alert" data-alerta-captura id="erro-captura" role="alert">${icone('alerta')}<span>${esc(c.erro)}</span></p>` : ''}
        ${c.erroValidacao ? `<p class="orbe-alert" data-alerta-captura id="erro-captura-texto" role="alert">${icone('alerta')}<span>${esc(c.erroValidacao)}</span></p>` : ''}
        <p class="section-hint">Escreva uma frase em português. O Orbe separa em itens editáveis e nada é gravado antes da sua confirmação.</p>
        <form id="form-captura" class="form-captura" data-form="captura-texto" novalidate>
          <div class="orbe-field">
            <label for="captura-texto">O que você quer registrar?</label>
            <textarea id="captura-texto" name="texto" rows="4" aria-describedby="${descricaoTexto}" aria-invalid="${idErroTexto ? 'true' : 'false'}" placeholder="Ex.: Estudar 40 min de estatística; ligar para o dentista">${esc(c.texto)}</textarea>
            <p class="field-hint" id="captura-dica">Separe registros com ponto e vírgula ou quebra de linha. Atalho: Ctrl/Cmd + Enter.</p>
          </div>
          <div class="captura-exemplos" role="group" aria-label="Exemplos de demonstração">
            <span class="field-hint">Demonstração:</span>
            <button type="button" class="orbe-button orbe-button--secundario" data-action="exemplo" data-exemplo="${esc(exemplo1)}">Estudo + tarefa + duplicata</button>
            <button type="button" class="orbe-button orbe-button--secundario" data-action="exemplo" data-exemplo="${esc(exemplo2)}">Frase ambígua</button>
            <button type="button" class="orbe-button orbe-button--secundario" data-action="exemplo" data-exemplo="${esc(exemplo3)}">Sem itens</button>
          </div>
        </form>
        ${c.texto.trim() || c.itens.length > 0 ? '<p class="field-hint">Rascunho recuperado.</p>' : ''}
      `;
      rodape = `
        <button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-captura">Cancelar</button>
        <div class="dialogo__rodape-acoes">
          <button type="submit" form="form-captura" class="orbe-button orbe-button--primario">${icone(c.erro ? 'refresh' : 'check')} ${c.erro ? 'Tentar novamente' : 'Interpretar'}</button>
        </div>
      `;
    } else if (c.etapa === 'interpretando') {
      corpo = `
        <div class="carregando-dialogo">
          <p role="status">Interpretando texto…</p>
          <div class="esqueleto esqueleto--titulo" aria-hidden="true"></div>
          <div class="esqueleto esqueleto--linha" aria-hidden="true"></div>
        </div>
        <section class="captura-original" aria-label="Texto original preservado">
          <p class="rotulo-campo">Texto original</p>
          <p class="captura-original__texto">${esc(c.texto)}</p>
        </section>
      `;
      rodape = `<button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-captura">Fechar e manter rascunho</button>`;
    } else if (c.etapa === 'revisar') {
      const prontos = contagemProntos();
      const pendentes = c.itens.length - prontos;
      corpo = `
        <section class="captura-original" aria-labelledby="rotulo-texto-original">
          <p id="rotulo-texto-original" class="rotulo-campo">Texto original</p>
          <p class="captura-original__texto">${esc(c.texto)}</p>
          <p class="field-hint">Preservado para conferência; editar um item não altera este texto.</p>
        </section>
        <form id="form-revisao" class="form-captura" data-form="captura-revisao" novalidate>
          <ul class="captura-itens" aria-label="Itens interpretados">
            ${c.itens.map((item, idx) => renderItemCaptura(item, idx, c.itens.length)).join('')}
          </ul>
        </form>
        ${
          c.confirmarDescarte
            ? `<div class="captura-descarte" role="group" aria-label="Confirmar descarte da captura">
                <p>Descartar esta captura e todos os itens? Nada será gravado.</p>
                <div class="captura-descarte__acoes">
                  <button type="button" class="orbe-button orbe-button--secundario" data-action="cancelar-descarte">Cancelar</button>
                  <button type="button" class="orbe-button orbe-button--perigo" data-action="descartar-tudo">Descartar tudo</button>
                </div>
              </div>`
            : ''
        }
      `;
      rodape = `
        <button type="button" class="orbe-button orbe-button--perigo" data-action="descartar-captura" ${c.confirmarDescarte ? 'disabled' : ''}>Descartar captura</button>
        <div class="dialogo__rodape-acoes">
          <span class="field-hint" id="dica-confirmar-captura">${pendentes > 0 ? `${pendentes} ${pendentes === 1 ? 'item pendente não bloqueia os prontos e continua' : 'itens pendentes não bloqueiam os prontos e continuam'} no rascunho.` : 'Ao confirmar, os itens prontos são criados; o texto original permanece no histórico da captura.'}</span>
          <button type="submit" form="form-revisao" id="btn-confirmar-captura" class="orbe-button orbe-button--primario" ${prontos === 0 ? 'disabled' : ''}>${icone('check')} ${textoBotaoConfirmar(prontos)}</button>
        </div>
      `;
    } else {
      const criados = c.resultado || [];
      const pendentes = c.itens.length;
      corpo = `
        <div class="resultado-captura">
          <p class="resultado-captura__linha">${icone('check')} ${criados.length} ${criados.length === 1 ? 'item criado' : 'itens criados'}.</p>
          <ul class="lista-criados">
            ${criados
              .map(
                (item) =>
                  `<li><span class="orbe-badge">${icone(item.tipo === 'estudo' ? 'estudos' : 'tarefas')}<span>${item.tipo === 'estudo' ? 'Estudo' : 'Tarefa'}</span></span><span>${esc(item.titulo)}</span></li>`,
              )
              .join('')}
          </ul>
          ${
            pendentes > 0
              ? `<p class="aviso-pendencia" role="status"><span class="aviso-pendencia__linha">${icone('alerta')}<span>${pendentes} ${pendentes === 1 ? 'item pendente continua' : 'itens pendentes continuam'} no rascunho para revisão. Nada pendente foi gravado.</span></span></p>`
              : '<p class="field-hint">Rascunho concluído. Nenhum item ficou pendente.</p>'
          }
          <p class="field-hint">Texto original preservado para conferência: “${esc(c.texto)}”</p>
        </div>
      `;
      rodape = `
        <button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-captura">Fechar</button>
        <div class="dialogo__rodape-acoes">
          ${pendentes > 0 ? `<button type="button" class="orbe-button orbe-button--primario" data-action="revisar-pendentes">${icone('alerta')} Revisar pendentes</button>` : ''}
        </div>
      `;
    }

    dlg.setAttribute('aria-busy', c.etapa === 'interpretando' ? 'true' : 'false');
    dlg.innerHTML = `
      <div class="dialogo__cabecalho">
        <div>
          <p class="eyebrow">Captura · texto</p>
          <h2 id="captura-titulo" tabindex="-1">${titulo}</h2>
        </div>
        <button type="button" class="orbe-icon-button" data-action="fechar-captura" aria-label="Fechar captura">${icone('x')}</button>
      </div>
      <div class="dialogo__corpo">${corpo}</div>
      <div class="dialogo__rodape">${rodape}</div>
    `;
  }

  function resetCaptura() {
    const c = state.captura;
    if (c.timer) window.clearTimeout(c.timer);
    c.aberta = false;
    c.texto = '';
    c.etapa = 'escrever';
    c.itens = [];
    c.resultado = null;
    c.erro = null;
    c.erroValidacao = null;
    c.confirmarDescarte = false;
    c.timer = null;
    c.origem = null;
  }

  function focarOrigemCaptura(origem) {
    if (
      origem instanceof HTMLElement &&
      document.contains(origem) &&
      !origem.hasAttribute('disabled') &&
      origem.offsetParent !== null
    ) {
      origem.focus();
      return;
    }
    const botao = document.getElementById('btn-capturar');
    if (botao) botao.focus();
  }

  function abrirCaptura() {
    const dlg = document.getElementById('dialogo-captura');
    if (!dlg || dlg.open) return;
    const c = state.captura;
    const ativo = document.activeElement;
    c.origem =
      ativo instanceof HTMLElement && ativo !== document.body && ativo !== document.documentElement
        ? ativo
        : null;
    if (c.timer) {
      window.clearTimeout(c.timer);
      c.timer = null;
    }
    if (c.etapa === 'interpretando' || c.etapa === 'confirmado') {
      c.etapa = c.itens.length > 0 ? 'revisar' : 'escrever';
    }
    c.confirmarDescarte = false;
    c.aberta = true;
    renderCaptura();
    dlg.showModal();
    if (c.etapa === 'escrever') {
      focar('#captura-texto', dlg);
    } else if (c.etapa === 'revisar') {
      const campo = focar('.item-captura [data-captura-campo="titulo"]', dlg);
      if (!campo) focar('#captura-titulo', dlg);
      anunciar('Rascunho de captura recuperado.');
    }
  }

  function fecharCaptura() {
    const dlg = document.getElementById('dialogo-captura');
    const c = state.captura;
    if (!dlg || !dlg.open) return;
    const origem = c.origem;
    if (c.timer) {
      window.clearTimeout(c.timer);
      c.timer = null;
    }
    if (c.etapa === 'interpretando') {
      c.etapa = c.itens.length > 0 ? 'revisar' : 'escrever';
    }
    if (c.etapa === 'confirmado') {
      if (c.itens.length === 0) {
        resetCaptura();
      } else {
        c.etapa = 'revisar';
      }
    }
    c.confirmarDescarte = false;
    c.erroValidacao = null;
    c.aberta = false;
    c.origem = null;
    dlg.close();
    renderShell();
    focarOrigemCaptura(origem);
  }

  function descartarCapturaTudo() {
    const dlg = document.getElementById('dialogo-captura');
    const origem = state.captura.origem;
    resetCaptura();
    if (dlg && dlg.open) dlg.close();
    renderShell();
    mostrarToast('Captura descartada. Nada foi gravado.', { icone: 'trash' });
    focarOrigemCaptura(origem);
  }

  function interpretarCaptura() {
    const c = state.captura;
    const texto = c.texto.trim();
    if (!texto) {
      c.erroValidacao = 'Escreva uma frase para capturar.';
      renderCaptura();
      focar('#captura-texto', document.getElementById('dialogo-captura'));
      return;
    }
    c.erro = null;
    c.erroValidacao = null;
    c.etapa = 'interpretando';
    renderCaptura();
    focar('#captura-titulo', document.getElementById('dialogo-captura'));
    if (c.timer) window.clearTimeout(c.timer);
    c.timer = window.setTimeout(() => {
      c.timer = null;
      if (!c.aberta || c.etapa !== 'interpretando') return;
      if (state.cenario === 'erro') {
        c.etapa = 'escrever';
        c.erro = 'Não foi possível interpretar o texto. Verifique a conexão e tente novamente.';
        renderCaptura();
        focar('#captura-texto', document.getElementById('dialogo-captura'));
        return;
      }
      const itens = parsearCaptura(c.texto);
      if (itens.length === 0) {
        c.etapa = 'escrever';
        c.erro = 'Não encontramos itens nessa frase. Edite o texto ou descarte.';
        renderCaptura();
        focar('#captura-texto', document.getElementById('dialogo-captura'));
        return;
      }
      c.itens = itens;
      c.etapa = 'revisar';
      c.confirmarDescarte = false;
      renderCaptura();
      renderShell();
      const dlg = document.getElementById('dialogo-captura');
      focar('.item-captura [data-captura-campo="titulo"]', dlg) || focar('#captura-titulo', dlg);
      anunciar(`${itens.length} ${itens.length === 1 ? 'item interpretado' : 'itens interpretados'}. Revise antes de confirmar.`);
    }, 550);
  }

  function atualizarStatusItensCaptura() {
    const c = state.captura;
    c.itens.forEach((item) => {
      const li = document.querySelector(`.item-captura[data-item-id="${item.id}"]`);
      if (!li) return;
      const status = statusItemCaptura(item);
      const erros = errosCamposCaptura(item);
      li.dataset.status = status.chave;
      const badge = li.querySelector('[data-status-badge]');
      if (badge) {
        badge.className = `orbe-badge ${classeBadge(status.chave)}`;
        badge.innerHTML = `${icone(iconeStatus(status.chave))}<span data-status-rotulo>${esc(status.rotulo)}</span>`;
      }
      const aviso = li.querySelector('[data-status-aviso]');
      if (aviso) aviso.hidden = status.chave === 'pronto';
      const texto = li.querySelector('[data-status-texto]');
      if (texto) texto.textContent = status.motivo || '';
      const manter = li.querySelector('[data-action="manter-novo"]');
      if (manter) manter.hidden = status.chave !== 'duplicata';
      const confirmarInterp = li.querySelector('[data-action="confirmar-interpretacao"]');
      if (confirmarInterp) confirmarInterp.hidden = status.chave !== 'ambiguo';
      const camposEstudo = li.querySelector('.campos-estudo');
      if (camposEstudo) camposEstudo.hidden = item.tipo !== 'estudo';
      ['titulo', 'estimativa', 'refUrl'].forEach((campo) => {
        const erroEl = li.querySelector(`[data-erro-campo="${campo}"]`);
        const input = li.querySelector(`[data-captura-campo="${campo}"]`);
        const msg = erros[campo] || '';
        if (erroEl) {
          erroEl.textContent = msg;
          erroEl.hidden = !msg;
        }
        if (input) {
          if (msg) input.setAttribute('aria-invalid', 'true');
          else input.removeAttribute('aria-invalid');
        }
      });
    });
    const prontos = contagemProntos();
    const btn = document.getElementById('btn-confirmar-captura');
    if (btn) {
      btn.disabled = prontos === 0;
      btn.innerHTML = `${icone('check')} ${textoBotaoConfirmar(prontos)}`;
    }
    const dica = document.getElementById('dica-confirmar-captura');
    if (dica) {
      const pendentes = c.itens.length - prontos;
      dica.textContent =
        pendentes > 0
          ? `${pendentes} ${pendentes === 1 ? 'item pendente não bloqueia os prontos e continua' : 'itens pendentes não bloqueiam os prontos e continuam'} no rascunho.`
          : 'Ao confirmar, os itens prontos são criados; o texto original permanece no histórico da captura.';
    }
  }

  function confirmarCaptura() {
    const c = state.captura;
    const prontos = c.itens.filter((item) => statusItemCaptura(item).chave === 'pronto');
    if (prontos.length === 0) return;
    const criados = [];
    prontos.forEach((item) => {
      const titulo = item.titulo.trim();
      if (item.tipo === 'estudo') {
        state.estudos.push(
          estudo(
            novoId('e'),
            titulo,
            item.estimativa !== '' ? Number(item.estimativa) : null,
            null,
            item.refUrl.trim() || null,
            [],
            null,
            'na-fila',
          ),
        );
        criados.push({ tipo: 'estudo', titulo });
      } else {
        state.tarefas.push(tarefa(novoId('t'), titulo, 'aberta', 'hoje', false));
        criados.push({ tipo: 'tarefa', titulo });
      }
    });
    const idsProntos = new Set(prontos.map((item) => item.id));
    c.itens = c.itens.filter((item) => !idsProntos.has(item.id));
    c.resultado = criados;
    c.etapa = 'confirmado';
    c.confirmarDescarte = false;
    renderCaptura();
    renderShell();
    renderView();
    focar('#captura-titulo', document.getElementById('dialogo-captura'));
    anunciar(`${criados.length} ${criados.length === 1 ? 'item criado' : 'itens criados'}.`);
  }

  /* ------------------------------------------------------------------ *
   * Diálogo de sessão de estudo
   * ------------------------------------------------------------------ */

  function abrirDialogoSessao() {
    const f = state.foco;
    if (!f || f.contexto !== 'estudo') return;
    const dlg = document.getElementById('dialogo-sessao');
    if (!dlg || dlg.open) return;
    const duracaoMs = focoTempoMs();
    state.sessaoDialogo = {
      itemId: f.itemId,
      duracaoMs,
      statusAnterior: f.status,
    };
    // Congela a leitura do relógio enquanto o usuário revisa.
    f.baseMs = duracaoMs;
    f.status = 'pausada';
    renderShell();
    renderView();
    renderDialogoSessao();
    dlg.showModal();
    focar('#sessao-titulo', dlg);
  }

  function renderDialogoSessao() {
    const dlg = document.getElementById('dialogo-sessao');
    if (!dlg || !state.sessaoDialogo) return;
    const sd = state.sessaoDialogo;
    const item = state.estudos.find((e) => e.id === sd.itemId);
    if (!item) return;
    const sugestao = somarDias(HOJE_ISO, 7);
    const minutos = Math.floor(sd.duracaoMs / 60000);
    dlg.innerHTML = `
      <div class="dialogo__cabecalho">
        <div>
          <p class="eyebrow">Estudos · encerrar sessão</p>
          <h2 id="sessao-titulo" tabindex="-1">Revisar sessão de estudo</h2>
        </div>
        <button type="button" class="orbe-icon-button" data-action="cancelar-sessao" aria-label="Cancelar e voltar para a sessão">${icone('x')}</button>
      </div>
      <div class="dialogo__corpo">
        <p class="field-hint">O relógio está congelado enquanto você revisa. Cancelar retoma a sessão.</p>
        <div class="captura-original">
          <p class="section-title">${esc(item.titulo)}</p>
          <p class="sessao-estudo__timer" data-duracao-sessao>${formatarCronometro(sd.duracaoMs)}</p>
          <p class="field-hint">Tempo trabalhado, pausas descontadas: <strong data-duracao-min>${minutos} min</strong>.</p>
        </div>
        <form id="form-sessao" class="form-captura" data-form="sessao-estudo" novalidate>
          <div class="orbe-field">
            <label for="sessao-terminou">A tarefa terminou? (opcional)</label>
            <select id="sessao-terminou" name="terminou">
              <option value="nao-informar" selected>Não informar</option>
              <option value="sim">Sim — marcar item como concluído</option>
              <option value="nao">Não — continua na fila</option>
            </select>
          </div>
          <div class="orbe-field">
            <label for="sessao-dificuldade">Dificuldade (opcional)</label>
            <select id="sessao-dificuldade" name="dificuldade">
              <option value="nao-informar" selected>Não informar</option>
              <option value="tranquila">Tranquila</option>
              <option value="alguma">Alguma dificuldade</option>
              <option value="dificil">Difícil</option>
            </select>
          </div>
          <div class="orbe-field">
            <label for="sessao-revisao">Próxima revisão (opcional)</label>
            <input id="sessao-revisao" name="revisao" type="date" aria-describedby="dica-sessao-revisao" />
            <p id="dica-sessao-revisao" class="field-hint">Sugestão: ${formatarDataBR(sugestao)} (+7 dias). Deixe em branco para não alterar. Próxima revisão atual: ${item.proximaRevisao ? formatarDataBR(item.proximaRevisao) : 'Sem registro'}. Definir revisão não presume domínio.</p>
          </div>
          <p id="erro-sessao" class="orbe-alert" role="alert" hidden></p>
        </form>
      </div>
      <div class="dialogo__rodape">
        <button type="button" class="orbe-button orbe-button--secundario proto-demo" data-action="demo-20">${icone('clock')} Somar 20 min (demo)</button>
        <div class="dialogo__rodape-acoes">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="cancelar-sessao">Cancelar</button>
          <button type="submit" form="form-sessao" class="orbe-button orbe-button--primario">${icone('check')} Salvar e encerrar</button>
        </div>
      </div>
    `;
  }

  function cancelarSessao() {
    const dlg = document.getElementById('dialogo-sessao');
    const sd = state.sessaoDialogo;
    if (!sd) return;
    if (state.foco) {
      state.foco.status = sd.statusAnterior;
      if (sd.statusAnterior === 'ativo') state.foco.startedAt = performance.now();
    }
    state.sessaoDialogo = null;
    if (dlg && dlg.open) dlg.close();
    renderShell();
    renderView();
    focar('#btn-encerrar-sessao');
    anunciar('Revisão cancelada. A sessão de estudo foi retomada.');
  }

  function somarDemoVinteMinutos() {
    const f = state.foco;
    if (!f) return;
    f.baseMs += 20 * 60000;
    if (state.sessaoDialogo) {
      state.sessaoDialogo.duracaoMs += 20 * 60000;
      const dlg = document.getElementById('dialogo-sessao');
      const cron = dlg && dlg.querySelector('[data-duracao-sessao]');
      const min = dlg && dlg.querySelector('[data-duracao-min]');
      if (cron) cron.textContent = formatarCronometro(state.sessaoDialogo.duracaoMs);
      if (min) min.textContent = `${Math.floor(state.sessaoDialogo.duracaoMs / 60000)} min`;
      const erro = dlg && dlg.querySelector('#erro-sessao');
      if (erro) erro.hidden = true;
    }
    atualizarRelogios();
    anunciar('Mais 20 minutos adicionados à demonstração.');
  }

  function salvarSessao(form) {
    const sd = state.sessaoDialogo;
    if (!sd) return;
    const dlg = document.getElementById('dialogo-sessao');
    const erroEl = dlg ? dlg.querySelector('#erro-sessao') : null;
    const duracaoMin = Math.floor(sd.duracaoMs / 60000);
    if (duracaoMin < 1) {
      if (erroEl) {
        erroEl.innerHTML = `${icone('alerta')}<span>A sessão ainda não completou 1 minuto. Continue estudando ou use “Somar 20 min (demo)” para demonstrar.</span>`;
        erroEl.hidden = false;
      }
      const demo = dlg && dlg.querySelector('[data-action="demo-20"]');
      if (demo) demo.focus();
      return;
    }
    const item = state.estudos.find((e) => e.id === sd.itemId);
    if (!item) {
      cancelarSessao();
      return;
    }
    const terminou = form.querySelector('[name="terminou"]').value;
    const revisao = form.querySelector('[name="revisao"]').value;
    item.sessoes.push({ data: HOJE_ISO, min: duracaoMin });
    state.indicadores.focoMin = (Number(state.indicadores.focoMin) || 0) + duracaoMin;
    if (revisao) item.proximaRevisao = revisao;
    if (terminou === 'sim') item.status = 'concluido';
    state.foco = null;
    state.sessaoDialogo = null;
    if (dlg && dlg.open) dlg.close();
    renderAll();
    focar('#conteudo h1');
    mostrarToast(`Sessão de ${duracaoMin} min registrada em “${item.titulo}”.`, { icone: 'check' });
  }

  /* ------------------------------------------------------------------ *
   * Diálogo de conflito de foco
   * ------------------------------------------------------------------ */

  function abrirDialogoFoco(itemId, tipo) {
    state.focoDialogo = { itemId, tipo };
    const dlg = document.getElementById('dialogo-foco');
    if (!dlg || dlg.open) return;
    renderDialogoFoco();
    dlg.showModal();
    focar('#foco-titulo', dlg);
  }

  function renderDialogoFoco() {
    const dlg = document.getElementById('dialogo-foco');
    const fd = state.focoDialogo;
    if (!dlg || !fd) return;
    const item = state.estudos.find((e) => e.id === fd.itemId);
    const atual = state.foco;
    if (!item || !atual) {
      dlg.close();
      return;
    }
    if (fd.tipo === 'estudo-ocupado') {
      dlg.innerHTML = `
        <div class="dialogo__cabecalho">
          <div>
            <p class="eyebrow">Estudos · foco em andamento</p>
            <h2 id="foco-titulo" tabindex="-1">Já existe uma sessão de estudo em andamento</h2>
          </div>
          <button type="button" class="orbe-icon-button" data-action="fechar-dialogo-foco" aria-label="Fechar">${icone('x')}</button>
        </div>
        <div class="dialogo__corpo">
          <p class="section-hint">“${esc(atual.titulo)}” está em foco. Encerre essa sessão antes de iniciar outra; o Orbe mantém uma sessão de estudo por vez.</p>
        </div>
        <div class="dialogo__rodape">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-dialogo-foco">Continuar na atual</button>
          <div class="dialogo__rodape-acoes">
            <button type="button" class="orbe-button orbe-button--primario" data-action="ir-sessao-dialogo">${icone('play')} Ir para a sessão</button>
          </div>
        </div>
      `;
    } else if (fd.tipo === 'iniciar-estudo') {
      dlg.innerHTML = `
        <div class="dialogo__cabecalho">
          <div>
            <p class="eyebrow">Estudos · iniciar sessão</p>
            <h2 id="foco-titulo" tabindex="-1">Iniciar sessão de estudo</h2>
          </div>
          <button type="button" class="orbe-icon-button" data-action="fechar-dialogo-foco" aria-label="Fechar">${icone('x')}</button>
        </div>
        <div class="dialogo__corpo">
          <p class="section-hint">“${esc(item.titulo)}” será a sessão atual. Estimativa: ${item.estimativaMin ? `${item.estimativaMin} min` : 'Sem registro'}. ${item.refUrl ? 'A referência externa está disponível e abre em nova aba.' : 'Sem referência externa registrada.'}</p>
        </div>
        <div class="dialogo__rodape">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-dialogo-foco">Cancelar</button>
          <div class="dialogo__rodape-acoes">
            <button type="button" class="orbe-button orbe-button--primario" data-action="confirmar-troca-foco">${icone('play')} Iniciar sessão</button>
          </div>
        </div>
      `;
    } else {
      dlg.innerHTML = `
        <div class="dialogo__cabecalho">
          <div>
            <p class="eyebrow">Foco em andamento</p>
            <h2 id="foco-titulo" tabindex="-1">Já existe um foco em andamento</h2>
          </div>
          <button type="button" class="orbe-icon-button" data-action="fechar-dialogo-foco" aria-label="Fechar">${icone('x')}</button>
        </div>
        <div class="dialogo__corpo">
          <p class="section-hint">“${esc(atual.titulo)}” está em foco agora. Para iniciar uma sessão de estudo em “${esc(item.titulo)}”, encerre o foco atual — a tarefa continua aberta — ou continue no foco atual.</p>
        </div>
        <div class="dialogo__rodape">
          <button type="button" class="orbe-button orbe-button--secundario" data-action="fechar-dialogo-foco">Continuar foco atual</button>
          <div class="dialogo__rodape-acoes">
            <button type="button" class="orbe-button orbe-button--primario" data-action="confirmar-troca-foco">Encerrar foco e iniciar estudo</button>
          </div>
        </div>
      `;
    }
  }

  function fecharDialogoFoco() {
    const dlg = document.getElementById('dialogo-foco');
    state.focoDialogo = null;
    if (dlg && dlg.open) dlg.close();
  }

  function confirmarTrocaFoco() {
    const fd = state.focoDialogo;
    if (!fd) return;
    const item = state.estudos.find((e) => e.id === fd.itemId);
    if (!item) {
      fecharDialogoFoco();
      return;
    }
    if (state.foco && state.foco.contexto === 'tarefa') {
      // Foco de tarefa: encerrar sem concluir a tarefa e iniciar estudo.
      state.foco = null;
    }
    state.foco = {
      contexto: 'estudo',
      itemId: item.id,
      titulo: item.titulo,
      status: 'ativo',
      baseMs: 0,
      startedAt: performance.now(),
    };
    fecharDialogoFoco();
    renderAll();
    focar('#titulo-sessao-estudo');
    anunciar(`Sessão de estudo iniciada em “${item.titulo}”.`);
  }

  /* ------------------------------------------------------------------ *
   * Ações de Estudos
   * ------------------------------------------------------------------ */

  function iniciarSessaoEstudo(itemId) {
    const item = state.estudos.find((e) => e.id === itemId);
    if (!item || item.status === 'concluido') return;
    const f = state.foco;
    if (f) {
      if (f.contexto === 'estudo') {
        if (f.itemId === itemId) {
          focar('#titulo-sessao-estudo');
          return;
        }
        abrirDialogoFoco(itemId, 'estudo-ocupado');
        return;
      }
      abrirDialogoFoco(itemId, 'trocar');
      return;
    }
    state.foco = {
      contexto: 'estudo',
      itemId: item.id,
      titulo: item.titulo,
      status: 'ativo',
      baseMs: 0,
      startedAt: performance.now(),
    };
    renderAll();
    focar('#titulo-sessao-estudo');
    anunciar(`Sessão de estudo iniciada em “${item.titulo}”.`);
  }

  function moverEstudo(itemId, direcao) {
    const indice = state.estudos.findIndex((e) => e.id === itemId);
    const destino = indice + direcao;
    if (indice < 0 || destino < 0 || destino >= state.estudos.length) return;
    const [item] = state.estudos.splice(indice, 1);
    state.estudos.splice(destino, 0, item);
    renderView();
    const seletorDirecao = `[data-action="mover-estudo"][data-id="${item.id}"][data-dir="${direcao}"]`;
    let botaoFoco = document.querySelector(seletorDirecao);
    if (!botaoFoco || botaoFoco.disabled) {
      const oposto = document.querySelector(
        `[data-action="mover-estudo"][data-id="${item.id}"][data-dir="${direcao * -1}"]`,
      );
      if (oposto && !oposto.disabled) botaoFoco = oposto;
    }
    if (botaoFoco && !botaoFoco.disabled) botaoFoco.focus();
    else focar(`#estudo-titulo-${item.id}`);
    anunciar(`“${item.titulo}” movido para a posição ${destino + 1} de ${state.estudos.length}.`);
  }

  function removerEstudoItem(itemId) {
    const indice = state.estudos.findIndex((e) => e.id === itemId);
    if (indice < 0) return;
    const [removido] = state.estudos.splice(indice, 1);
    state.removerEstudoId = null;
    if (state.foco && state.foco.contexto === 'estudo' && state.foco.itemId === itemId) {
      state.foco = null;
    }
    renderAll();
    focar('#titulo-fila-estudos');
    acaoDesfazer = () => {
      state.estudos.splice(indice, 0, removido);
      renderAll();
      focar(`#estudo-titulo-${removido.id}`);
    };
    mostrarToast(`“${removido.titulo}” removido da fila.`, { icone: 'trash', acao: 'Desfazer' });
  }

  function pedirRemocaoEstudo(itemId) {
    const item = state.estudos.find((e) => e.id === itemId);
    if (!item) return;
    if (item.sessoes.length === 0) {
      removerEstudoItem(itemId);
      return;
    }
    state.removerEstudoId = itemId;
    renderView();
    const confirmacao = document.querySelector(`#estudo-item-${itemId} .confirmacao-remocao`);
    if (confirmacao) {
      const cancelar = confirmacao.querySelector('[data-action="cancelar-remocao-estudo"]');
      if (cancelar) cancelar.focus();
    }
  }

  function cancelarRemocaoEstudo(itemId) {
    state.removerEstudoId = null;
    renderView();
    const item = state.estudos.find((e) => e.id === itemId);
    if (item) {
      const botao = document.querySelector(`#estudo-item-${itemId} [data-action="pedir-remocao-estudo"]`);
      if (botao) botao.focus();
    }
  }

  function confirmarRemocaoEstudo(itemId) {
    removerEstudoItem(itemId);
  }

  function adicionarEstudo(form) {
    const tituloEl = form.querySelector('#estudo-titulo');
    const estimativaEl = form.querySelector('#estudo-estimativa');
    const revisaoEl = form.querySelector('#estudo-revisao');
    const refEl = form.querySelector('#estudo-referencia');
    const erroEl = form.querySelector('#erro-estudo');
    const descricoesBase = new Map([
      [tituloEl, 'dica-estudo-titulo'],
      [estimativaEl, 'dica-estudo-opcionais'],
      [refEl, 'dica-estudo-opcionais'],
    ]);
    [tituloEl, estimativaEl, refEl].forEach((el) => {
      el.removeAttribute('aria-invalid');
      el.setAttribute('aria-describedby', descricoesBase.get(el));
    });
    const erros = [];
    const titulo = tituloEl.value.trim();
    const estimativaRaw = estimativaEl.value.trim();
    const refUrl = refEl.value.trim();
    const revisao = revisaoEl.value;
    if (!titulo) {
      erros.push({ el: tituloEl, msg: 'Informe o título do item de estudo.' });
    } else if (titulo.length > 200) {
      erros.push({ el: tituloEl, msg: 'O título deve ter no máximo 200 caracteres.' });
    }
    if (estimativaRaw) {
      const n = Number(estimativaRaw);
      if (!Number.isInteger(n) || n <= 0 || n > 1440) {
        erros.push({ el: estimativaEl, msg: 'Informe uma duração inteira em minutos entre 1 e 1440.' });
      }
    }
    if (refUrl) {
      try {
        const u = new URL(refUrl);
        if (u.protocol !== 'http:' && u.protocol !== 'https:') throw new Error('protocolo');
      } catch {
        erros.push({ el: refEl, msg: 'Informe uma URL http(s) válida ou deixe em branco.' });
      }
    }
    if (erros.length > 0) {
      erros.forEach((erro) => {
        erro.el.setAttribute('aria-invalid', 'true');
        const base = erro.el.getAttribute('aria-describedby') || '';
        if (!base.split(/\s+/).includes('erro-estudo')) {
          erro.el.setAttribute('aria-describedby', `${base} erro-estudo`.trim());
        }
      });
      erroEl.innerHTML = `${icone('alerta')}<span>${erros.map((e) => esc(e.msg)).join(' ')}</span>`;
      erroEl.hidden = false;
      erros[0].el.focus();
      return;
    }
    erroEl.hidden = true;
    erroEl.innerHTML = '';
    state.estudos.push(
      estudo(novoId('e'), titulo, estimativaRaw ? Number(estimativaRaw) : null, null, refUrl || null, [], revisao || null, 'na-fila'),
    );
    renderShell();
    renderView();
    focar('#estudo-titulo');
    anunciar(`Item “${titulo}” adicionado à fila de estudos.`);
  }

  function focarFormEstudo() {
    const campo = document.getElementById('estudo-titulo');
    if (!campo) return;
    campo.scrollIntoView({ block: 'center', behavior: 'smooth' });
    campo.focus();
  }

  /* ------------------------------------------------------------------ *
   * Ações de Hoje
   * ------------------------------------------------------------------ */

  function adicionarCompromisso(form) {
    const tituloEl = form.querySelector('#compromisso-titulo');
    const inicioEl = form.querySelector('#compromisso-inicio');
    const fimEl = form.querySelector('#compromisso-fim');
    const erroEl = form.querySelector('#erro-compromisso');
    [tituloEl, inicioEl, fimEl].forEach((el) => {
      el.removeAttribute('aria-invalid');
      el.removeAttribute('aria-describedby');
    });
    const erros = [];
    const titulo = tituloEl.value.trim();
    const inicio = inicioEl.value;
    const fim = fimEl.value;
    if (!titulo) erros.push({ el: tituloEl, msg: 'Informe o título do compromisso.' });
    else if (titulo.length > 120) erros.push({ el: tituloEl, msg: 'O título deve ter no máximo 120 caracteres.' });
    if (!inicio) erros.push({ el: inicioEl, msg: 'Informe o horário de início.' });
    if (inicio && fim && paraMinutos(fim) <= paraMinutos(inicio)) {
      erros.push({ el: fimEl, msg: 'O fim deve ser posterior ao início.' });
    }
    if (erros.length > 0) {
      erros.forEach((erro) => {
        erro.el.setAttribute('aria-invalid', 'true');
        erro.el.setAttribute('aria-describedby', 'erro-compromisso');
      });
      erroEl.innerHTML = `${icone('alerta')}<span>${erros.map((e) => esc(e.msg)).join(' ')}</span>`;
      erroEl.hidden = false;
      erros[0].el.focus();
      return;
    }
    erroEl.hidden = true;
    erroEl.innerHTML = '';
    state.compromissos.push({ id: novoId('c'), titulo, inicio, fim: fim || null });
    state.compromissos.sort((a, b) => a.inicio.localeCompare(b.inicio));
    renderShell();
    renderView();
    focar('#compromisso-titulo');
    anunciar(`Compromisso “${titulo}” adicionado.`);
  }

  function removerCompromisso(id) {
    const indice = state.compromissos.findIndex((c) => c.id === id);
    if (indice < 0) return;
    const [removido] = state.compromissos.splice(indice, 1);
    renderView();
    acaoDesfazer = () => {
      state.compromissos.push(removido);
      state.compromissos.sort((a, b) => a.inicio.localeCompare(b.inicio));
      renderAll();
      focar('#titulo-agenda');
    };
    mostrarToast(`Compromisso “${removido.titulo}” removido.`, { icone: 'trash', acao: 'Desfazer' });
  }

  function focarFormCompromisso() {
    const campo = document.getElementById('compromisso-titulo');
    if (!campo) return;
    campo.scrollIntoView({ block: 'center', behavior: 'smooth' });
    campo.focus();
  }

  function iniciarFocoTarefa(id) {
    const t = state.tarefas.find((x) => x.id === id);
    if (!t || state.foco) return;
    state.foco = {
      contexto: 'tarefa',
      titulo: t.titulo,
      status: 'ativo',
      baseMs: 0,
      startedAt: performance.now(),
    };
    renderAll();
    const botao = document.querySelector('[data-action="ir-foco"]');
    if (botao) botao.focus();
    anunciar(`Foco iniciado em “${t.titulo}”.`);
  }

  /* ------------------------------------------------------------------ *
   * Eventos
   * ------------------------------------------------------------------ */

  function trocarView(view) {
    state.view = view;
    renderShell();
    renderView();
    window.scrollTo({ top: 0, behavior: 'auto' });
    focar('#conteudo h1');
  }

  document.addEventListener('click', (evento) => {
    const botao = evento.target.closest('[data-action]');
    if (!botao) return;
    const acao = botao.dataset.action;

    if (acao === 'abrir-captura') {
      evento.preventDefault();
      abrirCaptura();
    } else if (acao === 'fechar-captura') {
      evento.preventDefault();
      fecharCaptura();
    } else if (acao === 'ir') {
      evento.preventDefault();
      trocarView(botao.dataset.view);
    } else if (acao === 'ir-foco') {
      evento.preventDefault();
      trocarView(botao.dataset.view);
    } else if (acao === 'sair') {
      evento.preventDefault();
      mostrarToast('Protótipo: login e logout ficam fora do recorte.', { icone: 'info' });
    } else if (acao === 'alternar-descoberta') {
      evento.preventDefault();
      state.descobertaAberta = !state.descobertaAberta;
      renderView();
      focar('[data-action="alternar-descoberta"]');
    } else if (acao === 'remover-compromisso') {
      evento.preventDefault();
      removerCompromisso(botao.dataset.id);
    } else if (acao === 'desfazer') {
      evento.preventDefault();
      const fn = acaoDesfazer;
      esconderToast();
      if (typeof fn === 'function') fn();
    } else if (acao === 'tentar-novamente') {
      evento.preventDefault();
      aplicarCenario('com-dados');
      mostrarToast('Dados atualizados.', { icone: 'refresh' });
      focar('#conteudo h1');
    } else if (acao === 'iniciar-foco-tarefa') {
      evento.preventDefault();
      iniciarFocoTarefa(botao.dataset.id);
    } else if (acao === 'alternar-pausa') {
      evento.preventDefault();
      pausarOuRetomarFoco();
    } else if (acao === 'encerrar-foco-tarefa') {
      evento.preventDefault();
      encerrarFocoTarefa();
    } else if (acao === 'encerrar-sessao') {
      evento.preventDefault();
      abrirDialogoSessao();
    } else if (acao === 'demo-20') {
      evento.preventDefault();
      somarDemoVinteMinutos();
    } else if (acao === 'cancelar-sessao') {
      evento.preventDefault();
      cancelarSessao();
    } else if (acao === 'fechar-sessao-dialogo') {
      evento.preventDefault();
      cancelarSessao();
    } else if (acao === 'fechar-dialogo-foco') {
      evento.preventDefault();
      fecharDialogoFoco();
    } else if (acao === 'confirmar-troca-foco') {
      evento.preventDefault();
      confirmarTrocaFoco();
    } else if (acao === 'ir-sessao-dialogo') {
      evento.preventDefault();
      fecharDialogoFoco();
      trocarView('estudos');
    } else if (acao === 'iniciar-estudo') {
      evento.preventDefault();
      iniciarSessaoEstudo(botao.dataset.id);
    } else if (acao === 'ir-sessao') {
      evento.preventDefault();
      focar('#titulo-sessao-estudo');
    } else if (acao === 'mover-estudo') {
      evento.preventDefault();
      moverEstudo(botao.dataset.id, Number(botao.dataset.dir));
    } else if (acao === 'pedir-remocao-estudo') {
      evento.preventDefault();
      pedirRemocaoEstudo(botao.dataset.id);
    } else if (acao === 'cancelar-remocao-estudo') {
      evento.preventDefault();
      cancelarRemocaoEstudo(botao.dataset.id);
    } else if (acao === 'confirmar-remocao-estudo') {
      evento.preventDefault();
      confirmarRemocaoEstudo(botao.dataset.id);
    } else if (acao === 'reabrir-estudo') {
      evento.preventDefault();
      const item = state.estudos.find((e) => e.id === botao.dataset.id);
      if (item) {
        item.status = 'na-fila';
        renderView();
        focar(`#estudo-titulo-${item.id}`);
        anunciar(`“${item.titulo}” voltou para a fila.`);
      }
    } else if (acao === 'alternar-sessoes') {
      evento.preventDefault();
      const id = botao.dataset.id;
      if (state.sessoesAbertas.has(id)) state.sessoesAbertas.delete(id);
      else state.sessoesAbertas.add(id);
      renderView();
      const item = state.estudos.find((e) => e.id === id);
      const seletor = `#estudo-item-${id} [data-action="alternar-sessoes"]`;
      const botaoFoco = document.querySelector(seletor);
      if (botaoFoco) botaoFoco.focus();
      else if (item) focar(`#estudo-titulo-${item.id}`);
    } else if (acao === 'exemplo') {
      evento.preventDefault();
      const exemplo = botao.dataset.exemplo || '';
      state.captura.texto = exemplo;
      state.captura.erro = null;
      state.captura.erroValidacao = null;
      renderCaptura();
      renderShell();
      focar('#captura-texto', document.getElementById('dialogo-captura'));
    } else if (acao === 'descartar-captura') {
      evento.preventDefault();
      state.captura.confirmarDescarte = true;
      renderCaptura();
      focar('[data-action="cancelar-descarte"]', document.getElementById('dialogo-captura'));
    } else if (acao === 'cancelar-descarte') {
      evento.preventDefault();
      state.captura.confirmarDescarte = false;
      renderCaptura();
      focar('[data-action="descartar-captura"]', document.getElementById('dialogo-captura'));
    } else if (acao === 'descartar-tudo') {
      evento.preventDefault();
      descartarCapturaTudo();
    } else if (acao === 'manter-novo' || acao === 'confirmar-interpretacao') {
      evento.preventDefault();
      const item = state.captura.itens.find((i) => i.id === botao.dataset.itemId);
      if (!item) return;
      if (acao === 'manter-novo') item.forcarNovo = true;
      else item.ambiguidadeResolvida = true;
      atualizarStatusItensCaptura();
      renderShell();
      const proximoCampo = document.querySelector(
        `.item-captura[data-item-id="${item.id}"] [data-captura-campo="titulo"]`,
      );
      if (proximoCampo) proximoCampo.focus();
      anunciar('Status do item atualizado.');
    } else if (acao === 'descartar-item') {
      evento.preventDefault();
      const id = botao.dataset.itemId;
      const c = state.captura;
      c.itens = c.itens.filter((i) => i.id !== id);
      if (c.itens.length === 0) {
        c.etapa = 'escrever';
        c.erro = 'Todos os itens foram descartados. Ajuste o texto ou descarte a captura.';
        renderCaptura();
        renderShell();
        focar('#captura-texto', document.getElementById('dialogo-captura'));
        return;
      }
      renderCaptura();
      renderShell();
      const dlg = document.getElementById('dialogo-captura');
      focar('.item-captura [data-captura-campo="titulo"]', dlg) || focar('#captura-titulo', dlg);
      anunciar('Item descartado. Nada foi gravado.');
    } else if (acao === 'revisar-pendentes') {
      evento.preventDefault();
      state.captura.etapa = 'revisar';
      renderCaptura();
      const dlg = document.getElementById('dialogo-captura');
      focar('.item-captura [data-captura-campo="titulo"]', dlg) || focar('#captura-titulo', dlg);
    } else if (acao === 'focar-form-compromisso') {
      evento.preventDefault();
      focarFormCompromisso();
    } else if (acao === 'focar-form-estudo') {
      evento.preventDefault();
      focarFormEstudo();
    }
  });

  document.addEventListener('submit', (evento) => {
    const form = evento.target;
    if (!(form instanceof HTMLFormElement) || !form.dataset.form) return;
    evento.preventDefault();
    const tipo = form.dataset.form;
    if (tipo === 'captura-texto') interpretarCaptura();
    else if (tipo === 'captura-revisao') confirmarCaptura();
    else if (tipo === 'compromisso') adicionarCompromisso(form);
    else if (tipo === 'estudo') adicionarEstudo(form);
    else if (tipo === 'sessao-estudo') salvarSessao(form);
  });

  document.addEventListener('input', (evento) => {
    const alvo = evento.target;
    if (!(alvo instanceof HTMLElement)) return;
    if (alvo.id === 'captura-texto') {
      state.captura.texto = alvo.value;
      if (state.captura.erro || state.captura.erroValidacao) {
        state.captura.erro = null;
        state.captura.erroValidacao = null;
        alvo.removeAttribute('aria-invalid');
        alvo.setAttribute('aria-describedby', 'captura-dica');
        const dlg = document.getElementById('dialogo-captura');
        if (dlg) {
          dlg.querySelectorAll('[data-alerta-captura]').forEach((el) => el.remove());
          const botaoInterpretar = dlg.querySelector('button[form="form-captura"]');
          if (botaoInterpretar) botaoInterpretar.innerHTML = `${icone('check')} Interpretar`;
        }
      }
      renderShell();
      return;
    }
    const campo = alvo.dataset.capturaCampo;
    const itemId = alvo.dataset.itemId;
    if (campo && itemId) {
      const item = state.captura.itens.find((i) => i.id === itemId);
      if (!item) return;
      item[campo] = alvo.value;
      atualizarStatusItensCaptura();
    }
  });

  document.addEventListener('change', (evento) => {
    const alvo = evento.target;
    if (!(alvo instanceof HTMLElement)) return;
    if (alvo.id === 'cenario-select') {
      aplicarCenario(alvo.value);
      return;
    }
    const campo = alvo.dataset.capturaCampo;
    const itemId = alvo.dataset.itemId;
    if (campo && itemId) {
      const item = state.captura.itens.find((i) => i.id === itemId);
      if (!item) return;
      item[campo] = alvo.value;
      atualizarStatusItensCaptura();
      if (campo === 'tipo') {
        const dlg = document.getElementById('dialogo-captura');
        const select = dlg && dlg.querySelector(`[data-captura-campo="tipo"][data-item-id="${itemId}"]`);
        if (select) select.focus();
      }
    }
  });

  document.addEventListener('keydown', (evento) => {
    const dlgCaptura = document.getElementById('dialogo-captura');
    if (evento.key === 'Enter' && (evento.ctrlKey || evento.metaKey)) {
      if (dlgCaptura && dlgCaptura.open) {
        if (state.captura.etapa === 'escrever') {
          evento.preventDefault();
          interpretarCaptura();
        } else if (state.captura.etapa === 'revisar') {
          evento.preventDefault();
          confirmarCaptura();
        }
      }
      return;
    }
    if (evento.key.toLowerCase() !== 'c' || evento.ctrlKey || evento.metaKey || evento.altKey) return;
    const alvo = evento.target;
    if (alvo instanceof HTMLElement) {
      const editavel = alvo.closest('input, textarea, select, [contenteditable="true"]');
      if (editavel) return;
    }
    if (document.querySelector('dialog[open]')) return;
    evento.preventDefault();
    abrirCaptura();
  });

  const dialogoCaptura = document.getElementById('dialogo-captura');
  if (dialogoCaptura) {
    dialogoCaptura.addEventListener('cancel', (evento) => {
      evento.preventDefault();
      fecharCaptura();
    });
  }
  const dialogoSessao = document.getElementById('dialogo-sessao');
  if (dialogoSessao) {
    dialogoSessao.addEventListener('cancel', (evento) => {
      evento.preventDefault();
      cancelarSessao();
    });
  }
  const dialogoFoco = document.getElementById('dialogo-foco');
  if (dialogoFoco) {
    dialogoFoco.addEventListener('cancel', (evento) => {
      evento.preventDefault();
      fecharDialogoFoco();
    });
  }

  /* ------------------------------------------------------------------ *
   * Inicialização
   * ------------------------------------------------------------------ */

  window.setInterval(atualizarRelogios, 1000);
  aplicarCenario('com-dados');
})();
