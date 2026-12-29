import { execFileSync } from 'node:child_process';
import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const usuario = process.env.ORBE_E2E_USER;
const senha = process.env.ORBE_E2E_PASSWORD;
const senhaBanco = process.env.ORBE_E2E_DB_PASSWORD;

if (usuario === undefined || senha === undefined || senhaBanco === undefined) {
  throw new Error(
    'Variáveis de e2e ausentes; rode o fluxo pelo script (npm run e2e / scripts/e2e.mjs).',
  );
}

function limparBanco() {
  execFileSync(
    'docker',
    [
      'exec',
      'orbe-e2e-pg',
      'psql',
      '-U',
      'orbe',
      '-d',
      'orbe',
      '-c',
      'TRUNCATE TABLE intervalos_sessao, sessoes_foco, tarefas RESTART IDENTITY CASCADE',
    ],
    {
      env: { ...process.env, PGPASSWORD: senhaBanco },
      stdio: 'ignore',
    },
  );
}

async function verificarAxe(page: Page, contexto: string) {
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  expect(resultado.violations, `axe (${contexto})`).toEqual([]);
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

  await page.getByLabel('Usuário').fill(usuario);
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
  const temOverflowHorizontal = await page.evaluate(
    () => document.documentElement.scrollWidth > document.documentElement.clientWidth,
  );
  expect(temOverflowHorizontal).toBe(false);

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
  await expect(page.getByRole('heading', { name: 'Hoje' })).toBeVisible();
  await expect(page.locator('.today-focus')).toContainText('Sem registro');
  await verificarAxe(page, 'Hoje vazio');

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
  await expect(page.getByRole('heading', { name: 'Hoje' })).toBeVisible();
  await expect(page.locator('.today-focus .today-focus__title')).toHaveText(titulo);
  await expect(page.locator('.today-focus .timer')).toBeVisible();
  await expect(page.getByRole('link', { name: /Em foco/ })).toBeVisible();
  await verificarAxe(page, 'Hoje com foco');

  await page.reload();
  await expect(page.getByRole('heading', { name: 'Hoje' })).toBeVisible();
  await expect(page.locator('.today-focus .today-focus__title')).toHaveText(titulo);
  const timerAposReload = page.locator('.today-focus .timer');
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
