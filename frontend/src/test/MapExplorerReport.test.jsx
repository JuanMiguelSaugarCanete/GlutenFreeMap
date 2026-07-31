import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import MapExplorer from "../components/MapExplorer.jsx";
import { LanguageProvider } from "../i18n/LanguageContext.jsx";

vi.mock("leaflet", () => {
  const chainable = () => {
    const obj = {
      addTo: vi.fn(() => obj),
      bindTooltip: vi.fn(() => obj),
      on: vi.fn(() => obj),
      setView: vi.fn(() => obj),
      fitBounds: vi.fn(() => obj),
      remove: vi.fn(() => obj)
    };
    return obj;
  };
  const map = chainable();
  return {
    default: {
      map: vi.fn(() => map),
      tileLayer: vi.fn(() => chainable()),
      rectangle: vi.fn(() => chainable()),
      circleMarker: vi.fn(() => chainable())
    }
  };
});

const restaurants = [
  { id: "00000000-0000-0000-0000-000000000001", name: "La Trastienda", cuisineType: "Mediterránea", locality: "Madrid", postalCode: "28004", fullyGlutenFree: true, address: "Calle de Fuencarral, 52", latitude: 40.425, longitude: -3.699 },
  { id: "00000000-0000-0000-0000-000000000002", name: "Casa Nueva", cuisineType: "Italiana", locality: "Madrid", postalCode: "28012", fullyGlutenFree: false, address: "Lavapiés, 18", latitude: 40.409, longitude: -3.701 }
];

function mockFetch(options = {}) {
  const reportResponse = options.reportStatus === 409
    ? { ok: false, status: 409, json: async () => ({}) }
    : { ok: true, status: 201, json: async () => ({ id: "00000000-0000-0000-0000-000000000010" }) };
  global.fetch = vi.fn((url) => {
    const u = String(url);
    if (u.includes("/reports")) return Promise.resolve(reportResponse);
    if (u.includes("/photos")) return Promise.resolve({ ok: true, json: async () => [] });
    if (u.includes("/dishes")) return Promise.resolve({ ok: true, json: async () => [] });
    if (u.includes("/restaurants")) return Promise.resolve({ ok: true, json: async () => restaurants });
    return Promise.resolve({ ok: false, json: async () => [] });
  });
}

const renderMap = () =>
  render(
    <LanguageProvider initialLang="es">
      <MapExplorer />
    </LanguageProvider>
  );

const expandPopup = async () => {
  await waitFor(() => expect(screen.getByRole("button", { name: /La Trastienda/i })).toBeInTheDocument());
  fireEvent.click(screen.getByRole("button", { name: /La Trastienda/i }));
  fireEvent.click(screen.getByRole("button", { name: "Ver más información" }));
  await waitFor(() => expect(screen.getByText(/Platos del menú/i)).toBeInTheDocument());
};

describe("MapExplorer reporte (HHUU-013)", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: el popup expandido muestra el botón Reportar", async () => {
    renderMap();
    await expandPopup();
    expect(screen.getByRole("button", { name: /reportar este restaurante/i })).toBeInTheDocument();
  });

  it("Escenario 2: al enviar con motivo hace POST con X-Client-Id y body correcto y muestra éxito", async () => {
    renderMap();
    await expandPopup();
    fireEvent.click(screen.getByRole("button", { name: /reportar este restaurante/i }));
    fireEvent.change(screen.getByLabelText(/motivo/i), { target: { value: "closed" } });
    fireEvent.click(screen.getByRole("button", { name: /enviar reporte/i }));
    await waitFor(() => expect(screen.getByText(/gracias, tu reporte ha sido enviado/i)).toBeInTheDocument());
    const call = vi.mocked(global.fetch).mock.calls.find(([url]) => String(url).includes("/reports"));
    expect(call).toBeDefined();
    const [, options] = call;
    expect(options.method).toBe("POST");
    expect(options.headers["Content-Type"]).toBe("application/json");
    expect(options.headers["X-Client-Id"]).toBeTruthy();
    expect(String(call[0])).toContain("/api/public/restaurants/00000000-0000-0000-0000-000000000001/reports");
    expect(JSON.parse(options.body)).toEqual({ reason: "closed", comment: null });
  });

  it("Escenario 3: si la respuesta es 409 muestra 'Ya has reportado este restaurante'", async () => {
    mockFetch({ reportStatus: 409 });
    renderMap();
    await expandPopup();
    fireEvent.click(screen.getByRole("button", { name: /reportar este restaurante/i }));
    fireEvent.change(screen.getByLabelText(/motivo/i), { target: { value: "closed" } });
    fireEvent.click(screen.getByRole("button", { name: /enviar reporte/i }));
    await waitFor(() => expect(screen.getByText("Ya has reportado este restaurante")).toBeInTheDocument());
  });

  it("Escenario 4: el motivo se envía como valor clave (closed/incorrect/not-gluten-free/other)", async () => {
    renderMap();
    await expandPopup();
    fireEvent.click(screen.getByRole("button", { name: /reportar este restaurante/i }));
    fireEvent.change(screen.getByLabelText(/motivo/i), { target: { value: "not-gluten-free" } });
    fireEvent.change(screen.getByLabelText(/comentario/i), { target: { value: "Siguen sirviendo pan con gluten" } });
    fireEvent.click(screen.getByRole("button", { name: /enviar reporte/i }));
    await waitFor(() => expect(screen.getByText(/gracias, tu reporte ha sido enviado/i)).toBeInTheDocument());
    const call = vi.mocked(global.fetch).mock.calls.find(([url]) => String(url).includes("/reports"));
    expect(call).toBeDefined();
    const [, options] = call;
    expect(JSON.parse(options.body)).toEqual({ reason: "not-gluten-free", comment: "Siguen sirviendo pan con gluten" });
    expect(screen.queryByText(/ya no es sin gluten/i)).not.toBeInTheDocument();
  });
});
