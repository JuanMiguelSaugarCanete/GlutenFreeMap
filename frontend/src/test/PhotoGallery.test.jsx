import { describe, it, expect } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import PhotoGallery from "../components/PhotoGallery.jsx";

const photos = [
  { id: 1, objectKey: "k1", url: "k1", contentType: "image/jpeg", sizeBytes: 100 },
  { id: 2, objectKey: "k2", url: "k2", contentType: "image/jpeg", sizeBytes: 200 }
];

const src = (id) => `http://test/api/public/photos/${id}/content`;

describe("PhotoGallery", () => {
  it("Escenario 1: muestra la galería con lazy loading y contador cuando hay fotos", () => {
    render(<PhotoGallery photos={photos} loading={false} api="http://test" />);
    const img = screen.getByTestId("photo-img");
    expect(img).toHaveAttribute("src", src(1));
    expect(img).toHaveAttribute("loading", "lazy");
    expect(screen.getByText("1/2")).toBeInTheDocument();
    expect(screen.getByTestId("photo-gallery")).toBeInTheDocument();
  });

  it("Escenario 1: navegación siguiente/anterior cambia la foto y el contador", () => {
    render(<PhotoGallery photos={photos} loading={false} api="http://test" />);
    fireEvent.click(screen.getByRole("button", { name: /siguiente foto/i }));
    expect(screen.getByTestId("photo-img")).toHaveAttribute("src", src(2));
    expect(screen.getByText("2/2")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /foto anterior/i }));
    expect(screen.getByTestId("photo-img")).toHaveAttribute("src", src(1));
    expect(screen.getByText("1/2")).toBeInTheDocument();
  });

  it("Escenario 1 (variante): el carrusel hace wrap-around desde la última foto", () => {
    render(<PhotoGallery photos={photos} loading={false} api="http://test" />);
    fireEvent.click(screen.getByRole("button", { name: /siguiente foto/i }));
    fireEvent.click(screen.getByRole("button", { name: /siguiente foto/i }));
    expect(screen.getByTestId("photo-img")).toHaveAttribute("src", src(1));
    expect(screen.getByText("1/2")).toBeInTheDocument();
  });

  it("Escenario 1 (variante): con una sola foto los botones de navegación quedan deshabilitados", () => {
    render(<PhotoGallery photos={[photos[0]]} loading={false} api="http://test" />);
    expect(screen.getByRole("button", { name: /siguiente foto/i })).toBeDisabled();
    expect(screen.getByRole("button", { name: /foto anterior/i })).toBeDisabled();
  });

  it("Escenario 2: muestra el placeholder y no renderiza imagen cuando no hay fotos", () => {
    render(<PhotoGallery photos={[]} loading={false} api="http://test" />);
    expect(screen.getByTestId("photo-placeholder")).toBeInTheDocument();
    expect(screen.getByText(/no hay fotos compartidas para este sitio/i)).toBeInTheDocument();
    expect(screen.queryByTestId("photo-img")).not.toBeInTheDocument();
  });

  it("Escenario 2 (variante): mientras carga se muestra el indicador de carga", () => {
    render(<PhotoGallery photos={[]} loading={true} api="http://test" />);
    expect(screen.getByTestId("photo-gallery")).toHaveAttribute("aria-busy", "true");
    expect(screen.getByText(/cargando fotos/i)).toBeInTheDocument();
  });

  it("Escenario 3: el contenedor expone data-testid para swipe y deslizar cambia de foto", () => {
    render(<PhotoGallery photos={photos} loading={false} api="http://test" />);
    const gallery = screen.getByTestId("photo-gallery");
    fireEvent.touchStart(gallery, { touches: [{ clientX: 200 }] });
    fireEvent.touchEnd(gallery, { changedTouches: [{ clientX: 60 }] });
    expect(screen.getByTestId("photo-img")).toHaveAttribute("src", src(2));
    expect(screen.getByText("2/2")).toBeInTheDocument();
  });

  it("Escenario 3: deslizar hacia la derecha vuelve a la foto anterior", () => {
    render(<PhotoGallery photos={photos} loading={false} api="http://test" />);
    const gallery = screen.getByTestId("photo-gallery");
    fireEvent.touchStart(gallery, { touches: [{ clientX: 40 }] });
    fireEvent.touchEnd(gallery, { changedTouches: [{ clientX: 200 }] });
    expect(screen.getByTestId("photo-img")).toHaveAttribute("src", src(2));
    expect(screen.getByText("2/2")).toBeInTheDocument();
  });
});
