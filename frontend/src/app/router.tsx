import { createRootRoute, createRoute, createRouter } from '@tanstack/react-router';
import { LoginPage } from '../modules/auth/LoginPage';
import { StudyPage } from '../modules/study/StudyPage';
import { TasksPage } from '../modules/tasks/TasksPage';
import { TodayPage } from '../modules/today/TodayPage';
import { GuardaDeSessao } from './GuardaDeSessao';
import { PaginaNaoEncontrada } from './PaginaNaoEncontrada';

const rotaRaiz = createRootRoute({
  component: GuardaDeSessao,
  notFoundComponent: PaginaNaoEncontrada,
});

const rotaLogin = createRoute({
  getParentRoute: () => rotaRaiz,
  path: '/login',
  component: LoginPage,
});

const rotaHoje = createRoute({
  getParentRoute: () => rotaRaiz,
  path: '/',
  component: TodayPage,
});

const rotaTasks = createRoute({
  getParentRoute: () => rotaRaiz,
  path: '/tasks',
  component: TasksPage,
});

const rotaEstudos = createRoute({
  getParentRoute: () => rotaRaiz,
  path: '/estudos',
  component: StudyPage,
});

const arvoreDeRotas = rotaRaiz.addChildren([rotaHoje, rotaLogin, rotaTasks, rotaEstudos]);

export const router = createRouter({
  routeTree: arvoreDeRotas,
  defaultPreload: false,
});

declare module '@tanstack/react-router' {
  interface Register {
    router: typeof router;
  }
}
