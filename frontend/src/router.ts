import { createWebHistory, createRouter } from "vue-router";
import type { RouteRecordRaw } from "vue-router";

const routes: Array<RouteRecordRaw> = [
  {
    path: "/",
    name: "home",
    component: () => import("./components/ImageGallery.vue"),
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;