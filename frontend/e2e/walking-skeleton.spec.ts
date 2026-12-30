import { execFileSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

function exigirEnv(valor: string | undefined, nome: string): string {
  if (valor === undefined) {
    throw new Error(
      `Variável ${nome} ausente; rode o fluxo pelo script (npm run e2e / scripts/e2e.mjs).`,
    );
  }
  return valor;
}

const usuario = exigirEnv(process.env.ORBE_E2E_USER, 'ORBE_E2E_USER');
const senha = exigirEnv(process.env.ORBE_E2E_PASSWORD, 'ORBE_E2E_PASSWORD');
const senhaBanco = exigirEnv(process.env.ORBE_E2E_DB_PASSWORD, 'ORBE_E2E_DB_PASSWORD');

function executarSql(sql: string) {
  execFileSync(
    'docker',
    ['exec', 'orbe-e2e-pg', 'psql', '-U', 'orbe', '-d', 'orbe', '-v', 'ON_ERROR_STOP=1', '-c', sql],
    {
      env: { ...process.env, PGPASSWORD: senhaBanco },
      stdio: 'ignore',
    },
  );
}

function limparBanco() {
  executarSql(
    'TRUNCATE TABLE intervalos_sessao, sessoes_foco, study_sessoes, study_itens, tarefas, today_compromissos, capture_itens_criados, capture_confirmacoes, capture_itens, capture_capturas RESTART IDENTITY CASCADE',
  );
}

function semearTarefa(titulo: string) {
  const id = randomUUID();
  const agora = new Date().toISOString();
  const tituloSql = titulo.replace(/'/g, "''");
  executarSql(
    `INSERT INTO tarefas (id, titulo, status, criada_em, atualizada_em, versao) VALUES ('${id}', '${tituloSql}', 'aberta', '${agora}', '${agora}', 0)`,
  );
}

async function verificarAlvo(locator: import('@playwright/test').Locator, contexto: string) {
  const caixa = await locator.boundingBox();
  expect(caixa?.width ?? 0, `largura do alvo (${contexto})`).toBeGreaterThanOrEqual(44);
  expect(caixa?.height ?? 0, `altura do alvo (${contexto})`).toBeGreaterThanOrEqual(44);
}

async function verificarSemOverflowNoDialogo(page: Page, contexto: string) {
  const semOverflow = await page.evaluate(() => {
    const dialogo = document.querySelector('dialog[open]');
    return dialogo !== null && dialogo.scrollWidth <= dialogo.clientWidth + 1;
  });
  expect(semOverflow, `overflow no diálogo (${contexto})`).toBe(true);
}

async function verificarAxe(page: Page, contexto: string) {
  const resultado = await new AxeBuilder({ page }).analyze();
  expect(resultado.violations, `axe (${contexto})`).toEqual([]);
}

async function verificarSemOverflow(page: Page, contexto: string) {
  const temOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > document.documentElement.clientWidth,
  );
  expect(temOverflow, `overflow horizontal (${contexto})`).toBe(false);
}

async function entrar(page: Page) {
  await page.goto('/');
  await expect(page).toHaveURL(/\/login$/);
  await page.getByLabel('Usuário', { exact: true }).fill(usuario);
  await page.getByLabel('Senha', { exact: true }).fill(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
}

function diaLocalSaoPaulo(): string {
  const partes = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Sao_Paulo',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date());
  const ano = partes.find((parte) => parte.type === 'year')?.value;
  const mes = partes.find((parte) => parte.type === 'month')?.value;
  const dia = partes.find((parte) => parte.type === 'day')?.value;
  if (ano === undefined || mes === undefined || dia === undefined) {
    throw new Error('Não foi possível calcular o dia local de São Paulo.');
  }
  return `${ano}-${mes}-${dia}`;
}

function adicionarDias(diaIso: string, dias: number): string {
  const [ano, mes, dia] = diaIso.split('-').map(Number);
  if (ano === undefined || mes === undefined || dia === undefined) {
    throw new Error(`Dia inválido: ${diaIso}`);
  }
  return new Date(Date.UTC(ano, mes - 1, dia + dias)).toISOString().slice(0, 10);
}

function ajustarFocoAbertoParaMinutosAtras(minutos: number) {
  const inicio = new Date(Date.now() - minutos * 60_000).toISOString();
  executarSql(
    `UPDATE sessoes_foco SET iniciada_em = '${inicio}' WHERE status <> 'encerrada'; ` +
      `UPDATE intervalos_sessao SET inicio_em = '${inicio}' WHERE fim_em IS NULL AND tipo = 'trabalho' AND sessao_id IN (SELECT id FROM sessoes_foco WHERE status <> 'encerrada');`,
  );
}

function dataBrDeIso(iso: string): string {
  const [ano, mes, dia] = iso.split('-');
  return `${dia}/${mes}/${ano}`;
}

function minutosLocaisAgora(): number {
  const partes = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'America/Sao_Paulo',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(new Date());
  const hora = Number(partes.find((parte) => parte.type === 'hour')?.value);
  const minuto = Number(partes.find((parte) => parte.type === 'minute')?.value);
  return hora * 60 + minuto;
}

function horaDeMinutos(minutos: number): string {
  return `${String(Math.floor(minutos / 60)).padStart(2, '0')}:${String(minutos % 60).padStart(2, '0')}`;
}

function textoMinutos(totalMinutos: number): string {
  const horas = Math.floor(totalMinutos / 60);
  const minutos = totalMinutos % 60;
  if (horas === 0) return `${minutos} min`;
  if (minutos === 0) return `${horas} h`;
  return `${horas} h ${minutos} min`;
}

function semearEvidenciaDeFoco() {
  const hoje = diaLocalSaoPaulo();
  const tarefaAberta = randomUUID();
  const tarefaConcluida = randomUUID();
  const sql: string[] = [];

  sql.push(
    `INSERT INTO tarefas (id, titulo, status, criada_em, atualizada_em, versao) VALUES ('${tarefaAberta}', 'Estudar para prova', 'aberta', '${adicionarDias(hoje, -20)}T09:00:00-03:00', '${adicionarDias(hoje, -20)}T09:00:00-03:00', 0)`,
    `INSERT INTO tarefas (id, titulo, status, criada_em, atualizada_em, versao) VALUES ('${tarefaConcluida}', 'Enviar relatório', 'concluida', '${hoje}T09:00:00-03:00', '${hoje}T11:30:00-03:00', 1)`,
  );

  const inserirSessao = (dia: string, inicio: string, fim: string) => {
    const sessaoId = randomUUID();
    const intervaloId = randomUUID();
    sql.push(
      `INSERT INTO sessoes_foco (id, tarefa_id, status, iniciada_em, encerrada_em, versao) VALUES ('${sessaoId}', '${tarefaAberta}', 'encerrada', '${dia}T${inicio}:00-03:00', '${dia}T${fim}:00-03:00', 1)`,
      `INSERT INTO intervalos_sessao (id, sessao_id, sequencia, tipo, inicio_em, fim_em) VALUES ('${intervaloId}', '${sessaoId}', 0, 'trabalho', '${dia}T${inicio}:00-03:00', '${dia}T${fim}:00-03:00')`,
    );
  };

  for (let i = 0; i < 4; i++) {
    inserirSessao(adicionarDias(hoje, -(i + 1)), '10:00', '11:00');
    inserirSessao(adicionarDias(hoje, -(8 + i)), '10:00', '10:30');
  }
  inserirSessao(hoje, '00:10', '00:30');
  executarSql(sql.join('; '));
}

test.beforeEach(() => {
  limparBanco();
});

test('fluxo crítico Tasks/Focus: login, tarefa, foco com pausa, troca de rota, reload, encerrar e histórico', async ({
  page,
}) => {
  await page.goto('/');
  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('heading', { name: 'Entrar no Orbe' })).toBeVisible();
  await verificarAxe(page, 'login');

  await page.getByLabel('Usuário', { exact: true }).fill(usuario);
  const senhaInput = page.getByLabel('Senha', { exact: true });
  await senhaInput.fill(senha);
  const botaoToggle = page.locator('button[aria-controls="login-senha"]');
  await expect(botaoToggle).toHaveAttribute('type', 'button');
  await expect(botaoToggle).toHaveAccessibleName('Mostrar senha');
  await expect(botaoToggle).toHaveAttribute('aria-pressed', 'false');
  await expect(senhaInput).toHaveAttribute('type', 'password');
  await expect(senhaInput).toHaveValue(senha);
  const caixaToggle = await botaoToggle.boundingBox();
  expect(caixaToggle?.width ?? 0).toBeGreaterThanOrEqual(44);
  expect(caixaToggle?.height ?? 0).toBeGreaterThanOrEqual(44);
  await verificarSemOverflow(page, 'login');

  await senhaInput.focus();
  await page.keyboard.press('Tab');
  await expect(botaoToggle).toBeFocused();
  const focoVisivel = await botaoToggle.evaluate((elemento) => {
    const estilo = getComputedStyle(elemento);
    return { estilo: estilo.outlineStyle, largura: estilo.outlineWidth };
  });
  expect(focoVisivel.estilo).toBe('solid');
  expect(focoVisivel.largura).toBe('2px');

  await page.keyboard.press('Enter');
  const botaoOcultar = page.getByRole('button', { name: 'Ocultar senha' });
  await expect(botaoOcultar).toBeVisible();
  await expect(botaoOcultar).toHaveAttribute('aria-pressed', 'true');
  await expect(senhaInput).toHaveAttribute('type', 'text');
  await expect(senhaInput).toHaveValue(senha);
  await expect(botaoOcultar).toBeFocused();
  await expect(page).toHaveURL(/\/login$/);
  await verificarAxe(page, 'login com senha visível');

  await page.keyboard.press('Space');
  const botaoMostrar = page.getByRole('button', { name: 'Mostrar senha' });
  await expect(botaoMostrar).toBeFocused();
  await expect(botaoMostrar).toHaveAttribute('aria-pressed', 'false');
  await expect(senhaInput).toHaveAttribute('type', 'password');
  await expect(senhaInput).toHaveValue(senha);
  await expect(page).toHaveURL(/\/login$/);

  await page.keyboard.press('Space');
  await expect(page.getByRole('button', { name: 'Ocultar senha' })).toBeFocused();
  await expect(senhaInput).toHaveAttribute('type', 'text');
  await page.getByRole('button', { name: 'Ocultar senha' }).click();
  await expect(senhaInput).toHaveAttribute('type', 'password');
  await expect(senhaInput).toHaveValue(senha);
  await page.getByRole('button', { name: 'Entrar' }).click();

  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page.locator('.compromisso-proximo')).toContainText('Sem registro');
  await verificarAxe(page, 'Hoje vazio');
  await verificarSemOverflow(page, 'Hoje vazio');

  await page.getByRole('link', { name: 'Tasks', exact: true }).click();
  await expect(page).toHaveURL(/\/tasks$/);
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await expect(page.getByText('Sem registro', { exact: true })).toHaveCount(3);
  await verificarAxe(page, 'Tasks vazio');

  const titulo = `Estudar walking skeleton ${Date.now()}`;
  await page.getByLabel('Título da tarefa').fill(titulo);
  await page.getByRole('button', { name: 'Criar tarefa' }).click();
  const itemTarefa = page.locator('.task-item').filter({ hasText: titulo });
  await expect(itemTarefa).toBeVisible();
  await expect(itemTarefa).toContainText('Aberta');

  await page.reload();
  await expect(page.locator('.task-item').filter({ hasText: titulo })).toBeVisible();

  await page.getByRole('button', { name: `Iniciar foco em ${titulo}` }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();
  await expect(page.getByRole('link', { name: /Em foco/ })).toBeVisible();

  const timer = page.locator('.focus-card .timer');
  await expect(timer).toBeVisible();
  await page.waitForTimeout(1200);
  const tempoAtivo = await timer.textContent();
  expect(tempoAtivo).not.toBe('00:00:00');

  await page.getByRole('button', { name: 'Pausar foco' }).click();
  await expect(page.getByRole('button', { name: 'Retomar foco' })).toBeVisible();
  await expect(page.getByRole('link', { name: /Pausada/ })).toBeVisible();
  const tempoPausa1 = await timer.textContent();
  await page.waitForTimeout(1200);
  const tempoPausa2 = await timer.textContent();
  expect(tempoPausa2).toBe(tempoPausa1);

  await page.getByRole('button', { name: 'Retomar foco' }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();

  await page.getByRole('link', { name: 'Hoje', exact: true }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page.locator('.foco-atual .foco-atual__titulo')).toHaveText(titulo);
  await expect(page.locator('.foco-atual .foco-atual__timer')).toBeVisible();
  await expect(page.getByRole('link', { name: /Em foco/ })).toBeVisible();
  await verificarAxe(page, 'Hoje com foco');
  await verificarSemOverflow(page, 'Hoje com foco');

  await page.reload();
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page.locator('.foco-atual .foco-atual__titulo')).toHaveText(titulo);
  const timerAposReload = page.locator('.foco-atual .foco-atual__timer');
  await expect(timerAposReload).toBeVisible();
  const textoAposReload = (await timerAposReload.textContent()) ?? '';
  expect(textoAposReload).not.toBe('');
  expect(textoAposReload).not.toBe('00:00:00');
  await expect(timerAposReload).not.toHaveText(textoAposReload, { timeout: 4_000 });

  await page.getByRole('link', { name: 'Tasks', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();
  await page.getByRole('button', { name: 'Encerrar foco' }).click();
  await expect(page.getByRole('button', { name: 'Encerrar foco' })).toHaveCount(0);
  await expect(page.locator('.focus-card')).toContainText('Sem registro');
  await expect(page.locator('.task-item').filter({ hasText: titulo })).toContainText('Aberta');

  const historico = page.locator('.history-list');
  await expect(historico).toContainText(titulo);
  await expect(historico).toContainText('Duração trabalhada');
  const duracao = await historico.locator('.history-item__valor').textContent();
  expect(duracao).not.toBe('00:00:00');
  await verificarAxe(page, 'Tasks com histórico');

  await page.reload();
  await expect(page.locator('.history-list')).toContainText(titulo);
  await expect(page.locator('.task-item').filter({ hasText: titulo })).toContainText('Aberta');

  await page.getByRole('button', { name: `Concluir tarefa ${titulo}` }).click();
  const itemConcluido = page.locator('.task-item').filter({ hasText: titulo });
  await expect(itemConcluido).toContainText('Concluída');
  await expect(itemConcluido.getByRole('button')).toHaveCount(0);
  await expect(page.locator('.history-list')).toContainText(titulo);
  await verificarAxe(page, 'Tasks final');
});

test('Hoje sem evidência: zero observado, validação acessível, criar/remover com desfazer e persistência', async ({
  page,
}) => {
  await entrar(page);
  await expect(page.getByText('Orbe · Sinal')).toHaveCount(0);
  await expect(page.getByText(/Ainda não há histórico comparável suficiente/)).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Próximo compromisso' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Foco em andamento' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Próxima tarefa' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Agenda de hoje' })).toBeVisible();
  await expect(page.getByText('Sem registro', { exact: true }).first()).toBeVisible();

  const focoIndicador = page.locator('.indicador').filter({ hasText: 'Tempo de foco hoje' });
  await expect(focoIndicador).toContainText('0 min');
  await expect(focoIndicador).toContainText('Nenhuma sessão registrada hoje.');
  const reservadoIndicador = page
    .locator('.indicador')
    .filter({ hasText: 'Tempo reservado na agenda' });
  await expect(reservadoIndicador).toContainText('0 min');
  await expect(reservadoIndicador).toContainText('Nenhum compromisso com duração hoje.');
  const concluidasIndicador = page.locator('.indicador').filter({ hasText: 'Tarefas concluídas' });
  await expect(concluidasIndicador.locator('.indicador__valor')).toHaveText('0');
  await expect(concluidasIndicador).toContainText('Nenhuma tarefa concluída hoje.');
  await verificarAxe(page, 'Hoje zerado');
  await verificarSemOverflow(page, 'Hoje zerado');

  await page.getByRole('button', { name: 'Adicionar compromisso' }).click();
  const tituloInput = page.getByLabel('Título', { exact: true });
  await expect(tituloInput).toBeFocused();

  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Informe o título do compromisso.');
  await expect(tituloInput).toHaveAttribute('aria-invalid', 'true');
  await expect(tituloInput).toHaveAttribute('aria-describedby', 'erro-compromisso');
  await expect(tituloInput).toBeFocused();
  await verificarAxe(page, 'Hoje erro de validação');

  const agoraMin = minutosLocaisAgora();
  const inicioMin = Math.min(agoraMin + 1, 23 * 60 + 58);
  const fimMin = 23 * 60 + 59;
  const inicioConsulta = horaDeMinutos(inicioMin);
  const fimConsulta = horaDeMinutos(fimMin);
  const duracaoConsultaMin = fimMin - inicioMin;
  const textoReservado = textoMinutos(duracaoConsultaMin);
  const proximoVisivel = inicioMin > agoraMin;

  await tituloInput.fill('Consulta de rotina');
  const inicioInput = page.getByLabel('Início', { exact: true });
  const fimInput = page.getByLabel('Fim (opcional)', { exact: true });
  await inicioInput.fill(inicioConsulta);
  await fimInput.fill(inicioConsulta);
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('O fim deve ser posterior ao início.');
  await expect(fimInput).toHaveAttribute('aria-invalid', 'true');
  await expect(fimInput).toBeFocused();

  await fimInput.fill(fimConsulta);
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  const itemConsulta = page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' });
  await expect(itemConsulta).toBeVisible();
  await expect(itemConsulta).toContainText(`${inicioConsulta}–${fimConsulta}`);
  if (proximoVisivel) {
    await expect(page.locator('.compromisso-proximo')).toContainText(
      `${inicioConsulta}–${fimConsulta}`,
    );
    await expect(page.locator('.compromisso-proximo')).toContainText('Consulta de rotina');
  }
  await expect(reservadoIndicador).toContainText(textoReservado);
  await expect(reservadoIndicador).toContainText('1 compromisso no dia.');

  await tituloInput.fill('Ligar para o banco');
  await inicioInput.fill('00:01');
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  const itemSemFim = page.locator('.agenda-item').filter({ hasText: 'Ligar para o banco' });
  await expect(itemSemFim).toBeVisible();
  await expect(itemSemFim).toContainText('Fim não informado · fica fora do tempo reservado');
  await expect(reservadoIndicador).toContainText(textoReservado);
  await expect(reservadoIndicador).toContainText('1 compromisso sem duração não entra no total.');

  await page.reload();
  await expect(
    page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' }),
  ).toBeVisible();
  await expect(
    page.locator('.agenda-item').filter({ hasText: 'Ligar para o banco' }),
  ).toBeVisible();
  await expect(reservadoIndicador).toContainText(textoReservado);

  await page
    .getByRole('button', { name: 'Remover compromisso: Consulta de rotina', exact: true })
    .click();
  await expect(page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' })).toHaveCount(
    0,
  );
  await expect(page.locator('.page > .sr-only[role="status"]')).toContainText(
    'Compromisso “Consulta de rotina” removido.',
  );
  await expect(page.getByRole('button', { name: 'Desfazer', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Desfazer', exact: true }).click();
  await expect(
    page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' }),
  ).toBeVisible();
  await expect(page.locator('.page > .sr-only[role="status"]')).toContainText(
    'Compromisso “Consulta de rotina” restaurado.',
  );

  await page
    .getByRole('button', { name: 'Remover compromisso: Consulta de rotina', exact: true })
    .click();
  await expect(page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' })).toHaveCount(
    0,
  );
  await page.reload();
  await expect(
    page.locator('.agenda-item').filter({ hasText: 'Ligar para o banco' }),
  ).toBeVisible();
  await expect(page.locator('.agenda-item').filter({ hasText: 'Consulta de rotina' })).toHaveCount(
    0,
  );
  await expect(reservadoIndicador).toContainText('0 min');
  await verificarAxe(page, 'Hoje após remoção');
  await verificarSemOverflow(page, 'Hoje após remoção');
});

test('Hoje com evidência: descoberta contextual com período, registros e sem causalidade', async ({
  page,
}) => {
  semearEvidenciaDeFoco();
  await entrar(page);

  await expect(page.getByText('Orbe · Sinal')).toBeVisible();
  const tituloSinal = page.locator('#sinal-titulo');
  await expect(tituloSinal).toContainText(/O foco registrado de .* somou 4 h, contra 2 h de .*\./);
  await expect(page.getByText(/Ainda não há histórico comparável/)).toHaveCount(0);
  const botaoRegistros = page.getByRole('button', { name: 'Abrir registros' });
  await expect(botaoRegistros).toHaveAttribute('aria-expanded', 'false');
  await expect(page.getByRole('table')).toHaveCount(0);

  const focoIndicador = page.locator('.indicador').filter({ hasText: 'Tempo de foco hoje' });
  await expect(focoIndicador).toContainText('20 min');
  const concluidasIndicador = page.locator('.indicador').filter({ hasText: 'Tarefas concluídas' });
  await expect(concluidasIndicador.locator('.indicador__valor')).toHaveText('1');
  await expect(page.locator('.compromisso-proximo')).toContainText('Sem registro');
  await expect(page.getByRole('heading', { name: 'Próxima tarefa' })).toBeVisible();
  await expect(page.locator('.tarefa-proxima')).toContainText('Estudar para prova');
  await verificarAxe(page, 'Hoje com descoberta');
  await verificarSemOverflow(page, 'Hoje com descoberta');

  await botaoRegistros.focus();
  await page.keyboard.press('Enter');
  const botaoFechar = page.getByRole('button', { name: 'Fechar registros' });
  await expect(botaoFechar).toHaveAttribute('aria-expanded', 'true');
  await expect(botaoFechar).toBeFocused();
  const tabela = page.getByRole('table');
  await expect(tabela).toBeVisible();
  await expect(tabela).toContainText('Registros de origem');
  await expect(tabela.locator('tbody tr')).toHaveCount(8);
  await expect(tabela).toContainText('Atual');
  await expect(tabela).toContainText('Anterior');
  await expect(tabela).toContainText('Total de');
  await expect(page.getByText(/não indicam causa/).first()).toBeVisible();
  await verificarAxe(page, 'Hoje com registros abertos');
  await verificarSemOverflow(page, 'Hoje com registros abertos');

  await page.keyboard.press('Space');
  await expect(page.getByRole('button', { name: 'Abrir registros' })).toBeFocused();
  await expect(page.getByRole('table')).toHaveCount(0);

  await page.getByRole('button', { name: 'Abrir registros' }).click();
  await expect(page.getByRole('table')).toBeVisible();
});

test('Estudos: criar/validar, conflito com foco, referência, sessão com revisão, 20+20=40, reordenar/remover, concluir/reabrir', async ({
  page,
}) => {
  await entrar(page);
  const linkEstudos = page.locator('.shell__link:visible').filter({ hasText: 'Estudos' });
  await expect(linkEstudos).toHaveAttribute('href', '/estudos');
  await linkEstudos.click();
  await expect(page).toHaveURL(/\/estudos$/);
  await expect(page).toHaveTitle('Estudos · Orbe');
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeFocused();
  await expect(linkEstudos).toHaveAttribute('aria-current', 'page');
  const paginaEstudos = page.locator('.estudos-page');
  await expect(paginaEstudos).toHaveAttribute('data-orbe', 'learn');
  await expect(paginaEstudos).toHaveAttribute('data-density', 'immersive');
  await expect(page.locator('.shell')).toHaveAttribute('data-orbe', 'learn');
  await expect(page.locator('.estudo-fila')).toContainText('Sem registro');
  await expect(page.locator('.estudo-fila')).toContainText('Sua fila de estudos está vazia.');
  await verificarAxe(page, 'Estudos vazio');
  await verificarSemOverflow(page, 'Estudos vazio');

  await page.getByRole('button', { name: 'Adicionar primeiro item' }).click();
  const campoTitulo = page.getByLabel('Título', { exact: true });
  await expect(campoTitulo).toBeFocused();
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  await expect(page.getByRole('alert')).toContainText('Informe o título do item.');
  await expect(campoTitulo).toHaveAttribute('aria-invalid', 'true');
  await expect(campoTitulo).toBeFocused();

  await campoTitulo.fill('Estatística — distribuições');
  const campoEstimativa = page.getByLabel('Duração estimada (min)');
  const campoReferencia = page.getByLabel('Referência externa (URL)');
  await campoEstimativa.fill('0');
  await campoReferencia.fill('ftp://exemplo.org');
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  await expect(page.getByRole('alert')).toContainText(
    'Informe uma duração inteira em minutos entre 1 e 1440.',
  );
  await expect(page.getByRole('alert')).toContainText(
    'Informe uma URL http(s) válida ou deixe em branco.',
  );
  await expect(campoEstimativa).toHaveAttribute('aria-invalid', 'true');
  await expect(campoReferencia).toHaveAttribute('aria-invalid', 'true');
  await expect(campoEstimativa).toBeFocused();
  await verificarAxe(page, 'Estudos validação');
  await verificarSemOverflow(page, 'Estudos validação');

  await campoEstimativa.fill('40');
  await campoReferencia.fill('https://exemplo.org/estatistica');
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  const itemEstatistica = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estatística — distribuições' });
  await expect(itemEstatistica).toBeVisible();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Item de estudo “Estatística — distribuições” adicionado à fila.',
  );
  await expect(campoTitulo).toHaveValue('');
  await expect(campoTitulo).toBeFocused();
  await expect(itemEstatistica).toContainText('Na fila');
  await expect(itemEstatistica).toContainText('40 min');
  await expect(itemEstatistica).toContainText('0 min estudados · nenhuma sessão');
  await expect(itemEstatistica).toContainText('Sem registro');
  const linkReferenciaItem = itemEstatistica.getByRole('link', { name: /Abrir referência/ });
  await expect(linkReferenciaItem).toHaveAttribute('target', '_blank');
  await expect(linkReferenciaItem).toHaveAttribute('rel', 'noopener noreferrer');
  await expect(linkReferenciaItem).toHaveAttribute('href', 'https://exemplo.org/estatistica');
  await expect(linkReferenciaItem).toContainText(/nova aba/);

  await campoTitulo.fill('Arquitetura — capítulo 4');
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  const itemArquitetura = page
    .locator('.estudo-item')
    .filter({ hasText: 'Arquitetura — capítulo 4' });
  await expect(itemArquitetura).toBeVisible();
  await expect(itemArquitetura).toContainText('Sem registro');
  await expect(itemArquitetura).toContainText('0 min estudados · nenhuma sessão');

  await campoTitulo.fill('Inglês — vocabulário');
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  const itemIngles = page.locator('.estudo-item').filter({ hasText: 'Inglês — vocabulário' });
  await expect(itemIngles).toBeVisible();
  await expect(page.locator('.estudo-item')).toHaveCount(3);
  await expect(page.locator('.resumo-estudo')).toContainText('0 min');
  await expect(page.locator('.resumo-estudo')).toContainText('Nenhuma sessão registrada.');
  await expect(page.locator('.resumo-estudo')).toContainText(
    'Tempo estudado mede dedicação, não domínio.',
  );
  await verificarAxe(page, 'Estudos com fila');
  await verificarSemOverflow(page, 'Estudos com fila');

  const botaoMoverInglesCima = page.getByRole('button', {
    name: 'Mover Inglês — vocabulário para cima',
  });
  await botaoMoverInglesCima.click();
  await expect(page.locator('.estudo-item__titulo')).toHaveText([
    'Estatística — distribuições',
    'Inglês — vocabulário',
    'Arquitetura — capítulo 4',
  ]);
  await expect(botaoMoverInglesCima).toBeFocused();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    '“Inglês — vocabulário” movido para a posição 2 de 3.',
  );
  await verificarAxe(page, 'Estudos reordenado');

  await page.getByRole('button', { name: 'Remover Inglês — vocabulário' }).click();
  await expect(
    page.locator('.estudo-item').filter({ hasText: 'Inglês — vocabulário' }),
  ).toHaveCount(0);
  const botaoDesfazer = page.getByRole('button', { name: 'Desfazer', exact: true });
  await expect(botaoDesfazer).toBeVisible();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Item “Inglês — vocabulário” removido. Desfazer disponível.',
  );
  await botaoDesfazer.click();
  await expect(
    page.locator('.estudo-item').filter({ hasText: 'Inglês — vocabulário' }),
  ).toBeVisible();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Item “Inglês — vocabulário” restaurado.',
  );

  // Foco de tarefa ativo -> conflito com diálogo acessível; encerrar foco não conclui tarefa.
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await page.getByLabel('Título da tarefa').fill('Tarefa comum');
  await page.getByRole('button', { name: 'Criar tarefa' }).click();
  await page.getByRole('button', { name: 'Iniciar foco em Tarefa comum' }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.locator('.sessao-estudo')).toContainText('Foco de tarefa em andamento');
  await expect(page.locator('.sessao-estudo')).toContainText('Tarefa comum');
  await page
    .locator('.sessao-estudo')
    .getByRole('button', { name: 'Iniciar sessão de estudo' })
    .click();
  const dialogoConflito = page.getByRole('dialog');
  await expect(dialogoConflito).toBeVisible();
  await expect(
    dialogoConflito.getByRole('heading', { name: 'Já existe um foco em andamento', level: 2 }),
  ).toBeVisible();
  await expect(dialogoConflito.getByRole('button', { name: 'Continuar foco atual' })).toBeVisible();
  await expect(
    dialogoConflito.getByRole('button', { name: 'Encerrar e iniciar estudo' }),
  ).toBeVisible();
  await verificarAxe(page, 'Estudos diálogo conflito de foco');
  await dialogoConflito.getByRole('button', { name: 'Continuar foco atual' }).click();
  await expect(dialogoConflito).toBeHidden();
  await expect(page.locator('.sessao-estudo')).toContainText('Foco de tarefa em andamento');
  await page
    .locator('.sessao-estudo')
    .getByRole('button', { name: 'Iniciar sessão de estudo' })
    .click();
  await page.route('**/api/v1/estudos/*/sessao/iniciar', async (rota) => {
    if (rota.request().method() !== 'POST') {
      await rota.continue();
      return;
    }
    await rota.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        type: 'about:blank',
        title: 'Serviço indisponível',
        status: 503,
        detail: 'Estudos indisponíveis no momento.',
        instance: '/api/v1/estudos/sessao/iniciar',
      }),
    });
  });
  await page.getByRole('dialog').getByRole('button', { name: 'Encerrar e iniciar estudo' }).click();
  await expect(page.getByRole('dialog')).toBeHidden();
  const alertaTrocaFoco = page
    .getByRole('alert')
    .filter({ hasText: 'Foco atual encerrado, mas a sessão de estudo não foi iniciada.' });
  await expect(alertaTrocaFoco).toBeVisible();
  await expect(alertaTrocaFoco).toContainText('Estudos indisponíveis no momento.');
  const botaoTentarNovamenteEstudo = page.getByRole('button', {
    name: 'Tentar iniciar estudo novamente',
  });
  await expect(botaoTentarNovamenteEstudo).toBeVisible();
  await expect(botaoTentarNovamenteEstudo).toBeFocused();
  await expect(page.locator('.sessao-estudo')).not.toContainText('Foco de tarefa em andamento');
  await expect(page.locator('.sessao-estudo')).toContainText('Próxima sessão');
  await verificarAxe(page, 'Estudos erro ao encerrar foco e iniciar estudo');
  await verificarSemOverflow(page, 'Estudos erro ao encerrar foco e iniciar estudo');
  await page.unroute('**/api/v1/estudos/*/sessao/iniciar');
  await botaoTentarNovamenteEstudo.click();
  await expect(page.getByRole('alert')).toHaveCount(0);
  await expect(page.locator('.sessao-estudo')).toContainText('Estatística — distribuições');
  await expect(page.locator('.sessao-estudo')).toContainText('Em foco');
  await expect(page.getByRole('button', { name: 'Pausar sessão' })).toBeVisible();
  await expect(page.locator('.focus-chip--ativo:visible')).toContainText('Em foco');
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(page.locator('.task-item').filter({ hasText: 'Tarefa comum' })).toContainText(
    'Aberta',
  );
  await expect(page.locator('.focus-chip--ativo:visible')).toContainText(
    'Estatística — distribuições',
  );
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.locator('.sessao-estudo')).toContainText('Estatística — distribuições');

  // Referência externa abre em nova aba e não pausa/encerra o foco.
  await page.context().route('https://exemplo.org/**', (rota) =>
    rota.fulfill({
      status: 200,
      contentType: 'text/html',
      body: '<html><body>Material externo</body></html>',
    }),
  );
  const timerSessao = page.locator('.sessao-estudo .sessao-estudo__timer');
  const timerAntesReferencia = await timerSessao.textContent();
  await page.waitForTimeout(1200);
  const timerDepoisReferencia = await timerSessao.textContent();
  expect(timerDepoisReferencia).not.toBe(timerAntesReferencia);
  const [popup] = await Promise.all([
    page.waitForEvent('popup'),
    page.locator('.sessao-estudo .estudo-referencia-link').click(),
  ]);
  await popup.close();
  await page.context().unroute('https://exemplo.org/**');
  await expect(page.getByRole('button', { name: 'Pausar sessão' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Encerrar sessão' })).toBeVisible();
  await expect(page.locator('.focus-chip--ativo:visible')).toContainText('Em foco');
  const timerDepoisPopup = await page.locator('.sessao-estudo .sessao-estudo__timer').textContent();
  await page.waitForTimeout(1200);
  await expect(page.locator('.sessao-estudo .sessao-estudo__timer')).not.toHaveText(
    timerDepoisPopup ?? '',
  );

  // Outro item da fila durante sessão de estudo: não permite duas sessões.
  const itemArquiteturaAtualizado = page
    .locator('.estudo-item')
    .filter({ hasText: 'Arquitetura — capítulo 4' });
  await itemArquiteturaAtualizado.getByRole('button', { name: 'Iniciar sessão' }).click();
  const dialogoOcupado = page.getByRole('dialog');
  await expect(
    dialogoOcupado.getByRole('heading', {
      name: 'Já existe uma sessão de estudo em andamento',
      level: 2,
    }),
  ).toBeVisible();
  await expect(dialogoOcupado).toContainText('Estatística — distribuições');
  await dialogoOcupado.getByRole('button', { name: 'Ir para a sessão' }).click();
  await expect(dialogoOcupado).toBeHidden();
  await expect(page.locator('#titulo-sessao-estudo')).toBeFocused();
  await itemArquiteturaAtualizado.getByRole('button', { name: 'Iniciar sessão' }).click();
  const dialogoOcupadoNovamente = page.getByRole('dialog');
  await expect(dialogoOcupadoNovamente).toBeVisible();
  await dialogoOcupadoNovamente.getByRole('button', { name: 'Continuar na atual' }).click();
  await expect(dialogoOcupadoNovamente).toBeHidden();
  await expect(
    itemArquiteturaAtualizado.getByRole('button', { name: 'Iniciar sessão' }),
  ).toBeFocused();
  await verificarAxe(page, 'Estudos sessão ativa');
  await verificarSemOverflow(page, 'Estudos sessão ativa');

  // Sessão de 20 min: diálogo congela o relógio e cancelar restaura.
  ajustarFocoAbertoParaMinutosAtras(20);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await expect(page.locator('.sessao-estudo')).toContainText('Estatística — distribuições');
  await expect(page.locator('.sessao-estudo .sessao-estudo__timer')).toContainText(/00:20:/);
  await page.getByRole('button', { name: 'Encerrar sessão' }).click();
  const dialogoEncerrar = page.getByRole('dialog');
  await expect(
    dialogoEncerrar.getByRole('heading', { name: 'Revisar sessão de estudo', level: 2 }),
  ).toBeVisible();
  const timerCongelado = dialogoEncerrar.locator('.sessao-estudo__timer');
  const congelado1 = await timerCongelado.textContent();
  await page.waitForTimeout(1200);
  await expect(timerCongelado).toHaveText(congelado1 ?? '');
  await expect(dialogoEncerrar).toContainText('pausas descontadas');
  await verificarAxe(page, 'Estudos encerrar sessão');
  await dialogoEncerrar.getByRole('button', { name: 'Cancelar' }).click();
  await expect(dialogoEncerrar).toBeHidden();
  await expect(page.locator('#btn-encerrar-sessao')).toBeFocused();
  await expect(page.getByRole('button', { name: 'Pausar sessão' })).toBeVisible();
  const timerAposCancelar = await page
    .locator('.sessao-estudo .sessao-estudo__timer')
    .textContent();
  await page.waitForTimeout(1200);
  await expect(page.locator('.sessao-estudo .sessao-estudo__timer')).not.toHaveText(
    timerAposCancelar ?? '',
  );

  const hoje = diaLocalSaoPaulo();
  const revisao1 = adicionarDias(hoje, 7);
  await page.getByRole('button', { name: 'Encerrar sessão' }).click();
  const dialogoSessao1 = page.getByRole('dialog');
  await expect(
    dialogoSessao1.getByRole('heading', { name: 'Revisar sessão de estudo', level: 2 }),
  ).toBeVisible();
  await dialogoSessao1.getByLabel('A tarefa terminou? (opcional)').selectOption('nao_informar');
  await dialogoSessao1.getByLabel('Dificuldade (opcional)').selectOption('tranquila');
  const campoRevisao1 = dialogoSessao1.getByLabel('Próxima revisão (opcional)');
  await expect(campoRevisao1).toHaveValue('');
  await expect(dialogoSessao1).toContainText('+7 dias');
  await campoRevisao1.fill(revisao1);
  await dialogoSessao1.getByRole('button', { name: 'Salvar e encerrar' }).click();
  await expect(dialogoSessao1).toBeHidden();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Sessão de 20 min registrada em “Estatística — distribuições”.',
  );
  const itemEstatistica1 = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estatística — distribuições' });
  await expect(itemEstatistica1).toContainText('Na fila');
  await expect(itemEstatistica1).toContainText('20 min em 1 sessão');
  await expect(itemEstatistica1).toContainText(dataBrDeIso(revisao1));
  await expect(itemEstatistica1).not.toContainText('Concluído');
  await expect(page.locator('.resumo-estudo')).toContainText('20 min');
  await expect(page.locator('.resumo-estudo')).toContainText('1 sessão realizada');
  await verificarAxe(page, 'Estudos após primeira sessão');
  await verificarSemOverflow(page, 'Estudos após primeira sessão');

  // Segunda sessão de 20 min: soma 40 min, conclui só com escolha explícita e reabre.
  await page.locator('.sessao-estudo').getByRole('button', { name: 'Iniciar sessão' }).click();
  await expect(page.getByRole('button', { name: 'Pausar sessão' })).toBeVisible();
  ajustarFocoAbertoParaMinutosAtras(20);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await expect(page.locator('.sessao-estudo')).toContainText('Estatística — distribuições');
  await page.getByRole('button', { name: 'Encerrar sessão' }).click();
  const dialogoSessao2 = page.getByRole('dialog');
  await expect(
    dialogoSessao2.getByRole('heading', { name: 'Revisar sessão de estudo', level: 2 }),
  ).toBeVisible();
  await expect(dialogoSessao2.getByLabel('Próxima revisão (opcional)')).toHaveValue('');
  await dialogoSessao2.getByLabel('A tarefa terminou? (opcional)').selectOption('concluir');
  await dialogoSessao2.getByRole('button', { name: 'Salvar e encerrar' }).click();
  await expect(dialogoSessao2).toBeHidden();
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Sessão de 20 min registrada em “Estatística — distribuições”. Item marcado como concluído.',
  );
  const itemEstatistica2 = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estatística — distribuições' });
  await expect(itemEstatistica2).toContainText('Concluído');
  await expect(itemEstatistica2).toContainText('40 min em 2 sessões');
  await expect(itemEstatistica2).toContainText(dataBrDeIso(revisao1));
  await expect(page.locator('.resumo-estudo')).toContainText('40 min');
  await expect(page.locator('.resumo-estudo')).toContainText('2 sessões realizadas');
  await expect(page.locator('.resumo-estudo')).toContainText(
    'Tempo estudado mede dedicação, não domínio.',
  );
  const botaoSessoes = itemEstatistica2.locator('.estudo-item__sessoes > button');
  await expect(botaoSessoes).toHaveAttribute('aria-expanded', 'false');
  await botaoSessoes.click();
  await expect(botaoSessoes).toHaveAttribute('aria-expanded', 'true');
  const regiaoSessoes = itemEstatistica2.locator('.estudo-item__sessoes-conteudo');
  await expect(regiaoSessoes).toBeVisible();
  await expect(regiaoSessoes.locator('.sessoes-lista li')).toHaveCount(3);
  await expect(regiaoSessoes).toContainText('Total estudado');
  await expect(regiaoSessoes).toContainText('40 min em 2 sessões');
  await expect(regiaoSessoes).toContainText('Tempo estudado não indica domínio do assunto.');
  await verificarAxe(page, 'Estudos concluído com sessões');
  await verificarSemOverflow(page, 'Estudos concluído com sessões');

  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(
    page.locator('.task-item').filter({ hasText: 'Estatística — distribuições' }),
  ).toContainText('Concluída');
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  const itemEstatistica3 = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estatística — distribuições' });
  await itemEstatistica3.getByRole('button', { name: 'Reabrir' }).click();
  await expect(itemEstatistica3).toContainText('Na fila');
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(
    page.locator('.task-item').filter({ hasText: 'Estatística — distribuições' }),
  ).toContainText('Aberta');
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();

  // Remoção com sessões: confirmação inline, cancelar e remover com histórico.
  const itemEstatistica4 = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estatística — distribuições' });
  await itemEstatistica4
    .getByRole('button', { name: 'Remover Estatística — distribuições' })
    .click();
  const grupoRemocao = itemEstatistica4.getByRole('group', { name: 'Confirmar remoção do item' });
  await expect(grupoRemocao).toContainText('Remover item e histórico de 2 sessões?');
  await grupoRemocao.getByRole('button', { name: 'Cancelar' }).click();
  await expect(grupoRemocao).toHaveCount(0);
  await expect(
    itemEstatistica4.getByRole('button', { name: 'Remover Estatística — distribuições' }),
  ).toBeFocused();
  await itemEstatistica4
    .getByRole('button', { name: 'Remover Estatística — distribuições' })
    .click();
  await itemEstatistica4
    .getByRole('group', { name: 'Confirmar remoção do item' })
    .getByRole('button', { name: 'Remover', exact: true })
    .click();
  await expect(
    page.locator('.estudo-item').filter({ hasText: 'Estatística — distribuições' }),
  ).toHaveCount(0);
  await expect(page.locator('.resumo-estudo')).toContainText('0 min');
  await expect(page.locator('.resumo-estudo')).toContainText('Nenhuma sessão registrada.');
  await expect(page.locator('.estudos-page > .sr-only[role="status"]')).toContainText(
    'Item “Estatística — distribuições” e histórico de 2 sessões removidos.',
  );

  // Tarefa compartilhada concluída em Tasks reconcilia o item e permite reabrir em Estudos.
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  const tarefaArquitetura = page
    .locator('.task-item')
    .filter({ hasText: 'Arquitetura — capítulo 4' });
  await expect(tarefaArquitetura).toContainText('Aberta');
  await page.getByRole('button', { name: 'Concluir tarefa Arquitetura — capítulo 4' }).click();
  await expect(tarefaArquitetura).toContainText('Concluída');
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  const itemArquiteturaConcluido = page
    .locator('.estudo-item')
    .filter({ hasText: 'Arquitetura — capítulo 4' });
  await expect(itemArquiteturaConcluido).toContainText('Concluído');
  await expect(itemArquiteturaConcluido.getByRole('button', { name: 'Reabrir' })).toBeVisible();
  await expect(
    itemArquiteturaConcluido.getByRole('button', { name: 'Iniciar sessão' }),
  ).toHaveCount(0);
  await verificarAxe(page, 'Estudos item reconciliado como concluído');
  await itemArquiteturaConcluido.getByRole('button', { name: 'Reabrir' }).click();
  await expect(itemArquiteturaConcluido).toContainText('Na fila');
  await expect(
    itemArquiteturaConcluido.getByRole('button', { name: 'Iniciar sessão' }),
  ).toBeVisible();
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(
    page.locator('.task-item').filter({ hasText: 'Arquitetura — capítulo 4' }),
  ).toContainText('Aberta');
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  const itemArquiteturaIniciar = page
    .locator('.estudo-item')
    .filter({ hasText: 'Arquitetura — capítulo 4' });
  await itemArquiteturaIniciar.getByRole('button', { name: 'Iniciar sessão' }).click();
  await expect(page.locator('.sessao-estudo')).toContainText('Arquitetura — capítulo 4');
  await expect(page.locator('.sessao-estudo')).toContainText('Em foco');
  await expect(page.getByRole('button', { name: 'Pausar sessão' })).toBeVisible();
  await verificarAxe(page, 'Estudos após reabrir tarefa compartilhada');
  await verificarSemOverflow(page, 'Estudos após reabrir tarefa compartilhada');
});

test('Estudos: carregando, erro com cache/retry, revisão atrasada e captura de estudo', async ({
  page,
}) => {
  await entrar(page);
  await page.route('**/api/v1/estudos', async (rota) => {
    if (rota.request().method() !== 'GET') {
      await rota.continue();
      return;
    }
    await new Promise((resolver) => setTimeout(resolver, 700));
    await rota.continue();
  });
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await expect(page.getByRole('status').filter({ hasText: 'Carregando Estudos…' })).toBeVisible();
  await expect(page.locator('.estudos-carregando .esqueleto').first()).toBeVisible();
  await expect(page.locator('.estudo-fila')).toContainText('Sem registro', { timeout: 10_000 });
  await page.unroute('**/api/v1/estudos');
  await expect(page.locator('.estudo-fila')).toContainText('Sua fila de estudos está vazia.');
  await verificarAxe(page, 'Estudos vazio');
  await verificarSemOverflow(page, 'Estudos vazio');

  await page.getByRole('button', { name: 'Adicionar primeiro item' }).click();
  const campoTitulo = page.getByLabel('Título', { exact: true });
  await expect(campoTitulo).toBeFocused();
  const hoje = diaLocalSaoPaulo();
  const ontem = adicionarDias(hoje, -1);
  await campoTitulo.fill('Revisão atrasada');
  await page.getByLabel('Próxima revisão').fill(ontem);
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  const itemRevisao = page.locator('.estudo-item').filter({ hasText: 'Revisão atrasada' });
  await expect(itemRevisao).toBeVisible();
  await expect(itemRevisao).toContainText('Sem registro');
  await expect(itemRevisao).toContainText('0 min estudados · nenhuma sessão');
  await expect(itemRevisao.locator('.revisao-atrasada')).toContainText('Revisão atrasada');
  await expect(itemRevisao.locator('.revisao-atrasada svg')).toBeVisible();
  await expect(itemRevisao).toContainText(dataBrDeIso(ontem));
  await verificarAxe(page, 'Estudos revisão atrasada');
  await verificarSemOverflow(page, 'Estudos revisão atrasada');

  // Erro de atualização preserva a última leitura em cache e oferece retry.
  await page.route('**/api/v1/estudos', async (rota) => {
    if (rota.request().method() !== 'GET') {
      await rota.continue();
      return;
    }
    await rota.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        type: 'about:blank',
        title: 'Serviço indisponível',
        status: 503,
        detail: 'Estudos indisponíveis no momento.',
        instance: '/api/v1/estudos',
      }),
    });
  });
  await campoTitulo.fill('Estudar química');
  await page.getByLabel('Duração estimada (min)').fill('50');
  await page.getByRole('button', { name: 'Adicionar à fila' }).click();
  await expect(
    page.getByRole('alert').filter({ hasText: 'Não foi possível atualizar Estudos.' }),
  ).toBeVisible();
  await expect(page.locator('.bloco-erro')).toContainText(/Última leitura às \d{2}:\d{2}/);
  await expect(itemRevisao).toBeVisible();
  await expect(page.locator('.estudo-item').filter({ hasText: 'Estudar química' })).toHaveCount(0);
  await verificarAxe(page, 'Estudos erro com cache');
  await verificarSemOverflow(page, 'Estudos erro com cache');
  await page.unroute('**/api/v1/estudos');
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.locator('.bloco-erro')).toHaveCount(0);
  const itemQuimica = page.locator('.estudo-item').filter({ hasText: 'Estudar química' });
  await expect(itemQuimica).toBeVisible();
  await expect(itemQuimica).toContainText('50 min');

  // Sessão de menos de 1 min encerrada por Tasks não entra no histórico/total de Estudos.
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await page.getByRole('button', { name: 'Iniciar foco em Estudar química' }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();
  await page.getByRole('button', { name: 'Encerrar foco' }).click();
  await expect(page.getByRole('button', { name: 'Encerrar foco' })).toHaveCount(0);
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  const itemQuimicaAposSessaoCurta = page
    .locator('.estudo-item')
    .filter({ hasText: 'Estudar química' });
  await expect(itemQuimicaAposSessaoCurta).toContainText('0 min estudados · nenhuma sessão');
  await expect(itemQuimicaAposSessaoCurta.getByRole('button', { name: /Ver sessões/ })).toHaveCount(
    0,
  );
  await expect(page.locator('.resumo-estudo')).toContainText('0 min');
  await expect(page.locator('.resumo-estudo')).toContainText('Nenhuma sessão registrada.');

  // Captura de estudo cria item confirmável e compartilha a tarefa.
  await page.locator('.shell__captura:visible').click();
  const dialogoCaptura = page.getByRole('dialog');
  await expect(page.getByRole('heading', { name: 'Captura rápida', level: 2 })).toBeVisible();
  await page.getByLabel('O que você quer registrar?').fill('Revisar 30 min de estatística');
  await page.keyboard.press('Control+Enter');
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  const itemCaptura = dialogoCaptura.locator('.item-captura');
  await expect(itemCaptura).toHaveCount(1);
  await expect(itemCaptura).toContainText('Pronto para confirmar');
  await expect(itemCaptura.getByLabel('Duração estimada (min) do item 1')).toHaveValue('30');
  await dialogoCaptura.getByRole('button', { name: 'Confirmar 1 item pronto' }).click();
  await expect(page.getByRole('heading', { name: 'Itens confirmados', level: 2 })).toBeVisible();
  await expect(dialogoCaptura.locator('.lista-criados')).toContainText('Estudo');
  await expect(dialogoCaptura.locator('.lista-criados')).toContainText('Revisar estatística');
  await page.getByRole('button', { name: 'Fechar captura' }).click();
  await expect(dialogoCaptura).toBeHidden();
  const itemCapturado = page.locator('.estudo-item').filter({ hasText: 'Revisar estatística' });
  await expect(itemCapturado).toBeVisible();
  await expect(itemCapturado).toContainText('30 min');
  await expect(itemCapturado).toContainText('0 min estudados · nenhuma sessão');
  await page.locator('.shell__link:visible').filter({ hasText: 'Tasks' }).click();
  await expect(page.locator('.task-item').filter({ hasText: 'Revisar estatística' })).toContainText(
    'Aberta',
  );
  await page.locator('.shell__link:visible').filter({ hasText: 'Estudos' }).click();

  // Erro inicial sem cache: alerta + retry restauram a fila.
  await page.route('**/api/v1/estudos', async (rota) => {
    if (rota.request().method() !== 'GET') {
      await rota.continue();
      return;
    }
    await rota.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        type: 'about:blank',
        title: 'Serviço indisponível',
        status: 503,
        detail: 'Estudos indisponíveis no momento.',
        instance: '/api/v1/estudos',
      }),
    });
  });
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Estudos', level: 1 })).toBeVisible();
  await expect(page.locator('.bloco-erro')).toContainText('Não foi possível atualizar Estudos.');
  await expect(page.locator('.estudo-item')).toHaveCount(0);
  await verificarAxe(page, 'Estudos erro inicial');
  await verificarSemOverflow(page, 'Estudos erro inicial');
  await page.unroute('**/api/v1/estudos');
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.locator('.bloco-erro')).toHaveCount(0);
  await expect(
    page.locator('.estudo-item').filter({ hasText: 'Revisar estatística' }),
  ).toBeVisible();
  await expect(page.locator('.estudo-item').filter({ hasText: 'Estudar química' })).toBeVisible();
});

test('Captura textual global: atalho, revisão editável, pendência, rascunho, confirmação parcial e descarte', async ({
  page,
}) => {
  semearTarefa('Preparar apresentação');
  semearTarefa('Ligar para o dentista');
  await entrar(page);
  await page.getByRole('link', { name: 'Tasks', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  const larguraViewportCaptura = page.viewportSize()?.width ?? 1440;
  if (larguraViewportCaptura <= 760) {
    const cabecalhoMobile = page.locator('.shell__mobile');
    await expect(cabecalhoMobile).toBeVisible();
    const alturaSemFoco = (await cabecalhoMobile.boundingBox())?.height ?? 999;
    expect(alturaSemFoco).toBeLessThanOrEqual(120);
    await expect(page.locator('.shell__mobile .shell__captura .kbd')).toBeHidden();
  }
  await page.getByRole('button', { name: 'Iniciar foco em Preparar apresentação' }).click();
  await expect(page.getByRole('button', { name: 'Pausar foco' })).toBeVisible();
  if (larguraViewportCaptura <= 760) {
    const cabecalhoComFoco = await page.locator('.shell__mobile').boundingBox();
    expect(cabecalhoComFoco?.height ?? 999).toBeLessThanOrEqual(180);
    await expect(page.locator('.shell__mobile .focus-chip--ativo')).toBeVisible();
  }
  await expect(page.getByRole('link', { name: /Em foco/ })).toBeVisible();

  const botaoCaptura = page.locator('.shell__captura:visible');
  await expect(botaoCaptura).toBeVisible();
  await botaoCaptura.click();
  const dialogo = page.getByRole('dialog');
  await expect(dialogo).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Captura rápida', level: 2 })).toBeVisible();
  await expect(page.getByLabel('O que você quer registrar?')).toBeFocused();
  await verificarAxe(page, 'Captura escrevendo');
  await verificarSemOverflow(page, 'Captura escrevendo');
  await verificarSemOverflowNoDialogo(page, 'Captura escrevendo');
  await verificarAlvo(page.locator('.dialogo__cabecalho .orbe-icon-button'), 'fechar captura');
  await verificarAlvo(botaoCaptura, 'botão capturar');
  const larguraViewport = page.viewportSize()?.width ?? 1440;
  const caixaDialogoInicial = await dialogo.boundingBox();
  const larguraEsperadaDialogo = larguraViewport <= 760 ? larguraViewport - 16 : 680;
  expect(Math.abs((caixaDialogoInicial?.width ?? 0) - larguraEsperadaDialogo)).toBeLessThanOrEqual(
    2,
  );

  const fecharDialogo = dialogo.getByRole('button', { name: 'Fechar captura' });
  await fecharDialogo.focus();
  await page.keyboard.press('Shift+Tab');
  await expect(dialogo.getByRole('button', { name: 'Interpretar' })).toBeFocused();
  await page.keyboard.press('Tab');
  await expect(fecharDialogo).toBeFocused();
  await page.getByLabel('O que você quer registrar?').focus();

  const tempoAntes = await page
    .locator('.focus-chip--ativo:visible .focus-chip__tempo')
    .textContent();
  await page.waitForTimeout(1200);
  const tempoDepois = await page
    .locator('.focus-chip--ativo:visible .focus-chip__tempo')
    .textContent();
  expect(tempoDepois).not.toBe(tempoAntes);

  await page.keyboard.press('Escape');
  await expect(dialogo).toBeHidden();
  await expect(botaoCaptura).toBeFocused();
  await page.keyboard.press('c');
  await expect(dialogo).toBeVisible();
  const campoTexto = page.getByLabel('O que você quer registrar?');
  await expect(campoTexto).toBeFocused();

  await campoTexto.fill('Estudar 40 min de estatística; ligar para o dentista; enviar proposta');
  await page.keyboard.press('Control+Enter');
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  await expect(dialogo).toContainText(
    'Estudar 40 min de estatística; ligar para o dentista; enviar proposta',
  );
  await expect(dialogo.locator('.item-captura')).toHaveCount(3);
  const itemEstudo = dialogo.locator('.item-captura').nth(0);
  const itemDuplicata = dialogo.locator('.item-captura').nth(1);
  const itemPronto = dialogo.locator('.item-captura').nth(2);
  await expect(itemEstudo).toContainText('Pronto para confirmar');
  await expect(itemEstudo.getByLabel('Duração estimada (min) do item 1')).toHaveValue('40');
  await expect(itemDuplicata).toContainText('Pendente · possível duplicata');
  await expect(itemDuplicata).toContainText('Ligar para o dentista');
  await expect(itemDuplicata.getByRole('button', { name: /Manter como novo/ })).toBeVisible();
  await expect(itemPronto).toContainText('Pronto para confirmar');
  const botaoConfirmar = dialogo.getByRole('button', { name: 'Confirmar 2 itens prontos' });
  await expect(botaoConfirmar).toBeEnabled();
  await expect(dialogo).toContainText('1 item pendente não bloqueia os prontos');
  await verificarAxe(page, 'Captura revisando');
  await verificarSemOverflow(page, 'Captura revisando');
  await verificarSemOverflowNoDialogo(page, 'Captura revisando');
  await verificarAlvo(botaoConfirmar, 'confirmar itens prontos');
  await verificarAlvo(itemPronto.getByRole('button', { name: /Descartar item/ }), 'descartar item');
  if (larguraViewport <= 760) {
    const caixaRodape = await dialogo.locator('.dialogo__rodape').boundingBox();
    expect(caixaRodape?.height ?? 999).toBeLessThanOrEqual(132);
    const caixaConfirmar = await botaoConfirmar.boundingBox();
    const caixaDialogoRevisao = await dialogo.boundingBox();
    expect(caixaConfirmar?.width ?? 0).toBeGreaterThan((caixaDialogoRevisao?.width ?? 0) - 40);
  }

  const tituloItem3 = itemPronto.getByLabel('Título do item 3');
  await tituloItem3.fill('');
  await page.keyboard.press('Tab');
  await expect(itemPronto).toContainText('Inválido');
  await expect(tituloItem3).toHaveAttribute('aria-invalid', 'true');
  await expect(tituloItem3).toHaveAttribute(
    'aria-describedby',
    'captura-item-' + (await itemPronto.getAttribute('data-item-id')) + '-erro-titulo',
  );
  await expect(itemPronto).toContainText('Informe um título para o item.');
  await expect(dialogo.getByRole('button', { name: 'Confirmar 1 item pronto' })).toBeEnabled();
  await expect(dialogo).toContainText('2 itens pendentes não bloqueiam os prontos');
  await verificarAxe(page, 'Captura item inválido');

  await tituloItem3.fill('Enviar proposta final');
  await page.keyboard.press('Tab');
  await expect(itemPronto).toContainText('Pronto para confirmar');
  await expect(dialogo.getByRole('button', { name: 'Confirmar 2 itens prontos' })).toBeEnabled();

  await page.keyboard.press('Escape');
  await expect(dialogo).toBeHidden();
  await expect(botaoCaptura).toBeFocused();
  await expect(botaoCaptura).toContainText('1 pendente');

  if (larguraViewport > 760) {
    const botaoRecolher = page.getByRole('button', { name: 'Recolher navegação' });
    await botaoRecolher.click();
    const botaoExpandir = page.getByRole('button', { name: 'Expandir navegação' });
    await expect(botaoExpandir).toHaveAttribute('aria-expanded', 'false');
    await expect(botaoExpandir).toBeFocused();
    const aside = page.locator('.shell__aside');
    const medidasRail = await aside.evaluate((elemento) => {
      const retangulo = elemento.getBoundingClientRect();
      return {
        clientWidth: elemento.clientWidth,
        scrollWidth: elemento.scrollWidth,
        left: retangulo.left,
        right: retangulo.right,
      };
    });
    expect(medidasRail.scrollWidth).toBeLessThanOrEqual(medidasRail.clientWidth + 1);
    await verificarAlvo(botaoExpandir, 'expandir navegação no rail');
    const caixaExpandir = await botaoExpandir.boundingBox();
    expect(caixaExpandir?.x ?? 0).toBeGreaterThanOrEqual(medidasRail.left);
    expect((caixaExpandir?.x ?? 0) + (caixaExpandir?.width ?? 0)).toBeLessThanOrEqual(
      medidasRail.right + 1,
    );
    const botaoCapturaRail = page.locator('.shell__captura:visible');
    await verificarAlvo(botaoCapturaRail, 'capturar no rail');
    await expect(botaoCapturaRail.locator('.captura-badge')).toBeVisible();
    await expect(botaoCapturaRail.locator('.captura-badge__contagem')).toHaveText('1');
    const focoRail = page.locator('.focus-chip--ativo:visible');
    await expect(focoRail).toBeVisible();
    await expect(focoRail.locator('.focus-chip__tempo')).toBeVisible();
    await verificarAxe(page, 'Shell recolhido com foco e pendência');
    await verificarSemOverflow(page, 'Shell recolhido');
    await page.reload();
    await expect(page.getByRole('button', { name: 'Expandir navegação' })).toHaveAttribute(
      'aria-expanded',
      'false',
    );
    await page.getByRole('button', { name: 'Expandir navegação' }).click();
    await expect(page.getByRole('button', { name: 'Recolher navegação' })).toHaveAttribute(
      'aria-expanded',
      'true',
    );
  }

  await page.reload();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await expect(page.locator('.shell__captura:visible')).toContainText('1 pendente');
  await expect(page.locator('.focus-chip--ativo:visible')).toContainText('Em foco');
  await page.keyboard.press('c');
  await expect(dialogo).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  await expect(dialogo).toContainText('Rascunho recuperado.');
  await expect(dialogo.locator('.item-captura')).toHaveCount(3);
  await expect(dialogo.locator('.item-captura').nth(2).getByLabel('Título do item 3')).toHaveValue(
    'Enviar proposta final',
  );

  await dialogo.getByRole('button', { name: 'Confirmar 2 itens prontos' }).click();
  await expect(page.getByRole('heading', { name: 'Itens confirmados', level: 2 })).toBeVisible();
  await expect(dialogo).toContainText('2 itens criados.');
  await expect(dialogo.locator('.lista-criados')).toContainText('Enviar proposta final');
  await expect(dialogo.locator('.lista-criados')).toContainText('Estudar estatística');
  await expect(dialogo).toContainText('1 item pendente continua no rascunho para revisão.');
  await expect(dialogo).toContainText('Nada pendente foi gravado.');
  await expect(page.locator('.shell__captura:visible')).toContainText('1 pendente');
  await verificarAxe(page, 'Captura resultado');
  await verificarSemOverflow(page, 'Captura resultado');
  await verificarSemOverflowNoDialogo(page, 'Captura resultado');

  await dialogo.getByRole('button', { name: 'Revisar pendentes' }).click();
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  await expect(dialogo.locator('.item-captura')).toHaveCount(1);
  await page.getByRole('button', { name: 'Fechar captura' }).click();
  await expect(dialogo).toBeHidden();

  await expect(
    page.locator('.task-item').filter({ hasText: 'Enviar proposta final' }),
  ).toContainText('Aberta');
  await expect(page.locator('.task-item').filter({ hasText: 'Ligar para o dentista' })).toHaveCount(
    1,
  );
  await expect(page.locator('.focus-chip--ativo:visible')).toContainText('Em foco');

  await page.getByRole('button', { name: /Capturar/ }).click();
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  await page.getByRole('button', { name: /Descartar captura/ }).click();
  await expect(page.getByRole('group', { name: 'Confirmar descarte da captura' })).toContainText(
    'Descartar esta captura e todos os itens? Nada será gravado.',
  );
  await page.getByRole('button', { name: 'Cancelar' }).click();
  await expect(page.getByRole('group', { name: 'Confirmar descarte da captura' })).toHaveCount(0);
  await page.getByRole('button', { name: /Descartar captura/ }).click();
  await page.getByRole('button', { name: 'Descartar tudo' }).click();
  await expect(dialogo).toBeHidden();
  await expect(page.locator('#anuncio-captura')).toContainText(
    'Captura descartada. Nada foi gravado.',
  );
  await expect(page.locator('.shell__captura:visible .captura-badge')).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await expect(page.locator('.shell__captura:visible .captura-badge')).toHaveCount(0);
  await expect(page.locator('.task-item').filter({ hasText: 'Estudar estatística' })).toHaveCount(
    1,
  );
  await expect(page.locator('.task-item').filter({ hasText: 'Estudar estatística' })).toContainText(
    'Aberta',
  );
  await expect(page.locator('.task-item').filter({ hasText: 'Ligar para o dentista' })).toHaveCount(
    1,
  );
});

test('Captura textual global: validação, erro de interpretação mantém o texto e retry', async ({
  page,
}) => {
  await entrar(page);
  await page.getByRole('button', { name: /Capturar/ }).click();
  await expect(page.getByRole('heading', { name: 'Captura rápida', level: 2 })).toBeVisible();
  const campoTexto = page.getByLabel('O que você quer registrar?');
  await expect(campoTexto).toBeFocused();

  await page.getByRole('button', { name: 'Interpretar' }).click();
  await expect(page.getByRole('alert')).toContainText('Escreva uma frase para capturar.');
  await expect(campoTexto).toHaveAttribute('aria-invalid', 'true');
  await expect(campoTexto).toHaveAttribute('aria-describedby', /erro-captura-texto/);
  await expect(campoTexto).toBeFocused();

  await page.route('**/api/v1/capturas', (rota) => rota.abort());
  await campoTexto.fill('Enviar proposta para revisão');
  await page.getByRole('button', { name: 'Interpretar' }).click();
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(campoTexto).toHaveValue('Enviar proposta para revisão');
  await expect(page.getByRole('button', { name: 'Tentar novamente' })).toBeVisible();
  await verificarAxe(page, 'Captura erro de interpretação');
  await verificarSemOverflow(page, 'Captura erro de interpretação');
  await verificarSemOverflowNoDialogo(page, 'Captura erro de interpretação');

  await page.unroute('**/api/v1/capturas');
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.getByRole('heading', { name: 'Revisar itens', level: 2 })).toBeVisible();
  await expect(page.getByRole('dialog')).toContainText('Enviar proposta para revisão');
  await expect(page.locator('.item-captura')).toHaveCount(1);
  await expect(page.locator('.item-captura')).toContainText('Pronto para confirmar');
  await expect(page.getByRole('button', { name: 'Confirmar 1 item pronto' })).toBeEnabled();
});

test('Polimento: validação de Login, navegação com título/foco, shell recolhido/mobile e 404', async ({
  page,
}) => {
  await page.goto('/');
  await expect(page).toHaveURL(/\/login$/);
  await expect(page).toHaveTitle('Entrar · Orbe');

  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByRole('alert')).toContainText('Informe o usuário. Informe a senha.');
  const campoUsuario = page.getByLabel('Usuário', { exact: true });
  const campoSenha = page.getByLabel('Senha', { exact: true });
  await expect(campoUsuario).toHaveAttribute('aria-invalid', 'true');
  await expect(campoSenha).toHaveAttribute('aria-invalid', 'true');
  await expect(campoUsuario).toBeFocused();
  await verificarAxe(page, 'Login validação vazia');

  await campoUsuario.fill(usuario);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByRole('alert')).toContainText('Informe a senha.');
  await expect(page.getByRole('alert')).not.toContainText('Informe o usuário.');
  await expect(campoUsuario).not.toHaveAttribute('aria-invalid', 'true');
  await expect(campoSenha).toHaveAttribute('aria-invalid', 'true');
  await expect(campoSenha).toBeFocused();

  await campoSenha.fill(senha);
  await expect(page.getByRole('alert')).toHaveCount(0);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page).toHaveTitle('Hoje · Orbe');
  expect(await page.evaluate(() => getComputedStyle(document.documentElement).colorScheme)).toBe(
    'dark',
  );
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Pular para o conteúdo' })).toBeFocused();

  const linkHoje = page.locator('.shell__link:visible').filter({ hasText: 'Hoje' });
  const linkTasks = page.locator('.shell__link:visible').filter({ hasText: 'Tasks' });
  await expect(linkHoje).toHaveAttribute('aria-current', 'page');
  const pesoAtivo = await linkHoje.evaluate((elemento) => getComputedStyle(elemento).fontWeight);
  const pesoInativo = await linkTasks.evaluate((elemento) => getComputedStyle(elemento).fontWeight);
  expect(pesoAtivo).toBe('700');
  expect(pesoInativo).toBe('400');
  await verificarAxe(page, 'Hoje com shell polido');
  await verificarSemOverflow(page, 'Hoje com shell polido');

  await linkTasks.click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await expect(page).toHaveTitle('Tasks · Orbe');
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeFocused();
  await expect(linkTasks).toHaveAttribute('aria-current', 'page');
  await expect(linkHoje).not.toHaveAttribute('aria-current', 'page');
  const paginaTasks = page.locator('.page:visible');
  await expect(paginaTasks).toHaveAttribute('data-orbe', 'global');
  await expect(paginaTasks).toHaveAttribute('data-density', 'operational');
  await verificarAxe(page, 'Tasks com shell polido');

  await page.goBack();
  await expect(page).toHaveURL(/\/$/);
  await expect(page).toHaveTitle('Hoje · Orbe');
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeFocused();

  await page.goto('/pagina-inexistente');
  await expect(page).toHaveTitle('Página não encontrada · Orbe');
  await expect(
    page.getByRole('heading', { name: 'Página não encontrada', level: 1 }),
  ).toBeVisible();
  await expect(page.getByRole('link', { name: 'Ir para Hoje', exact: true })).toBeVisible();
  await verificarAxe(page, 'Rota não encontrada');
  await verificarSemOverflow(page, 'Rota não encontrada');
  await page.getByRole('link', { name: 'Ir para Hoje', exact: true }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page).toHaveTitle('Hoje · Orbe');

  const viewport = page.viewportSize();
  const mobile = (viewport?.width ?? 1440) <= 760;
  if (mobile) {
    const cabecalho = page.locator('.shell__mobile');
    await expect(cabecalho).toBeVisible();
    await expect(page.locator('.shell__aside')).toBeHidden();
    const altura = (await cabecalho.boundingBox())?.height ?? 999;
    expect(altura).toBeLessThanOrEqual(120);
    await expect(page.locator('.shell__mobile .shell__captura .kbd')).toBeHidden();
    const marcaMobile = cabecalho.locator('.shell__marca');
    const usuarioMobile = cabecalho.locator('.shell__usuario');
    const botaoCapturarMobile = cabecalho.locator('.shell__captura');
    const botaoSairMobile = cabecalho.locator('.shell__logout');
    await expect(usuarioMobile).toBeVisible();
    await expect(botaoCapturarMobile).toContainText('Capturar');
    await expect(botaoSairMobile).toHaveAttribute('aria-label', /Sair da conta/);
    await verificarAlvo(botaoCapturarMobile, 'Capturar mobile');
    await verificarAlvo(botaoSairMobile, 'Sair mobile');
    const caixaMarca = await marcaMobile.boundingBox();
    const caixaUsuario = await usuarioMobile.boundingBox();
    const caixaCapturar = await botaoCapturarMobile.boundingBox();
    const caixaSair = await botaoSairMobile.boundingBox();
    expect(caixaUsuario?.x ?? 0).toBeGreaterThanOrEqual(
      (caixaMarca?.x ?? 0) + (caixaMarca?.width ?? 0) - 1,
    );
    expect(caixaCapturar?.x ?? 0).toBeGreaterThan(caixaUsuario?.x ?? 0);
    expect(caixaSair?.x ?? 0).toBeGreaterThan(caixaCapturar?.x ?? 0);
    expect(Math.abs((caixaCapturar?.y ?? 0) - (caixaSair?.y ?? 0))).toBeLessThanOrEqual(2);
    const linksMobile = cabecalho.locator('.shell__link');
    await expect(linksMobile).toHaveCount(3);
    for (const link of await linksMobile.all()) {
      await verificarAlvo(link, 'link de navegação mobile');
    }
    await verificarAxe(page, 'Shell mobile compacto');
    await verificarSemOverflow(page, 'Shell mobile compacto');

    await page.setViewportSize({ width: 320, height: 700 });
    await expect(page.locator('.shell__mobile')).toBeVisible();
    await verificarSemOverflow(page, 'Shell mobile 320px');
    const altura320 = (await page.locator('.shell__mobile').boundingBox())?.height ?? 999;
    expect(altura320).toBeLessThanOrEqual(120);
    await expect(page.locator('.shell__mobile .shell__captura-texto')).toBeVisible();
    const usuarioEm320 = await page
      .locator('.shell__mobile .shell__usuario')
      .evaluate((elemento) => getComputedStyle(elemento).clipPath);
    expect(usuarioEm320).toContain('inset');
    await verificarAxe(page, 'Shell mobile 320px');
    await page.setViewportSize({ width: 390, height: 844 });
  } else {
    const aside = page.locator('.shell__aside');
    await expect(aside).toBeVisible();
    const caixaAside = await aside.boundingBox();
    expect(caixaAside?.width ?? 0).toBeGreaterThanOrEqual(231);
    const botaoRecolher = page.getByRole('button', { name: 'Recolher navegação' });
    await expect(botaoRecolher).toHaveAttribute('aria-expanded', 'true');
    await botaoRecolher.click();
    const botaoExpandir = page.getByRole('button', { name: 'Expandir navegação' });
    await expect(botaoExpandir).toHaveAttribute('aria-expanded', 'false');
    await expect(botaoExpandir).toBeFocused();
    const medidasRail = await aside.evaluate((elemento) => {
      const retangulo = elemento.getBoundingClientRect();
      return {
        clientWidth: elemento.clientWidth,
        scrollWidth: elemento.scrollWidth,
        left: retangulo.left,
        right: retangulo.right,
      };
    });
    expect(medidasRail.scrollWidth).toBeLessThanOrEqual(medidasRail.clientWidth + 1);
    const caixaExpandir = await botaoExpandir.boundingBox();
    expect(caixaExpandir?.x ?? 0).toBeGreaterThanOrEqual(medidasRail.left);
    expect((caixaExpandir?.x ?? 0) + (caixaExpandir?.width ?? 0)).toBeLessThanOrEqual(
      medidasRail.right + 1,
    );
    await verificarAlvo(botaoExpandir, 'expandir navegação');
    await verificarAlvo(page.locator('.shell__captura:visible'), 'capturar no rail');
    await expect(page.locator('.shell__mobile')).toBeHidden();
    await expect(page.locator('.shell__captura:visible .captura-badge')).toHaveCount(0);
    await expect(page.locator('.focus-chip--vazio:visible')).toHaveCount(0);
    await verificarAxe(page, 'Shell recolhido');
    await verificarSemOverflow(page, 'Shell recolhido');
    await page.reload();
    await expect(page.getByRole('button', { name: 'Expandir navegação' })).toHaveAttribute(
      'aria-expanded',
      'false',
    );
    await page.getByRole('button', { name: 'Expandir navegação' }).click();
    await expect(page.getByRole('button', { name: 'Recolher navegação' })).toHaveAttribute(
      'aria-expanded',
      'true',
    );
    await page.getByRole('button', { name: 'Recolher navegação' }).click();
    await expect(page.getByRole('button', { name: 'Expandir navegação' })).toBeVisible();
  }
});

test('Polimento: estados de erro/carregando de Hoje/Tasks e anúncio de sucesso', async ({
  page,
}) => {
  await entrar(page);

  await page.route('**/api/v1/hoje', async (rota) => {
    await rota.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        type: 'about:blank',
        title: 'Serviço indisponível',
        status: 503,
        detail: 'Hoje indisponível no momento.',
        instance: '/api/v1/hoje',
      }),
    });
  });
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Hoje', level: 1 })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Não foi possível atualizar Hoje.');
  await expect(page.locator('.esqueleto--data')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Tentar novamente' })).toBeVisible();
  await verificarAxe(page, 'Hoje erro inicial');
  await verificarSemOverflow(page, 'Hoje erro inicial');
  await page.unroute('**/api/v1/hoje');
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.getByRole('heading', { name: 'Próximo compromisso' })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveCount(0);

  await page.route('**/api/v1/tarefas', async (rota) => {
    await new Promise((resolver) => setTimeout(resolver, 800));
    await rota.fulfill({
      status: 503,
      contentType: 'application/problem+json',
      body: JSON.stringify({
        type: 'about:blank',
        title: 'Serviço indisponível',
        status: 503,
        detail: 'Tarefas indisponíveis no momento.',
        instance: '/api/v1/tarefas',
      }),
    });
  });
  await page.getByRole('link', { name: 'Tasks', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Tasks', level: 1 })).toBeVisible();
  await expect(page.getByText('Carregando tarefas…', { exact: true })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Não foi possível carregar as tarefas.');
  await verificarAxe(page, 'Tasks erro de carregamento');
  await verificarSemOverflow(page, 'Tasks erro de carregamento');
  await page.unroute('**/api/v1/tarefas');
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.getByText('Sem registro', { exact: true })).toHaveCount(3);

  const titulo = 'Tarefa polida';
  const campoTitulo = page.getByLabel('Título da tarefa');
  await campoTitulo.fill(titulo);
  await page.getByRole('button', { name: 'Criar tarefa' }).click();
  await expect(page.locator('.task-item').filter({ hasText: titulo })).toBeVisible();
  await expect(page.locator('.page > .sr-only[role="status"]')).toContainText(
    `Tarefa “${titulo}” criada.`,
  );
  await expect(campoTitulo).toBeFocused();
  await expect(campoTitulo).toHaveValue('');
  await verificarAxe(page, 'Tasks com sucesso anunciado');
  await verificarSemOverflow(page, 'Tasks com sucesso anunciado');
});
