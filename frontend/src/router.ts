import { createWebHistory, createRouter } from "vue-router";
import type { RouteRecordRaw } from "vue-router";

const routes: Array<RouteRecordRaw> = [
  {
    path: "/",
    name: "home",
    component: () => import("./HomePage.vue"),
  },
  {
    path: "/paint",
    name: "paint",
    component: () => import("./PaintPage.vue"),
  },
  {
    path: "/login",
    name: "login",
    component: () => import("./SignInUpPage.vue"),
  },
  {
    path: "/profile",
    name: "profile",
    component: () => import("./ProfilePage.vue"),
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;