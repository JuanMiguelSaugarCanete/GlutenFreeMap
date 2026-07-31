import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import LanguageSelector from "../components/LanguageSelector.jsx";
import { LanguageProvider, useLanguage } from "../i18n/LanguageContext.jsx";

function Probe({ testId = "probe" }) {
  const { lang, t } = useLanguage();
  return (
    <div>
      <span data-testid={`${testId}-lang`}>{lang}</span>
      <span data-testid={`${testId}-title`}>{t("map.title")}</span>
      <span data-testid={`${testId}-result`}>{t("common.resultCount", { count: 3 })}</span>
    </div>
  );
}

describe("LanguageSelector (HHUU-012)", () => {
  beforeEach(() => {
    localStorage.removeItem("gfm-language");
  });

  it("Criterio 1: muestra ES/EN y arranca en el idioma guardado en localStorage", () => {
    localStorage.setItem("gfm-language", "en");
    render(
      <>
        <LanguageSelector />
        <LanguageProvider>
          <Probe testId="probe-a" />
        </LanguageProvider>
      </>
    );
    const select = screen.getByRole("combobox", { name: "Language" });
    expect(select).toHaveValue("en");
    expect(screen.getByRole("option", { name: "ES" })).toBeInTheDocument();
    expect(screen.getByRole("option", { name: "EN" })).toBeInTheDocument();
    expect(screen.getByTestId("probe-a-lang")).toHaveTextContent("en");
    expect(screen.getByTestId("probe-a-title")).toHaveTextContent("Eat without worry");
    expect(screen.getByTestId("probe-a-result")).toHaveTextContent("3 places to discover");
  });

  it("Criterio 2: al cambiar a 'en' persiste en localStorage y dispara el evento global", () => {
    localStorage.setItem("gfm-language", "es");
    const handler = vi.fn();
    window.addEventListener("gfm-language-change", handler);
    render(<LanguageSelector />);
    fireEvent.change(screen.getByRole("combobox", { name: "Language" }), { target: { value: "en" } });
    expect(localStorage.getItem("gfm-language")).toBe("en");
    expect(handler).toHaveBeenCalledTimes(1);
    expect(handler.mock.calls[0][0].detail).toBe("en");
    window.removeEventListener("gfm-language-change", handler);
  });

  it("Criterio 3: sincroniza varios providers al cambiar el idioma sin recargar", async () => {
    localStorage.setItem("gfm-language", "es");
    render(
      <>
        <LanguageProvider>
          <Probe testId="probe-a" />
        </LanguageProvider>
        <LanguageProvider>
          <Probe testId="probe-b" />
        </LanguageProvider>
        <LanguageSelector />
      </>
    );
    expect(screen.getByTestId("probe-a-title")).toHaveTextContent("Comer tranquilo");
    expect(screen.getByTestId("probe-b-title")).toHaveTextContent("Comer tranquilo");
    fireEvent.change(screen.getByRole("combobox", { name: "Language" }), { target: { value: "en" } });
    await waitFor(() => expect(screen.getByTestId("probe-a-title")).toHaveTextContent("Eat without worry"));
    await waitFor(() => expect(screen.getByTestId("probe-b-title")).toHaveTextContent("Eat without worry"));
    expect(screen.getByTestId("probe-a-lang")).toHaveTextContent("en");
    expect(screen.getByTestId("probe-b-lang")).toHaveTextContent("en");
    expect(screen.getByTestId("probe-a-result")).toHaveTextContent("3 places to discover");
    expect(screen.getByTestId("probe-b-result")).toHaveTextContent("3 places to discover");
  });

  it("Criterio 4: al cambiar a 'es' vuelve a español y actualiza documentElement.lang", async () => {
    localStorage.setItem("gfm-language", "en");
    render(
      <>
        <LanguageSelector />
        <LanguageProvider>
          <Probe testId="probe-a" />
        </LanguageProvider>
      </>
    );
    expect(screen.getByTestId("probe-a-title")).toHaveTextContent("Eat without worry");
    fireEvent.change(screen.getByRole("combobox", { name: "Language" }), { target: { value: "es" } });
    await waitFor(() => expect(screen.getByTestId("probe-a-title")).toHaveTextContent("Comer tranquilo"));
    expect(localStorage.getItem("gfm-language")).toBe("es");
    expect(document.documentElement.lang).toBe("es");
  });
});
