import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import MapExplorer from "../components/MapExplorer.jsx";
import { LanguageProvider, useLanguage } from "../i18n/LanguageContext.jsx";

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

function mockFetch() {
  global.fetch = vi.fn((url) => {
    const u = String(url);
    if (u.includes("/photos")) return Promise.resolve({ ok: true, json: async () => [] });
    if (u.includes("/dishes")) return Promise.resolve({ ok: true, json: async () => [] });
    if (u.includes("/restaurants")) return Promise.resolve({ ok: true, json: async () => restaurants });
    return Promise.resolve({ ok: false, json: async () => [] });
  });
}

const renderLanguage = (lang) =>
  render(
    <LanguageProvider initialLang={lang}>
      <MapExplorer />
    </LanguageProvider>
  );

const expand = async (name, toggle) => {
  fireEvent.click(screen.getByRole("button", { name: new RegExp(name, "i") }));
  fireEvent.click(screen.getByRole("button", { name: new RegExp(toggle, "i") }));
  await waitFor(() => expect(screen.getByText(/Platos del menú|Menu dishes/i)).toBeInTheDocument());
};

function Switcher() {
  const { setLang } = useLanguage();
  return (
    <div>
      <button onClick={() => setLang("en")}>switch language</button>
      <MapExplorer />
    </div>
  );
}

describe("MapExplorer i18n (HHUU-010)", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: con español se muestran los textos del mapa en español", () => {
    renderLanguage("es");
    expect(screen.getByText("Explora cerca de ti")).toBeInTheDocument();
    expect(screen.getByText(/Comer tranquilo/)).toBeInTheDocument();
    expect(screen.getByText("empieza aquí.")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("Ciudad, barrio o código postal")).toBeInTheDocument();
    expect(screen.getByText("Busca a tu manera")).toBeInTheDocument();
    expect(screen.getByText("Solo 100% sin gluten")).toBeInTheDocument();
  });

  it("Escenario 2: con inglés se muestran los textos del mapa en inglés", () => {
    renderLanguage("en");
    expect(screen.getByText("Explore nearby")).toBeInTheDocument();
    expect(screen.getByText(/Eat without worry/)).toBeInTheDocument();
    expect(screen.getByText("it starts here.")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("City, neighborhood or postal code")).toBeInTheDocument();
    expect(screen.getByText("Search your way")).toBeInTheDocument();
    expect(screen.getByText("100% gluten-free only")).toBeInTheDocument();
    expect(screen.queryByText("Busca a tu manera")).not.toBeInTheDocument();
  });

  it("Escenario 3: filtros, placeholders y contador traducidos al inglés", async () => {
    renderLanguage("en");
    await waitFor(() => expect(screen.getByText("2 places to discover")).toBeInTheDocument());
    expect(screen.getByPlaceholderText("City, neighborhood or postal code")).toBeInTheDocument();
    expect(screen.getByText("100% gluten-free only")).toBeInTheDocument();
    expect(screen.getByText("Options")).toBeInTheDocument();
  });

  it("Escenario 3 (es): filtros, placeholders y contador en español", async () => {
    renderLanguage("es");
    await waitFor(() => expect(screen.getByText("2 sitios para descubrir")).toBeInTheDocument());
    expect(screen.getByPlaceholderText("Ciudad, barrio o código postal")).toBeInTheDocument();
    expect(screen.getByText("Solo 100% sin gluten")).toBeInTheDocument();
    expect(screen.getByText("Opciones")).toBeInTheDocument();
  });

  it("Escenario 4: popup del restaurante traducido al inglés", async () => {
    renderLanguage("en");
    await waitFor(() => expect(screen.getByRole("button", { name: /La Trastienda/i })).toBeInTheDocument());
    await expand("La Trastienda", "View more information");
    expect(screen.getByText("100% GLUTEN-FREE")).toBeInTheDocument();
    expect(screen.getByText("Menu dishes")).toBeInTheDocument();
    expect(screen.getByText("Address")).toBeInTheDocument();
    expect(screen.getByText("Coordinates")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Open in Google Maps/ })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Center on map" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "View less information" })).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText(/No dishes shared for this place yet/i)).toBeInTheDocument());
  });

  it("Escenario 4 (es): popup del restaurante traducido al español", async () => {
    renderLanguage("es");
    await waitFor(() => expect(screen.getByRole("button", { name: /Casa Nueva/i })).toBeInTheDocument());
    await expand("Casa Nueva", "Ver más información");
    expect(screen.getByText("CON OPCIONES SIN GLUTEN")).toBeInTheDocument();
    expect(screen.getByText("Platos del menú")).toBeInTheDocument();
    expect(screen.getByText("Dirección")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Abrir en Google Maps/ })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Centrar en el mapa" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Ver menos información" })).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText(/Aún no hay platos compartidos para este sitio/i)).toBeInTheDocument());
  });

  it("Cambiar el idioma actualiza los textos del mapa", () => {
    render(<LanguageProvider initialLang="es"><Switcher /></LanguageProvider>);
    expect(screen.getByText("Busca a tu manera")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "switch language" }));
    expect(screen.getByText("Search your way")).toBeInTheDocument();
    expect(screen.queryByText("Busca a tu manera")).not.toBeInTheDocument();
  });
});
