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

describe("ReportList · resolución (HHUU-015)", () => {
  beforeEach(() => { mockFetch(REPORTS); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: aprobar un reporte PENDING hace POST y lo quita de la lista", async () => {
    const REPORT_ID = REPORTS[0].id;
    global.fetch = vi.fn((url) => {
      if (String(url).includes(`/api/review/reports/${REPORT_ID}`)) {
        return Promise.resolve({ ok: true, json: async () => ({ ...REPORTS[0], status: "RESOLVED" }) });
      }
      return Promise.resolve({ ok: true, json: async () => REPORTS });
    });
    renderList();
    await screen.findByText("La Trastienda");
    const row = screen.getByText("La Trastienda").closest("li");
    fireEvent.click(within(row).getByRole("button", { name: "Aprobar" }));
    await waitFor(() => expect(screen.queryByText("La Trastienda")).not.toBeInTheDocument());
    expect(vi.mocked(global.fetch)).toHaveBeenCalledWith(
      expect.stringContaining(`/api/review/reports/${REPORT_ID}`),
      expect.objectContaining({ method: "POST", body: JSON.stringify({ approved: true, comment: "" }) })
    );
  });

  it("Escenario 2: rechazar un reporte PENDING hace POST con approved=false", async () => {
    const REPORT_ID = REPORTS[0].id;
    global.fetch = vi.fn((url) => {
      if (String(url).includes(`/api/review/reports/${REPORT_ID}`)) {
        return Promise.resolve({ ok: true, json: async () => ({ ...REPORTS[0], status: "REJECTED" }) });
      }
      return Promise.resolve({ ok: true, json: async () => REPORTS });
    });
    renderList();
    await screen.findByText("La Trastienda");
    const row = screen.getByText("La Trastienda").closest("li");
    fireEvent.click(within(row).getByRole("button", { name: "Rechazar" }));
    await waitFor(() => expect(vi.mocked(global.fetch)).toHaveBeenCalledWith(
      expect.stringContaining(`/api/review/reports/${REPORT_ID}`),
      expect.objectContaining({ method: "POST", body: JSON.stringify({ approved: false, comment: "" }) })
    ));
  });

  it("Escenario 3: error en la resolución muestra el mensaje de error", async () => {
    const REPORT_ID = REPORTS[0].id;
    global.fetch = vi.fn((url) => {
      if (String(url).includes(`/api/review/reports/${REPORT_ID}`)) {
        return Promise.resolve({ ok: false, status: 400 });
      }
      return Promise.resolve({ ok: true, json: async () => REPORTS });
    });
    renderList();
    await screen.findByText("La Trastienda");
    const row = screen.getByText("La Trastienda").closest("li");
    fireEvent.click(within(row).getByRole("button", { name: "Aprobar" }));
    expect(await screen.findByTestId("resolve-error")).toHaveTextContent("No se ha podido resolver el reporte.");
  });

  it("Escenario 4: el comentario del admin se envía en el body del POST", async () => {
    const REPORT_ID = REPORTS[0].id;
    global.fetch = vi.fn((url) => {
      if (String(url).includes(`/api/review/reports/${REPORT_ID}`)) {
        return Promise.resolve({ ok: true, json: async () => ({ ...REPORTS[0], status: "REJECTED" }) });
      }
      return Promise.resolve({ ok: true, json: async () => REPORTS });
    });
    renderList();
    await screen.findByText("La Trastienda");
    const row = screen.getByText("La Trastienda").closest("li");
    fireEvent.change(within(row).getByPlaceholderText("Comentario (opcional)"), { target: { value: "No procede" } });
    fireEvent.click(within(row).getByRole("button", { name: "Rechazar" }));
    await waitFor(() => expect(vi.mocked(global.fetch)).toHaveBeenCalledWith(
      expect.stringContaining(`/api/review/reports/${REPORT_ID}`),
      expect.objectContaining({ method: "POST", body: JSON.stringify({ approved: false, comment: "No procede" }) })
    ));
  });
});
