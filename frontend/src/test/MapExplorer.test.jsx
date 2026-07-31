import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import MapExplorer from "../components/MapExplorer.jsx";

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

const RESTAURANT_ID = "00000000-0000-0000-0000-000000000001";
const restaurants = [
  { id: RESTAURANT_ID, name: "La Trastienda", cuisineType: "Mediterránea", locality: "Madrid", postalCode: "28004", fullyGlutenFree: true, address: "Calle de Fuencarral, 52", latitude: 40.425, longitude: -3.699 },
  { id: "00000000-0000-0000-0000-000000000002", name: "Casa Nueva", cuisineType: "Italiana", locality: "Madrid", postalCode: "28012", fullyGlutenFree: false, address: "Lavapiés, 18", latitude: 40.409, longitude: -3.701 }
];
const photos = [
  { id: 10, objectKey: "k10", url: "k10", contentType: "image/jpeg", sizeBytes: 100 },
  { id: 11, objectKey: "k11", url: "k11", contentType: "image/jpeg", sizeBytes: 200 }
];

function mockFetch({ photoResponse = photos } = {}) {
  global.fetch = vi.fn((url) => {
    const u = String(url);
    if (u.includes("/photos")) return Promise.resolve({ ok: true, json: async () => photoResponse });
    if (u.includes("/dishes")) return Promise.resolve({ ok: true, json: async () => [] });
    if (u.includes("/restaurants")) return Promise.resolve({ ok: true, json: async () => restaurants });
    return Promise.resolve({ ok: false, json: async () => [] });
  });
}

const selectAndExpand = async () => {
  fireEvent.click(screen.getByRole("button", { name: /La Trastienda/i }));
  fireEvent.click(screen.getByRole("button", { name: /ver m(á|a)s informaci(ó|o)n/i }));
};

describe("MapExplorer galería de fotos", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: al expandir el popup carga las fotos del restaurante y muestra la galería", async () => {
    render(<MapExplorer />);
    await waitFor(() => expect(screen.getByRole("button", { name: /Casa Nueva/i })).toBeInTheDocument());
    await selectAndExpand();
    await waitFor(() => expect(screen.getByTestId("photo-img")).toHaveAttribute("src", "http://localhost:8080/api/public/photos/10/content"));
    expect(screen.getByTestId("photo-img")).toHaveAttribute("loading", "lazy");
    expect(screen.getByText("1/2")).toBeInTheDocument();
    const urls = vi.mocked(global.fetch).mock.calls.map(([url]) => String(url));
    expect(urls.some((u) => u.includes(`/api/public/restaurants/${RESTAURANT_ID}/photos`))).toBe(true);
  });

  it("Escenario 2: al expandir un restaurante sin fotos muestra el placeholder", async () => {
    mockFetch({ photoResponse: [] });
    render(<MapExplorer />);
    await waitFor(() => expect(screen.getByRole("button", { name: /Casa Nueva/i })).toBeInTheDocument());
    await selectAndExpand();
    await waitFor(() => expect(screen.getByTestId("photo-placeholder")).toBeInTheDocument());
    expect(screen.getByText(/no hay fotos compartidas para este sitio/i)).toBeInTheDocument();
    expect(screen.queryByTestId("photo-img")).not.toBeInTheDocument();
  });

  it("Escenario 1 (variante): la galería no rompe el carrusel de platos del menú", async () => {
    render(<MapExplorer />);
    await waitFor(() => expect(screen.getByRole("button", { name: /Casa Nueva/i })).toBeInTheDocument());
    await selectAndExpand();
    await waitFor(() => expect(screen.getByTestId("photo-img")).toBeInTheDocument());
    expect(screen.getByText(/Platos del menú/i)).toBeInTheDocument();
  });
});
