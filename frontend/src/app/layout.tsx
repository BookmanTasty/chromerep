import type { Metadata, Viewport } from "next";
import "./globals.css";

export const metadata: Metadata = {
  metadataBase: new URL("https://chromerep.bookmantasty.top"),
  title: "ChromeRep — Agent-First Cyberpunk RED Gym Tracker & MCP Server",
  description:
    "Tracker de gimnasio gratis y Open Source para Meta Muse, Claude, Cursor y Antigravity. 20 herramientas MCP, 876 ejercicios, Biomonitor, PRs/1RM y campaña Cyberpunk RED (2045).",
  manifest: "/manifest.json",
  alternates: {
    canonical: "https://chromerep.bookmantasty.top/",
  },
  icons: {
    icon: [
      { url: "/icon.svg", type: "image/svg+xml" },
      { url: "/favicon.ico", sizes: "any" },
    ],
  },
  openGraph: {
    type: "website",
    url: "https://chromerep.bookmantasty.top/",
    siteName: "ChromeRep",
    title: "ChromeRep — Entrena hablando con tu agente IA (MCP + Cyberpunk RED)",
    description:
      "Conecta Meta Muse, Claude o Cursor a nuestro servidor MCP gratuito: 876 ejercicios, Biomonitor, reportes de PRs/1RM, avatares Cyberpunk y tarjetas compartibles.",
    images: [
      {
        url: "https://chromerep.bookmantasty.top/logo-chromerep.jpg",
        width: 1200,
        height: 630,
        alt: "ChromeRep — Night City Biomonitor MCP Server",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "ChromeRep — Agent-First Cyberpunk RED Gym Tracker & MCP Server",
    description:
      "Servidor MCP gratuito y Open Source para entrenar hablando con Meta Muse, Claude o Cursor. 20 tools, 876 ejercicios y Biomonitor.",
    images: ["https://chromerep.bookmantasty.top/logo-chromerep.jpg"],
  },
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
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{
            __html: JSON.stringify({
              "@context": "https://schema.org",
              "@type": "FAQPage",
              mainEntity: [
                {
                  "@type": "Question",
                  name: "¿Cómo se conecta ChromeRep a Meta Muse?",
                  acceptedAnswer: {
                    "@type": "Answer",
                    text: "Pega en Meta Muse el prompt de 1 clic con la URL https://chromerep.bookmantasty.top/mcp. Muse creará un conector Streamable HTTP, ejecutará welcome_to_night_city y lo guardará como una skill reutilizable llamada ChromeRep.",
                  },
                },
                {
                  "@type": "Question",
                  name: "¿Qué es un servidor MCP de gimnasio?",
                  acceptedAnswer: {
                    "@type": "Answer",
                    text: "Un servidor Model Context Protocol (MCP) expone 20 herramientas seguras para que tu agente de IA (Meta Muse, Claude, Cursor o Antigravity) consulte 876 ejercicios, registre tus entrenos, actualice tu Biomonitor con deltas, genere reportes de PRs/1RM y dirija tu ficha RPG de Cyberpunk RED.",
                  },
                },
                {
                  "@type": "Question",
                  name: "¿Cómo funciona el registro y acceso sin contraseña?",
                  acceptedAnswer: {
                    "@type": "Answer",
                    text: "En la web entras o te registras con tu correo mediante un Magic Link de 1 toque. Desde tu agente IA puedes crear cuenta al instante o pedir un código de 6 dígitos a tu correo para vincular el agente sin contraseña.",
                  },
                },
              ],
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
