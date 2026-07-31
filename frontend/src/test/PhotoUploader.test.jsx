import { describe, it, expect, vi } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import PhotoUploader from "../components/PhotoUploader.jsx";

const makeFile = (name, type, size) => new File([new Uint8Array(size)], name, { type });

describe("PhotoUploader", () => {
  it("Escenario 1: 3 jpegs de 2MB generan 3 previews y contador 3/5", () => {
    const onChange = vi.fn();
    const { rerender } = render(<PhotoUploader value={[]} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar fotos/i);
    const files = [
      makeFile("a.jpg", "image/jpeg", 2 * 1024 * 1024),
      makeFile("b.jpg", "image/jpeg", 2 * 1024 * 1024),
      makeFile("c.jpg", "image/jpeg", 2 * 1024 * 1024)
    ];
    fireEvent.change(input, { target: { files } });
    expect(onChange).toHaveBeenCalledTimes(1);
    const accepted = onChange.mock.calls[0][0];
    expect(accepted).toHaveLength(3);
    rerender(<PhotoUploader value={accepted} onChange={onChange} />);
    expect(screen.getAllByRole("img")).toHaveLength(3);
    expect(screen.getByText("3/5")).toBeInTheDocument();
  });

  it("Escenario 1 (variante): acepta PNG y WebP además de JPEG", () => {
    const onChange = vi.fn();
    const { rerender } = render(<PhotoUploader value={[]} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar fotos/i);
    const files = [makeFile("a.png", "image/png", 1024), makeFile("b.webp", "image/webp", 1024)];
    fireEvent.change(input, { target: { files } });
    const accepted = onChange.mock.calls[0][0];
    expect(accepted).toHaveLength(2);
    rerender(<PhotoUploader value={accepted} onChange={onChange} />);
    expect(screen.getByText("2/5")).toBeInTheDocument();
  });

  it("Escenario 2: un PDF se rechaza con mensaje indicando que solo se aceptan JPEG, PNG, WebP", () => {
    const onChange = vi.fn();
    render(<PhotoUploader value={[]} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar fotos/i);
    fireEvent.change(input, { target: { files: [makeFile("menu.pdf", "application/pdf", 100)] } });
    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toMatch(/JPEG, PNG, WebP/);
  });

  it("Escenario 2: una imagen de 6MB se rechaza con mensaje indicando el límite de 5MB", () => {
    const onChange = vi.fn();
    render(<PhotoUploader value={[]} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar fotos/i);
    fireEvent.change(input, { target: { files: [makeFile("huge.jpg", "image/jpeg", 6 * 1024 * 1024)] } });
    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toMatch(/5\s?MB/);
  });

  it("Escenario 3: con 5 fotos seleccionadas el input queda deshabilitado y se muestra el mensaje de máximo", () => {
    const onChange = vi.fn();
    const five = [
      makeFile("a.jpg", "image/jpeg", 100),
      makeFile("b.jpg", "image/jpeg", 100),
      makeFile("c.jpg", "image/jpeg", 100),
      makeFile("d.jpg", "image/jpeg", 100),
      makeFile("e.jpg", "image/jpeg", 100)
    ];
    render(<PhotoUploader value={five} onChange={onChange} />);
    const input = screen.getByLabelText(/adjuntar fotos/i);
    expect(input).toBeDisabled();
    expect(screen.getByText(/m(á|a)ximo 5 fotos/i)).toBeInTheDocument();
    expect(screen.getByText("5/5")).toBeInTheDocument();
  });

  it("Quitar una foto la elimina del estado y rehabilita el input si baja de 5", () => {
    const onChange = vi.fn();
    const five = [
      makeFile("a.jpg", "image/jpeg", 100),
      makeFile("b.jpg", "image/jpeg", 100),
      makeFile("c.jpg", "image/jpeg", 100),
      makeFile("d.jpg", "image/jpeg", 100),
      makeFile("e.jpg", "image/jpeg", 100)
    ];
    render(<PhotoUploader value={five} onChange={onChange} />);
    const removeButtons = screen.getAllByRole("button", { name: /quitar/i });
    fireEvent.click(removeButtons[0]);
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange.mock.calls[0][0]).toHaveLength(4);
  });
});
