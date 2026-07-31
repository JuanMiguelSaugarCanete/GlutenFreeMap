import { useEffect, useState } from "react";
import PhotoGallery from "./PhotoGallery.jsx";

const EMPTY_MESSAGE = "No hay fotos adjuntas";

export default function ReviewSubmissionPhotos({ submissionId, api = "" }) {
  const [photos, setPhotos] = useState(null);
  const [full, setFull] = useState(null);
  useEffect(() => {
    let cancelled = false;
    setPhotos(null);
    setFull(null);
    fetch(`${api}/api/review/submissions/${submissionId}/photos`)
      .then(r => r.ok ? r.json() : [])
      .then(data => { if (!cancelled) setPhotos(data); })
      .catch(() => { if (!cancelled) setPhotos([]); });
    return () => { cancelled = true; };
  }, [submissionId, api]);
  if (photos === null) {
    return <div className="review-photos review-photos--loading" data-testid="review-photos" aria-busy="true">Cargando fotos…</div>;
  }
  if (photos.length === 0) {
    return <div className="review-photos review-photos--empty" data-testid="review-photos-empty">{EMPTY_MESSAGE}</div>;
  }
  const fullPhoto = full != null ? photos[full] : null;
  return (
    <section className="review-photos" data-testid="review-photos">
      <h3>Fotos adjuntas</h3>
      <PhotoGallery photos={photos} loading={false} api={api} />
      <button type="button" className="review-photos__zoom" aria-label="Ver fotos en tamaño completo" onClick={() => setFull(0)}>Ver tamaño completo</button>
      {fullPhoto && (
        <div className="review-photos__lightbox" data-testid="lightbox" onClick={() => setFull(null)}>
          <img src={`${api}/api/public/photos/${fullPhoto.id}/content`} alt={`Foto ${full + 1}`} data-testid="full-img" />
          <button type="button" className="review-photos__close" aria-label="Cerrar vista ampliada" onClick={(e) => { e.stopPropagation(); setFull(null); }}>×</button>
        </div>
      )}
    </section>
  );
}
