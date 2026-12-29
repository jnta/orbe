#!/usr/bin/env node
// Regenera o cliente TypeScript a partir de frontend/openapi/orbe-v1.json em diretório temporário
// vazio e substitui src/api/generated por inteiro (evita arquivos órfãos de gerações antigas).
import { spawnSync } from 'node:child_process';
import { mkdirSync, renameSync, rmSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const frontend = path.join(raiz, 'frontend');
const temporario = path.join(frontend, 'src', 'api', '.generated-tmp');
const destino = path.join(frontend, 'src', 'api', 'generated');
const cli = path.join(
  frontend,
  'node_modules',
  '.bin',
  process.platform === 'win32' ? 'openapi-generator-cli.cmd' : 'openapi-generator-cli',
);

const propriedades = [
  'typescriptThreePlus=true',
  'supportsES6=true',
  'useSingleRequestParameter=true',
  'modelPropertyNaming=original',
  'enumPropertyNaming=original',
  'stringEnums=true',
  'withSeparateModelsAndApi=true',
  'apiPackage=apis',
  'modelPackage=models',
].join(',');

function limpar(caminho) {
  rmSync(caminho, { recursive: true, force: true });
}

limpar(temporario);
mkdirSync(path.dirname(temporario), { recursive: true });

const resultado = spawnSync(
  cli,
  [
    'generate',
    '-i',
    'openapi/orbe-v1.json',
    '-g',
    'typescript-fetch',
    '-o',
    path.relative(frontend, temporario),
    '--additional-properties=' + propriedades,
  ],
  { cwd: frontend, stdio: 'inherit', env: process.env },
);

if (resultado.error) {
  limpar(temporario);
  throw resultado.error;
}
if (resultado.status !== 0) {
  limpar(temporario);
  process.exit(resultado.status ?? 1);
}

for (const extra of ['docs', '.openapi-generator', '.openapi-generator-ignore']) {
  limpar(path.join(temporario, extra));
}

limpar(destino);
renameSync(temporario, destino);
console.log(`Cliente OpenAPI regenerado em ${path.relative(raiz, destino)}`);
