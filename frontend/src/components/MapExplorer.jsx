import { useEffect, useRef, useState } from "react";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import "./MapExplorer.css";
import PhotoGallery from "./PhotoGallery.jsx";

const examples = [
  { name:"La Trastienda", cuisineType:"Mediterránea", locality:"Madrid", postalCode:"28004", fullyGlutenFree:true, address:"Calle de Fuencarral, 52", latitude:40.425, longitude:-3.699, bboxSouth:40.4245, bboxNorth:40.4255, bboxWest:-3.6995, bboxEast:-3.6985 },
  { name:"Masa Madre", cuisineType:"Italiana", locality:"Madrid", postalCode:"28012", fullyGlutenFree:false, address:"Lavapiés, 18", latitude:40.409, longitude:-3.701, bboxSouth:40.4085, bboxNorth:40.4095, bboxWest:-3.7015, bboxEast:-3.7005 },
  { name:"Verde que te quiero", cuisineType:"Vegana", locality:"Madrid", postalCode:"28010", fullyGlutenFree:true, address:"Calle Santa Engracia, 77", latitude:40.432, longitude:-3.7, bboxSouth:40.4315, bboxNorth:40.4325, bboxWest:-3.7005, bboxEast:-3.6995 }
];
const api = import.meta.env.PUBLIC_API_URL || "http://localhost:8080";

function focusOnMap(map, r) {
  if (!map || !r) return;
  if (r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null) map.fitBounds([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]]);
  else if (r.latitude!=null&&r.longitude!=null) map.setView([r.latitude,r.longitude],15);
}

const hasGluten = (v) => v && /si|sí|yes|true|con gluten|1/i.test(String(v).trim());
const isGlutenFree = (v) => v && /no|false|sin gluten|sin|0/i.test(String(v).trim());

export default function MapExplorer() {
  const mapElement = useRef(null); const map = useRef(null); const markers = useRef([]);
  const [restaurants,setRestaurants] = useState(examples); const [query,setQuery]=useState(""); const [onlySafe,setOnlySafe]=useState(false); const [selected,setSelected]=useState(null);
  const [expanded,setExpanded] = useState(false);
  const [dishesById,setDishesById] = useState({});
  const [dishesLoading,setDishesLoading] = useState(false);
  const [photosById,setPhotosById] = useState({});
  const [photosLoading,setPhotosLoading] = useState(false);

  useEffect(() => { fetch(`${api}/api/public/restaurants`).then(r=>r.ok?r.json():[]).then(data=>{ if(data.length) setRestaurants(data); }).catch(()=>{}); },[]);
  useEffect(() => { if (!map.current) map.current=L.map(mapElement.current,{zoomControl:false}).setView([40.417,-3.704],13); L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png",{attribution:"© OpenStreetMap"}).addTo(map.current); return () => map.current?.remove(); },[]);
  const shown=restaurants.filter(r=>(!onlySafe||r.fullyGlutenFree)&&`${r.name} ${r.locality} ${r.postalCode}`.toLowerCase().includes(query.toLowerCase()));
  useEffect(()=>{ if(!map.current)return; markers.current.forEach(marker=>marker.remove()); markers.current=shown.filter(r=>r.latitude!=null&&r.longitude!=null).map(r=>{const fillColor=r.fullyGlutenFree?"#42745b":"#e96f57";if(r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null)return L.rectangle([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]],{color:fillColor,weight:2,fillColor,fillOpacity:.25}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",()=>setSelected(r));return L.circleMarker([r.latitude,r.longitude],{radius:11,fillColor,color:"#fffdf8",weight:3,fillOpacity:1}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",()=>setSelected(r));}); },[shown]);

  useEffect(() => { setExpanded(false); }, [selected]);

  useEffect(() => {
    if (!expanded || !selected || !selected.id) return;
    if (dishesById[selected.id]) return;
    let cancelled = false;
    setDishesLoading(true);
    fetch(`${api}/api/public/restaurants/${selected.id}/dishes`)
      .then(r => r.ok ? r.json() : [])
      .then(data => { if (!cancelled) setDishesById(prev => ({ ...prev, [selected.id]: data })); })
      .catch(() => { if (!cancelled) setDishesById(prev => ({ ...prev, [selected.id]: [] })); })
      .finally(() => { if (!cancelled) setDishesLoading(false); });
    return () => { cancelled = true; };
  }, [expanded, selected]);

  useEffect(() => {
    if (!expanded || !selected || !selected.id) return;
    if (photosById[selected.id]) return;
    let cancelled = false;
    setPhotosLoading(true);
    fetch(`${api}/api/public/restaurants/${selected.id}/photos`)
      .then(r => r.ok ? r.json() : [])
      .then(data => { if (!cancelled) setPhotosById(prev => ({ ...prev, [selected.id]: data })); })
      .catch(() => { if (!cancelled) setPhotosById(prev => ({ ...prev, [selected.id]: [] })); })
      .finally(() => { if (!cancelled) setPhotosLoading(false); });
    return () => { cancelled = true; };
  }, [expanded, selected]);

  useEffect(() => {
    if (!expanded) return;
    const onKey = (e) => { if (e.key === "Escape") setExpanded(false); };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [expanded]);

  const closeAll = () => { setExpanded(false); setSelected(null); };
  const closeExpanded = () => setExpanded(false);
  const toggleExpanded = () => setExpanded(e => !e);
  const recenter = () => focusOnMap(map.current, selected);

  const dishes = selected && selected.id ? (dishesById[selected.id] || []) : [];
  const photos = selected && selected.id ? (photosById[selected.id] || []) : [];
  const hasCoords = selected && selected.latitude!=null && selected.longitude!=null;
  const mapsUrl = hasCoords ? `https://www.google.com/maps?q=${selected.latitude},${selected.longitude}` : null;

  return <section className="explorer">
    <aside className="filters"><div className="eyebrow">Explora cerca de ti</div><h1>Comer tranquilo<br/><em>empieza aquí.</em></h1><p className="intro">Lugares compartidos y revisados por personas que saben lo que significa preguntar dos veces.</p>
      <label className="search"><span>⌕</span><input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Ciudad, barrio o código postal" /></label>
      <div className="filter-title">Busca a tu manera</div><label className="toggle"><input type="checkbox" checked={onlySafe} onChange={e=>setOnlySafe(e.target.checked)}/><span></span> Solo 100% sin gluten</label>
      <div className="community-note"><b>Tu experiencia importa.</b><br/>Cada sitio compartido hace el mapa más seguro.</div>
      <div className="result-count">{shown.length} sitios para descubrir</div>
      <div className="restaurant-list">{shown.map((r,i)=><button className="restaurant-card" key={`${r.name}-${i}`} onClick={()=>{setSelected(r);focusOnMap(map.current,r);}}><div className={`status-dot ${r.fullyGlutenFree?"safe":"options"}`}></div><div><b>{r.name}</b><small>{r.cuisineType} · {r.locality}</small></div><span>{r.fullyGlutenFree?"100% GF":"Opciones"}</span></button>)}</div>
    </aside>
    <div className="map-wrap"><div ref={mapElement} className="map"></div><div className="map-label">Madrid <span>⌄</span></div>
      {selected && (
        <>
          {expanded && <div className="place-popup-overlay" onClick={closeExpanded} aria-hidden="true"></div>}
          <article className={`place-popup ${expanded ? "place-popup--expanded" : ""}`}>
            <button className="place-popup__toggle" aria-label={expanded ? "Ver menos información" : "Ver más información"} aria-expanded={expanded} onClick={toggleExpanded}>{expanded ? "−" : "+"}</button>
            <button className="place-popup__close" aria-label="Cerrar" onClick={closeAll}>×</button>
            <div className={`badge ${selected.fullyGlutenFree?"safe":"options"}`}>{selected.fullyGlutenFree?"100% SIN GLUTEN":"CON OPCIONES SIN GLUTEN"}</div>
            <h2>{selected.name}</h2>
            <p>{selected.cuisineType} · {selected.address}</p>
            {selected.latitude==null&&<div className="pending-location">⚠ Ubicación pendiente de verificar</div>}
            {!expanded && <div className="reviewed">✓ Información de la comunidad</div>}
            {expanded && (
              <div className="place-popup__body">
                <dl className="place-popup__details">
                  <div><dt>Dirección</dt><dd>{selected.address}<br/>{selected.postalCode} {selected.locality}</dd></div>
                  {hasCoords && (
                    <div><dt>Coordenadas</dt><dd>{selected.latitude.toFixed(5)}, {selected.longitude.toFixed(5)}</dd></div>
                  )}
                </dl>
                <div className="place-popup__actions">
                  {mapsUrl && <a className="place-popup__btn place-popup__btn--ghost" href={mapsUrl} target="_blank" rel="noreferrer">Abrir en Google Maps ↗</a>}
                  <button className="place-popup__btn" onClick={recenter}>Centrar en el mapa</button>
                </div>
                <PhotoGallery photos={photos} loading={photosLoading} api={api} />
                <div className="place-popup__menu">
                  <h3>Platos del menú</h3>
                  {dishesLoading && <div className="place-popup__loading">Cargando menú…</div>}
                  {!dishesLoading && dishes.length === 0 && <div className="place-popup__empty">Aún no hay platos compartidos para este sitio.</div>}
                  {!dishesLoading && dishes.length > 0 && dishes.map((d, idx) => (
                    <div className="dish-card" key={`${d.name}-${idx}`}>
                      <div className="dish-card__head">
                        <b>{d.name}</b>
                        {d.containsGluten && (
                          <span className={`dish-chip ${hasGluten(d.containsGluten) ? "dish-chip--gluten" : isGlutenFree(d.containsGluten) ? "dish-chip--safe" : "dish-chip--neutral"}`}>{d.containsGluten}</span>
                        )}
                      </div>
                      {d.description && <p className="dish-card__desc">{d.description}</p>}
                      {d.ingredients && <div className="dish-card__row"><span>Ingredientes</span><div>{d.ingredients}</div></div>}
                      {d.allergens && <div className="dish-card__row"><span>Alérgenos</span><div>{d.allergens}</div></div>}
                      {d.crossContaminationRisk && <div className="dish-card__row"><span>Contaminación cruzada</span><div>{d.crossContaminationRisk}</div></div>}
                      {d.observations && <div className="dish-card__row"><span>Observaciones</span><div>{d.observations}</div></div>}
                    </div>
                  ))}
                </div>
                <div className="reviewed reviewed--expanded">✓ Información de la comunidad</div>
              </div>
            )}
          </article>
        </>
      )}
    </div>
  </section>;
}
