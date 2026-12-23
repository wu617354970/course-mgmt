/**
 * @file vite.config.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description Vite 配置：本地开发代理 /api，生产构建读取 /course-mgmt/ 基路径
 * @updateTime 2026-12-23
 */
import { defineConfig, loadEnv } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  return {
    // 本地默认 /；production 模式读取 .env.production
    base: env.VITE_BASE || "/",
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
  };
});
