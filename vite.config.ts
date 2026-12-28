import { defineConfig as lovableConfig } from "@lovable.dev/vite-tanstack-config";
import { defineConfig } from "vite";
import { tanstackStart } from "@tanstack/react-start/plugin/vite";
import react from "@vitejs/plugin-react";
import { nitro } from "nitro/vite";
import tailwindcss from "@tailwindcss/vite";
import tsconfigPaths from "vite-tsconfig-paths";

// Retain the existing Lovable workflow. Vercel builds use the native Nitro Vercel preset.
export default process.env.VERCEL === "1"
  ? defineConfig({plugins: [tsconfigPaths(), tailwindcss(), tanstackStart({server:{entry:"server"}}), nitro({preset:"vercel"}), react()]})
  : lovableConfig({tanstackStart:{server:{entry:"server"}}});
