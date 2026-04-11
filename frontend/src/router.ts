import { createWebHistory, createRouter } from "vue-router";
import type { RouteRecordRaw } from "vue-router";

const routes: Array<RouteRecordRaw> = [
  {
    path: "/",
    name: "home",
    component: () => import("./pages/HomePage.vue"),
  },
  {
    path: "/paint",
    name: "paint",
    component: () => import("./pages/PaintPage.vue"),
  },
  {
    path: "/login",
    name: "login",
    component: () => import("./pages/SignInUpPage.vue"),
  },
  {
    path: "/profile",
    name: "profile",
    component: () => import("./pages/ProfilePage.vue"),
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;