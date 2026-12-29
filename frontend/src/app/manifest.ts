import type { MetadataRoute } from "next";

/** Lets a phone add Kernel to the home screen with its own icon and name. */
export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "Kernel",
    short_name: "Kernel",
    description: "Tell Kernel what you can invest. It builds the portfolio and keeps it going.",
    start_url: "/dashboard",
    display: "standalone",
    background_color: "#f3f4ef",
    theme_color: "#111312",
    icons: [
      { src: "/icon-192.png", sizes: "192x192", type: "image/png", purpose: "any" },
      { src: "/icon-512.png", sizes: "512x512", type: "image/png", purpose: "any" },
      { src: "/icon-512.png", sizes: "512x512", type: "image/png", purpose: "maskable" },
    ],
  };
}
