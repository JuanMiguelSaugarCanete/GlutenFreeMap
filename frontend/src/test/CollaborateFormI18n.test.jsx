import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import CollaborateForm from "../components/CollaborateForm.jsx";
import { LanguageProvider } from "../i18n/LanguageContext.jsx";

const renderForm = (lang) =>
  render(
    <LanguageProvider initialLang={lang}>
      <CollaborateForm />
    </LanguageProvider>
  );

const fillStep1 = (lang) => {
  const labels = lang === "en"
    ? { name: /Restaurant name/i, cuisine: /Cuisine type/i, address: /Address/i, postal: /Postal code/i, city: /City/i }
    : { name: /Nombre del restaurante/i, cuisine: /Tipo de comida/i, address: /Dirección/i, postal: /Código postal/i, city: /Localidad/i };
  fireEvent.change(screen.getByLabelText(labels.name), { target: { value: "El Buen Sabor" } });
  fireEvent.change(screen.getByLabelText(labels.cuisine), { target: { value: lang === "en" ? "Spanish" : "Española" } });
  fireEvent.change(screen.getByLabelText(labels.address), { target: { value: "Calle Mayor 3" } });
  fireEvent.change(screen.getByLabelText(labels.postal), { target: { value: "28001" } });
  fireEvent.change(screen.getByLabelText(labels.city), { target: { value: "Madrid" } });
};

describe("CollaborateForm i18n", () => {
  beforeEach(() => {
    global.fetch = vi.fn().mockResolvedValue({ ok: false });
  });
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("muestra los textos en español", () => {
    renderForm("es");
    expect(screen.getByText("Colabora con el mapa")).toBeInTheDocument();
    expect(screen.getByText(/Una mesa segura/)).toBeInTheDocument();
    expect(screen.getByLabelText("Nombre del restaurante")).toBeInTheDocument();
    expect(screen.getByText("1. El lugar")).toBeInTheDocument();
    expect(screen.getByText("Paso 1 de 2")).toBeInTheDocument();
  });

  it("muestra los textos en inglés", () => {
    renderForm("en");
    expect(screen.getByText("Collaborate with the map")).toBeInTheDocument();
    expect(screen.getByText(/A safe table/)).toBeInTheDocument();
    expect(screen.getByLabelText("Cuisine type")).toBeInTheDocument();
    expect(screen.getByText("1. The place")).toBeInTheDocument();
    expect(screen.getByText("Step 1 of 2")).toBeInTheDocument();
  });

  it("navega al paso del menú en español", () => {
    renderForm("es");
    fillStep1("es");
    fireEvent.click(screen.getByRole("button", { name: /Continuar/i }));
    expect(screen.getByText("Comparte su menú")).toBeInTheDocument();
    expect(screen.getByText(/Descárgala aquí/i)).toBeInTheDocument();
  });

  it("traduce el paso del menú en inglés", () => {
    renderForm("en");
    fillStep1("en");
    fireEvent.click(screen.getByRole("button", { name: /Continue/i }));
    expect(screen.getByText("Share its menu")).toBeInTheDocument();
    expect(screen.getByText(/Download it here/i)).toBeInTheDocument();
  });

  it("muestra el error de envío en español", async () => {
    global.fetch = vi.fn().mockResolvedValue({ ok: false });
    renderForm("es");
    fillStep1("es");
    fireEvent.click(screen.getByRole("button", { name: /Continuar/i }));
    fireEvent.click(screen.getByRole("button", { name: /Enviar propuesta/i }));
    await waitFor(() => expect(screen.getByText(/No hemos podido enviar/i)).toBeInTheDocument());
  });

  it("muestra la pantalla de éxito al enviar", async () => {
    global.fetch = vi.fn().mockResolvedValue({ ok: true, json: async () => ({ id: 1 }) });
    renderForm("en");
    fillStep1("en");
    fireEvent.click(screen.getByRole("button", { name: /Continue/i }));
    fireEvent.click(screen.getByRole("button", { name: /Submit proposal/i }));
    await waitFor(() => expect(screen.getByText(/Thank you for contributing/i)).toBeInTheDocument());
  });
});
