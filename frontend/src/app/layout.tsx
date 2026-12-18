import type { Metadata, Viewport } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "ChromeRep // Night City Biomonitor",
  description:
    "PWA Agent-First de entrenamiento en el universo Cyberpunk RED. Cada sesión escribe tu historia en Night City.",
  manifest: "/manifest.json",
};

export const viewport: Viewport = {
  themeColor: "#ff2a4b",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es" className="dark">
      <head>
        <link
          href="https://fonts.googleapis.com/css2?family=Rajdhani:wght@700&display=swap"
          rel="stylesheet"
        />
        <link
          href="https://fonts.googleapis.com/css2?family=Chakra+Petch:wght@400;600;700&display=swap"
          rel="stylesheet"
        />
        <link
          href="https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;600;700&display=swap"
          rel="stylesheet"
        />
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{
            __html: JSON.stringify({
              "@context": "https://schema.org",
              "@type": "SoftwareApplication",
              name: "ChromeRep",
              alternateName: "ChromeRep — Night City Biomonitor",
              applicationCategory: "HealthApplication",
              operatingSystem: "Web, iOS, Android, MCP",
              url: "https://chromerep.bookmantasty.top/",
              description:
                "Agent-First Cyberpunk RED gym workout tracker, biomonitor, and RPG Game Master MCP server compatible with Meta Muse, Claude, Cursor, and Antigravity.",
              offers: {
                "@type": "Offer",
                price: "0",
                priceCurrency: "USD",
              },
            }),
          }}
        />
      </head>
      <body className="bg-surface text-on-surface font-body antialiased selection:bg-primary selection:text-on-primary">
        {children}
      </body>
    </html>
  );
}
