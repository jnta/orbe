/** @type {import('dependency-cruiser').IConfiguration} */
module.exports = {
  forbidden: [
    {
      name: 'no-circular',
      severity: 'error',
      comment: 'Ciclos escondem acoplamento; quebre em módulo ou camada inferior.',
      from: {},
      to: { circular: true },
    },
    {
      name: 'not-to-unresolvable',
      severity: 'error',
      comment: 'Import que não resolve é erro de build disfarçado.',
      from: {},
      to: { couldNotResolve: true },
    },
    {
      name: 'no-orphans',
      severity: 'error',
      comment: 'Arquivo sem ninguém importando é código morto.',
      from: {
        orphan: true,
        pathNot: ['^src/main\\.tsx$', '^src/api/generated/', '\\.d\\.ts$'],
      },
      to: {},
    },
    {
      name: 'api-gerada-isolada',
      severity: 'error',
      comment: 'A cliente gerada só depende dela mesma; quem fala com a API é src/api/.',
      from: { path: '^src/api/generated/' },
      to: { pathNot: ['^src/api/generated/', '^node_modules/'] },
    },
    {
      name: 'modulos-nao-importam-outros-modulos',
      severity: 'error',
      comment: 'Módulos de domínio compartilham via design-system, api e lib, não entre si.',
      from: { path: '^src/modules/([^/]+)/' },
      to: { path: '^src/modules/', pathNot: '^src/modules/$1/' },
    },
  ],
  options: {
    doNotFollow: { path: 'node_modules' },
    tsPreCompilationDeps: true,
    tsConfig: { fileName: 'tsconfig.json' },
    enhancedResolveOptions: {
      exportsFields: ['exports'],
      conditionNames: ['import', 'require', 'node', 'default', 'types'],
      extensions: ['.ts', '.tsx', '.js', '.jsx', '.json'],
    },
  },
};
