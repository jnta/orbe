#!/usr/bin/env node
// Gate de PR local: gera credenciais descartáveis, compila backend/frontend e roda Playwright.
import { spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const frontend = path.join(raiz, 'frontend');
const backend = path.join(raiz, 'backend');

const ambiente = {
  ...process.env,
  ORBE_E2E_USER: process.env.ORBE_E2E_USER ?? 'jnta-e2e',
  ORBE_E2E_PASSWORD: process.env.ORBE_E2E_PASSWORD ?? randomBytes(18).toString('hex'),
  ORBE_E2E_DB_PASSWORD: process.env.ORBE_E2E_DB_PASSWORD ?? randomBytes(18).toString('hex'),
};

function executar(comando, argumentos, diretorio) {
  const resultado = spawnSync(comando, argumentos, {
    cwd: diretorio,
    env: ambiente,
    stdio: 'inherit',
  });
  if (resultado.error) throw resultado.error;
  if (resultado.status !== 0) {
    process.exit(resultado.status ?? 1);
  }
}

function limparContainer() {
  spawnSync('docker', ['rm', '-f', 'orbe-e2e-pg'], { stdio: 'ignore' });
}

if (ambiente.ORBE_E2E_SKIP_BUILD !== '1') {
  executar('./gradlew', ['bootJar', '--console=plain', '-q'], backend);
  executar('npm', ['run', 'build'], frontend);
}

limparContainer();
try {
  executar('npx', ['playwright', 'test', ...process.argv.slice(2)], frontend);
} finally {
  limparContainer();
}
