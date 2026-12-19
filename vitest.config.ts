import { defineConfig } from "vitest/config";

export default defineConfig({
  test: {
    include: ["cloudflare/worker/src/**/*.test.ts"],
    environment: "node"
  }
});
