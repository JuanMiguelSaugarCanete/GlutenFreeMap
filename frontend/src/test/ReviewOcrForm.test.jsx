import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import ReviewOcrForm from "../components/ReviewOcrForm.jsx";

const SUBMISSION_ID = "00000000-0000-0000-0000-000000000042";
const OCR_TEXT = "Menú\n1. Paella de verduras\n2. Pollo asado sin gluten";
const CORRECTED = "Menú\n1. Paella de verduras\n2. Pollo asado (sin gluten)";

function mockFetch() {
  global.fetch = vi.fn(() => Promise.resolve({ ok: true, status: 202, json: async () => ({ ok: true }) }));
}

function ocrCalls() {
  return vi.mocked(global.fetch).mock.calls.filter(([url]) => String(url).includes(`/api/public/submissions/${SUBMISSION_ID}/ocr`));
}

describe("ReviewOcrForm", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: muestra el texto OCR en un textarea editable y permite corregirlo", () => {
    render(<ReviewOcrForm id={SUBMISSION_ID} text={OCR_TEXT} />);
    const textarea = screen.getByLabelText(/texto extraído por ocr/i);
    expect(textarea).toHaveValue(OCR_TEXT);
    fireEvent.change(textarea, { target: { value: CORRECTED } });
    expect(textarea).toHaveValue(CORRECTED);
  });

  it("Escenario 2: al corregir el texto y pulsar Enviar hace POST con el texto corregido", async () => {
    render(<ReviewOcrForm id={SUBMISSION_ID} text={OCR_TEXT} />);
    fireEvent.change(screen.getByLabelText(/texto extraído por ocr/i), { target: { value: CORRECTED } });
    fireEvent.click(screen.getByRole("button", { name: /^enviar$/i }));
    await waitFor(() => expect(ocrCalls().length).toBe(1));
    const [url, options] = ocrCalls()[0];
    expect(String(url)).toContain(`/api/public/submissions/${SUBMISSION_ID}/ocr`);
    expect(options.method).toBe("POST");
    expect(JSON.parse(options.body)).toEqual({ text: CORRECTED });
  });

  it("Escenario 3: al pulsar Enviar sin revisar envía el texto sin modificar", async () => {
    render(<ReviewOcrForm id={SUBMISSION_ID} text={OCR_TEXT} />);
    fireEvent.change(screen.getByLabelText(/texto extraído por ocr/i), { target: { value: CORRECTED } });
    fireEvent.click(screen.getByRole("button", { name: /enviar sin revisar/i }));
    await waitFor(() => expect(ocrCalls().length).toBe(1));
    const [url, options] = ocrCalls()[0];
    expect(String(url)).toContain(`/api/public/submissions/${SUBMISSION_ID}/ocr`);
    expect(JSON.parse(options.body)).toEqual({ text: OCR_TEXT });
  });
});
