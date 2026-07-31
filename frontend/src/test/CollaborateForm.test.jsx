import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import CollaborateForm from "../components/CollaborateForm.jsx";

function fillStep1() {
  fireEvent.change(screen.getByLabelText(/Nombre del restaurante/i), { target: { value: "La Trastienda" } });
  fireEvent.change(screen.getByLabelText(/Tipo de comida/i), { target: { value: "Italiana" } });
  fireEvent.change(screen.getByLabelText(/Dirección/i), { target: { value: "Calle Mayor 1" } });
  fireEvent.change(screen.getByLabelText(/Código postal/i), { target: { value: "28001" } });
  fireEvent.change(screen.getByLabelText(/Localidad/i), { target: { value: "Madrid" } });
}

describe("CollaborateForm", () => {
  beforeEach(() => { global.fetch = vi.fn(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 4: envía la propuesta sin fotos y no llama al endpoint /photos", async () => {
    const fetchMock = vi.mocked(global.fetch);
    fetchMock.mockResolvedValueOnce({ ok: true, json: async () => ({ id: "00000000-0000-0000-0000-000000000001" }) });
    render(<CollaborateForm />);
    fillStep1();
    fireEvent.click(screen.getByRole("button", { name: /continuar/i }));
    fireEvent.click(screen.getByRole("button", { name: /enviar propuesta/i }));
    await waitFor(() => { expect(fetchMock).toHaveBeenCalled(); });
    const urls = fetchMock.mock.calls.map(([url]) => String(url));
    expect(urls.some((u) => u.includes("/api/public/submissions") && !u.includes("/menu") && !u.includes("/photos"))).toBe(true);
    expect(urls.some((u) => u.includes("/photos"))).toBe(false);
    expect(urls.some((u) => u.includes("/menu"))).toBe(false);
    await waitFor(() => { expect(screen.getByRole("heading", { name: /gracias/i })).toBeInTheDocument(); });
  });
});
