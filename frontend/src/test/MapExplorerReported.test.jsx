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
      circleMarker: vi.fn(() => chainable()),
      marker: vi.fn(() => chainable()),
      divIcon: vi.fn(() => ({})),
      icon: vi.fn(() => ({}))
    }
  };
});

const REPORTED_ID = "00000000-0000-0000-0000-000000000001";
const restaurants = [
  { id: REPORTED_ID, name: "La Trastienda", cuisineType: "Mediterránea", locality: "Madrid", postalCode: "28004", fullyGlutenFree: true, address: "Calle de Fuencarral, 52", latitude: 40.425, longitude: -3.699 },
  { id: "00000000-0000-0000-0000-000000000002", name: "Casa Nueva", cuisineType: "Italiana", locality: "Madrid", postalCode: "28012", fullyGlutenFree: false, address: "Lavapiés, 18", latitude: 40.409, longitude: -3.701 }
];

function mockFetch() {
  global.fetch = vi.fn((url) => {
    const u = String(url);
    if (u.includes("/reported-ids")) return Promise.resolve({ ok: true, json: async () => [REPORTED_ID] });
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

describe("MapExplorer reportado (HHUU-016)", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: el restaurante con reportes PENDING muestra un badge en la lista y el otro no", async () => {
    renderMap();
    await waitFor(() => expect(screen.getByText("La Trastienda")).toBeInTheDocument());
    expect(screen.getByRole("img", { name: "Reportado" })).toBeInTheDocument();
    const cleanCard = screen.getByText("Casa Nueva").closest("button");
    expect(cleanCard.querySelector(".reported-badge")).toBeNull();
  });

  it("Escenario 2: al abrir el popup de un restaurante reportado se muestra la advertencia", async () => {
    renderMap();
    await waitFor(() => expect(screen.getByText("La Trastienda")).toBeInTheDocument());
    fireEvent.click(screen.getByRole("button", { name: /La Trastienda/i }));
    expect(await screen.findByText(/tiene reportes pendientes de revisión/i)).toBeInTheDocument();
  });

  it("Escenario 3: el popup de un restaurante sin reportes no muestra la advertencia", async () => {
    renderMap();
    await waitFor(() => expect(screen.getByText("Casa Nueva")).toBeInTheDocument());
    fireEvent.click(screen.getByRole("button", { name: /Casa Nueva/i }));
    await waitFor(() => expect(screen.getByRole("button", { name: "Cerrar" })).toBeInTheDocument());
    expect(screen.queryByText(/tiene reportes pendientes de revisión/i)).not.toBeInTheDocument();
  });
});
