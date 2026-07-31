import { describe, it, expect, vi } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import MenuUploader from "../components/MenuUploader.jsx";

const makeFile = (name, type, size) => new File([new Uint8Array(size)], name, { type });

describe("MenuUploader", () => {
  it("Escenario 1: una imagen JPG de 2MB se acepta, muestra preview y notifica el archivo", () => {
    const onChange = vi.fn();
    const { rerender } = render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    const file = makeFile("menu.jpg", "image/jpeg", 2 * 1024 * 1024);
    fireEvent.change(input, { target: { files: [file] } });
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange.mock.calls[0][0]).toBe(file);
    rerender(<MenuUploader value={file} onChange={onChange} />);
    expect(screen.getByRole("img", { name: "menu.jpg" })).toBeInTheDocument();
    expect(screen.getByText("menu.jpg")).toBeInTheDocument();
    expect(screen.getByText("1/1")).toBeInTheDocument();
  });

  it("Escenario 1 (variante): acepta PNG además de JPEG", () => {
    const onChange = vi.fn();
    const { rerender } = render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    fireEvent.change(input, { target: { files: [makeFile("menu.png", "image/png", 1024)] } });
    const file = onChange.mock.calls[0][0];
    rerender(<MenuUploader value={file} onChange={onChange} />);
    expect(screen.getByRole("img")).toBeInTheDocument();
  });

  it("Escenario 2: un PDF de 1MB se acepta y muestra preview de documento (no imagen)", () => {
    const onChange = vi.fn();
    const { rerender } = render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    const file = makeFile("menu.pdf", "application/pdf", 1024 * 1024);
    fireEvent.change(input, { target: { files: [file] } });
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange.mock.calls[0][0]).toBe(file);
    rerender(<MenuUploader value={file} onChange={onChange} />);
    expect(screen.queryByRole("img")).not.toBeInTheDocument();
    expect(screen.getByText("menu.pdf")).toBeInTheDocument();
    expect(screen.getByText("1/1")).toBeInTheDocument();
  });

  it("Escenario 3: el preview permite quitar el archivo antes de enviar", () => {
    const onChange = vi.fn();
    const file = makeFile("menu.pdf", "application/pdf", 100);
    render(<MenuUploader value={file} onChange={onChange} />);
    fireEvent.click(screen.getByRole("button", { name: /quitar menu\.pdf/i }));
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange.mock.calls[0][0]).toBeNull();
  });

  it("Escenario 2 (variante): un .docx se rechaza indicando que solo se aceptan JPG, PNG o PDF", () => {
    const onChange = vi.fn();
    render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    fireEvent.change(input, { target: { files: [makeFile("menu.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 100)] } });
    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toMatch(/JPG, PNG o PDF/);
  });

  it("Escenario 2 (variante): un archivo de 11MB se rechaza indicando el límite de 10MB", () => {
    const onChange = vi.fn();
    render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    fireEvent.change(input, { target: { files: [makeFile("huge.pdf", "application/pdf", 11 * 1024 * 1024)] } });
    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toMatch(/10\s?MB/);
  });

  it("Tras un archivo inválido se puede volver a seleccionar uno válido y el error desaparece", () => {
    const onChange = vi.fn();
    const { rerender } = render(<MenuUploader value={null} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar menú/i);
    fireEvent.change(input, { target: { files: [makeFile("bad.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 10)] } });
    expect(onChange).not.toHaveBeenCalled();
    const file = makeFile("menu.png", "image/png", 100);
    fireEvent.change(input, { target: { files: [file] } });
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange.mock.calls[0][0]).toBe(file);
    rerender(<MenuUploader value={file} onChange={onChange} />);
    expect(screen.getByRole("img")).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
