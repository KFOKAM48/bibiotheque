import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Permet un déploiement Docker minimal (self-contained, sans node_modules).
  output: "standalone",
};

export default nextConfig;
