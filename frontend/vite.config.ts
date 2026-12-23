import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  server: {
    // 固定 5175：CLI --port 也会覆盖此值；strictPort 占用时直接失败，避免静默落到 5173/5176
    port: 5175,
    open: `/`,
    host: "0.0.0.0",
    strictPort: true,
    proxy: {
      "/api": {
        target: "http://127.0.0.1:8082",
        changeOrigin: true,
      },
    },
  },
});
