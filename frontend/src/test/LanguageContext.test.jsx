import { describe, it, expect } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import { LanguageProvider, useLanguage } from "../i18n/LanguageContext.jsx";

function setNavigatorLanguage(lang) {
  Object.defineProperty(navigator, "language", { configurable: true, get: () => lang });
}

function Probe() {
  const { lang, setLang, t } = useLanguage();
  return (
    <div>
      <span data-testid="lang">{lang}</span>
      <span data-testid="title">{t("map.title")}</span>
      <span data-testid="result">{t("common.resultCount", { count: 3 })}</span>
      <span data-testid="missing">{t("no.such.key")}</span>
      <button onClick={() => setLang("en")}>to-en</button>
    </div>
  );
}

describe("LanguageContext", () => {
  it("Escenario (a): navigator.language 'es' → t() devuelve español", () => {
    setNavigatorLanguage("es");
    render(<LanguageProvider><Probe /></LanguageProvider>);
    expect(screen.getByTestId("lang")).toHaveTextContent("es");
    expect(screen.getByTestId("title")).toHaveTextContent("Comer tranquilo");
    expect(screen.getByTestId("result")).toHaveTextContent("3 sitios para descubrir");
  });

  it("Escenario (b): navigator.language 'en' → t() devuelve inglés", () => {
    setNavigatorLanguage("en");
    render(<LanguageProvider><Probe /></LanguageProvider>);
    expect(screen.getByTestId("lang")).toHaveTextContent("en");
    expect(screen.getByTestId("title")).toHaveTextContent("Eat without worry");
    expect(screen.getByTestId("result")).toHaveTextContent("3 places to discover");
  });

  it("Escenario (c): navigator.language 'fr' (no soportado) → fallback a español", () => {
    setNavigatorLanguage("fr");
    render(<LanguageProvider><Probe /></LanguageProvider>);
    expect(screen.getByTestId("lang")).toHaveTextContent("es");
    expect(screen.getByTestId("title")).toHaveTextContent("Comer tranquilo");
    expect(screen.getByTestId("result")).toHaveTextContent("3 sitios para descubrir");
  });

  it("Escenario extra: t() con clave inexistente devuelve la clave como fallback", () => {
    setNavigatorLanguage("en");
    render(<LanguageProvider><Probe /></LanguageProvider>);
    expect(screen.getByTestId("missing")).toHaveTextContent("no.such.key");
  });

  it("Escenario extra: setLang('en') cambia la interfaz en caliente", () => {
    setNavigatorLanguage("es");
    render(<LanguageProvider><Probe /></LanguageProvider>);
    expect(screen.getByTestId("title")).toHaveTextContent("Comer tranquilo");
    fireEvent.click(screen.getByRole("button", { name: "to-en" }));
    expect(screen.getByTestId("lang")).toHaveTextContent("en");
    expect(screen.getByTestId("title")).toHaveTextContent("Eat without worry");
  });
});
