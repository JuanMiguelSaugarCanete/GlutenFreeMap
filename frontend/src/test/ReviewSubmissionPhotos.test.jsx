import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import ReviewSubmissionPhotos from "../components/ReviewSubmissionPhotos.jsx";

const SUBMISSION_ID = "00000000-0000-0000-0000-000000000001";
const photos = [
  { id: 10, objectKey: "k10", url: "k10", contentType: "image/jpeg", sizeBytes: 100 },
  { id: 11, objectKey: "k11", url: "k11", contentType: "image/jpeg", sizeBytes: 200 }
];

function mockFetch({ photoResponse = photos } = {}) {
  global.fetch = vi.fn((url) => {
    const u = String(url);
    if (u.includes(`/api/review/submissions/${SUBMISSION_ID}/photos`)) return Promise.resolve({ ok: true, json: async () => photoResponse });
    return Promise.resolve({ ok: false, json: async () => [] });
  });
}

describe("ReviewSubmissionPhotos panel de revisión", () => {
  beforeEach(() => { mockFetch(); });
  afterEach(() => { vi.restoreAllMocks(); });

  it("Escenario 1: propuesta con fotos muestra la galería y permite ver en tamaño completo", async () => {
    render(<ReviewSubmissionPhotos submissionId={SUBMISSION_ID} api="http://localhost:8080" />);
    await waitFor(() => expect(screen.getByTestId("photo-img")).toBeInTheDocument());
    expect(screen.getByText("1/2")).toBeInTheDocument();
    const urls = vi.mocked(global.fetch).mock.calls.map(([url]) => String(url));
    expect(urls.some((u) => u.includes(`/api/review/submissions/${SUBMISSION_ID}/photos`))).toBe(true);
    fireEvent.click(screen.getByRole("button", { name: /ver fotos en tamaño completo/i }));
    await waitFor(() => expect(screen.getByTestId("full-img")).toHaveAttribute("src", "http://localhost:8080/api/public/photos/10/content"));
    fireEvent.click(screen.getByRole("button", { name: /cerrar vista ampliada/i }));
    expect(screen.queryByTestId("full-img")).not.toBeInTheDocument();
  });

  it("Escenario 2: propuesta sin fotos muestra 'No hay fotos adjuntas'", async () => {
    mockFetch({ photoResponse: [] });
    render(<ReviewSubmissionPhotos submissionId={SUBMISSION_ID} api="http://localhost:8080" />);
    await waitFor(() => expect(screen.getByTestId("review-photos-empty")).toBeInTheDocument());
    expect(screen.getByText("No hay fotos adjuntas")).toBeInTheDocument();
    expect(screen.queryByTestId("photo-img")).not.toBeInTheDocument();
  });

  it("Escenario 2 (variante): un error de red se trata como propuesta sin fotos", async () => {
    global.fetch = vi.fn(() => Promise.reject(new Error("network")));
    render(<ReviewSubmissionPhotos submissionId={SUBMISSION_ID} api="http://localhost:8080" />);
    await waitFor(() => expect(screen.getByText("No hay fotos adjuntas")).toBeInTheDocument());
  });
});
