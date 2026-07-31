import { useRef, useState } from "react";
import "./PhotoGallery.css";

const EMPTY_MESSAGE = "Aún no hay fotos compartidas para este sitio";
const SWIPE_THRESHOLD = 30;

export default function PhotoGallery({ photos = [], loading = false, api = "" }) {
  const [index, setIndex] = useState(0);
  const touchX = useRef(null);

  if (loading) {
    return (
      <div className="photo-gallery photo-gallery--loading" data-testid="photo-gallery" aria-busy="true">
        Cargando fotos…
      </div>
    );
  }

  if (photos.length === 0) {
    return (
      <div className="photo-placeholder" data-testid="photo-placeholder">
        <span className="photo-placeholder__icon" aria-hidden="true">🖼️</span>
        <p>{EMPTY_MESSAGE}</p>
      </div>
    );
  }

  const photo = photos[Math.min(index, photos.length - 1)];
  const prev = () => setIndex(i => (i - 1 + photos.length) % photos.length);
  const next = () => setIndex(i => (i + 1) % photos.length);
  const onTouchStart = (e) => { touchX.current = e.touches[0].clientX; };
  const onTouchEnd = (e) => {
    if (touchX.current == null) return;
    const delta = e.changedTouches[0].clientX - touchX.current;
    touchX.current = null;
    if (delta < -SWIPE_THRESHOLD) next();
    else if (delta > SWIPE_THRESHOLD) prev();
  };

  return (
    <div className="photo-gallery" data-testid="photo-gallery" data-current-index={index}
      onTouchStart={onTouchStart} onTouchMove={(e) => { if (e.cancelable) e.preventDefault(); }} onTouchEnd={onTouchEnd}>
      <div className="photo-gallery__viewport">
        <img className="photo-gallery__img" src={`${api}/api/public/photos/${photo.id}/content`} alt={`Foto ${index + 1}`} loading="lazy" data-testid="photo-img" />
      </div>
      <div className="photo-gallery__controls">
        <button type="button" className="photo-gallery__nav" aria-label="Foto anterior" onClick={prev} disabled={photos.length <= 1}>‹</button>
        <span className="photo-gallery__counter" aria-live="polite">{index + 1}/{photos.length}</span>
        <button type="button" className="photo-gallery__nav" aria-label="Siguiente foto" onClick={next} disabled={photos.length <= 1}>›</button>
      </div>
    </div>
  );
}
