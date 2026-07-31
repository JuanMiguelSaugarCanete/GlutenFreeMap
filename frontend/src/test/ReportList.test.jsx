import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor, within } from "@testing-library/react";
import ReportList from "../components/ReportList.jsx";
import { LanguageProvider } from "../i18n/LanguageContext.jsx";

const REPORTS = [
  { id: "00000000-0000-0000-0000-000000000001", submissionId: "00000000-0000-0000-0000-000000000101", restaurantName: "La Trastienda", reason: "Contaminación cruzada", comment: "Sirven pan normal junto a la comida sin gluten.", status: "PENDING", createdAt: "2026-07-30T10:00:00Z" },
  { id: "00000000-0000-0000-0000-000000000002", submissionId: "00000000-0000-0000-0000-000000000102", restaurantName: "Masa Madre", reason: "Información incorrecta", comment: "El menú sin gluten ya no existe.", status: "RESOLVED", createdAt: "2026-07-29T09:00:00Z" }
];

function mockFetch(body) { global.fetch = vi.fn(() => Promise.resolve({ ok: true, json: async () => body })); }

const renderList = () => render(<LanguageProvider initialLang="es"><ReportList /></LanguageProvider>);

describe("ReportList", () => {
  beforeEach(() => { mockFetch(REPORTS); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: renderiza la lista con nombre, motivo, comentario y estado", async () => {
    renderList();
    expect(await screen.findByText("La Trastienda")).toBeInTheDocument();
    expect(screen.getByText("Masa Madre")).toBeInTheDocument();
    expect(screen.getByText("Contaminación cruzada")).toBeInTheDocument();
    expect(screen.getByText("Sirven pan normal junto a la comida sin gluten.")).toBeInTheDocument();
    const row = screen.getByText("La Trastienda").closest("li");
    expect(within(row).getByText("Pendientes")).toBeInTheDocument();
  });

  it("Escenario 2: al cambiar el filtro a REJECTED recarga con status=REJECTED", async () => {
    renderList();
    await screen.findByText("La Trastienda");
    fireEvent.change(screen.getByRole("combobox"), { target: { value: "REJECTED" } });
    await waitFor(() => expect(vi.mocked(global.fetch)).toHaveBeenLastCalledWith(expect.stringContaining("status=REJECTED")));
  });

  it("Escenario 3: estado vacío muestra el mensaje empty", async () => {
    mockFetch([]);
    renderList();
    expect(await screen.findByText("No hay reportes con ese estado.")).toBeInTheDocument();
  });

  it("Escenario 4: error de red muestra el mensaje de error", async () => {
    global.fetch = vi.fn(() => Promise.reject(new Error("Network down")));
    renderList();
    expect(await screen.findByText("No se han podido cargar los reportes.")).toBeInTheDocument();
  });
});
