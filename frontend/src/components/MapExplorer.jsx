import { useEffect, useRef, useState } from "react";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import "./MapExplorer.css";
import PhotoGallery from "./PhotoGallery.jsx";
import { useLanguage } from "../i18n/LanguageContext.jsx";

const examples = [
  { name:"La Trastienda", cuisineType:"Mediterránea", locality:"Madrid", postalCode:"28004", fullyGlutenFree:true, address:"Calle de Fuencarral, 52", latitude:40.425, longitude:-3.699, bboxSouth:40.4245, bboxNorth:40.4255, bboxWest:-3.6995, bboxEast:-3.6985 },
  { name:"Masa Madre", cuisineType:"Italiana", locality:"Madrid", postalCode:"28012", fullyGlutenFree:false, address:"Lavapiés, 18", latitude:40.409, longitude:-3.701, bboxSouth:40.4085, bboxNorth:40.4095, bboxWest:-3.7015, bboxEast:-3.7005 },
  { name:"Verde que te quiero", cuisineType:"Vegana", locality:"Madrid", postalCode:"28010", fullyGlutenFree:true, address:"Calle Santa Engracia, 77", latitude:40.432, longitude:-3.7, bboxSouth:40.4315, bboxNorth:40.4325, bboxWest:-3.7005, bboxEast:-3.6995 }
];
const api = import.meta.env.PUBLIC_API_URL || "http://localhost:8080";
const clientId = (() => { const k="gfm-client-id"; try { let v=localStorage.getItem(k); if(!v){ v=(crypto.randomUUID?crypto.randomUUID():Date.now().toString(36)+Math.random().toString(36).slice(2)); localStorage.setItem(k,v); } return v; } catch { return "anonymous"; } })();

function focusOnMap(map, r) {
  if (!map || !r) return;
  if (r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null) map.fitBounds([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]]);
  else if (r.latitude!=null&&r.longitude!=null) map.setView([r.latitude,r.longitude],15);
}

const hasGluten = (v) => v && /si|sí|yes|true|con gluten|1/i.test(String(v).trim());
const isGlutenFree = (v) => v && /no|false|sin gluten|sin|0/i.test(String(v).trim());

export default function MapExplorer() {
  const { t } = useLanguage();
  const mapElement = useRef(null); const map = useRef(null); const markers = useRef([]);
  const [restaurants,setRestaurants] = useState(examples); const [query,setQuery]=useState(""); const [onlySafe,setOnlySafe]=useState(false); const [selected,setSelected]=useState(null);
  const [expanded,setExpanded] = useState(false);
  const [dishesById,setDishesById] = useState({});
  const [dishesLoading,setDishesLoading] = useState(false);
  const [photosById,setPhotosById] = useState({});
  const [photosLoading,setPhotosLoading] = useState(false);
  const [reportOpen,setReportOpen] = useState(false); const [reportReason,setReportReason] = useState("closed"); const [reportComment,setReportComment] = useState(""); const [reportStatus,setReportStatus] = useState("idle");
  const [reportedIds,setReportedIds] = useState([]);

  useEffect(() => { fetch(`${api}/api/public/restaurants`).then(r=>r.ok?r.json():[]).then(data=>{ if(data.length) setRestaurants(data); }).catch(()=>{}); fetch(`${api}/api/public/restaurants/reported-ids`).then(r=>r.ok?r.json():[]).then(setReportedIds).catch(()=>{}); },[]);
  useEffect(() => { if (!map.current) map.current=L.map(mapElement.current,{zoomControl:false}).setView([40.417,-3.704],13); L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png",{attribution:"© OpenStreetMap"}).addTo(map.current); return () => map.current?.remove(); },[]);
  const shown=restaurants.filter(r=>(!onlySafe||r.fullyGlutenFree)&&`${r.name} ${r.locality} ${r.postalCode}`.toLowerCase().includes(query.toLowerCase()));
  const reportedSet=new Set(reportedIds);
  useEffect(()=>{ if(!map.current)return; markers.current.forEach(marker=>marker.remove()); markers.current=shown.filter(r=>r.latitude!=null&&r.longitude!=null).map(r=>{const fillColor=r.fullyGlutenFree?"#42745b":"#e96f57";const click=()=>setSelected(r);if(reportedSet.has(r.id))return L.marker([r.latitude,r.longitude],{icon:L.divIcon({className:"reported-icon",html:'<div class="reported-pin">⚠</div>',iconSize:[26,26],iconAnchor:[13,13]})}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",click);if(r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null)return L.rectangle([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]],{color:fillColor,weight:2,fillColor,fillOpacity:.25}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",click);return L.circleMarker([r.latitude,r.longitude],{radius:11,fillColor,color:"#fffdf8",weight:3,fillOpacity:1}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",click);}); },[shown,reportedIds]);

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
  const submitReport = async () => {
    if (!selected) return;
    setReportStatus("sending");
    try {
      const response = await fetch(`${api}/api/public/restaurants/${selected.id}/reports`, { method: "POST", headers: { "Content-Type": "application/json", "X-Client-Id": clientId }, body: JSON.stringify({ reason: reportReason, comment: reportComment.trim() ? reportComment : null }) });
      if (response.status === 409) { setReportStatus("duplicate"); return; }
      if (!response.ok) { setReportStatus("error"); return; }
      setReportStatus("success");
    } catch { setReportStatus("error"); }
  };

  const dishes = selected && selected.id ? (dishesById[selected.id] || []) : [];
  const photos = selected && selected.id ? (photosById[selected.id] || []) : [];
  const hasCoords = selected && selected.latitude!=null && selected.longitude!=null;
  const mapsUrl = hasCoords ? `https://www.google.com/maps?q=${selected.latitude},${selected.longitude}` : null;

  return <section className="explorer">
    <aside className="filters"><div className="eyebrow">{t("map.eyebrow")}</div><h1>{t("map.title")}<br/><em>{t("map.titleAccent")}</em></h1><p className="intro">{t("map.intro")}</p>
      <label className="search"><span>⌕</span><input value={query} onChange={e=>setQuery(e.target.value)} placeholder={t("common.searchPlaceholder")} /></label>
      <div className="filter-title">{t("common.filterTitle")}</div><label className="toggle"><input type="checkbox" checked={onlySafe} onChange={e=>setOnlySafe(e.target.checked)}/><span></span> {t("common.onlyGlutenFree")}</label>
      <div className="community-note"><b>{t("common.communityNote")}</b><br/>{t("common.communityNoteBody")}</div>
      <div className="result-count">{t("common.resultCount",{count:shown.length})}</div>
      <div className="restaurant-list">{shown.map((r,i)=><button className="restaurant-card" key={`${r.name}-${i}`} onClick={()=>{setSelected(r);focusOnMap(map.current,r);}}><div className={`status-dot ${r.fullyGlutenFree?"safe":"options"}`}></div><div><b>{r.name}</b>{reportedSet.has(r.id)&&<span className="reported-badge" role="img" aria-label={t("map.reportedBadge")} title={t("map.reportedHint")}>⚠</span>}<small>{r.cuisineType} · {r.locality}</small></div><span>{r.fullyGlutenFree?t("map.status100"):t("map.statusOptions")}</span></button>)}</div>
    </aside>
    <div className="map-wrap"><div ref={mapElement} className="map"></div><div className="map-label">Madrid <span>⌄</span></div>
      {selected && (
        <>
          {expanded && <div className="place-popup-overlay" onClick={closeExpanded} aria-hidden="true"></div>}
          <article className={`place-popup ${expanded ? "place-popup--expanded" : ""}`}>
            <button className="place-popup__toggle" aria-label={expanded ? t("map.expandLess") : t("map.expandMore")} aria-expanded={expanded} onClick={toggleExpanded}>{expanded ? "−" : "+"}</button>
            <button className="place-popup__close" aria-label={t("map.close")} onClick={closeAll}>×</button>
            <div className={`badge ${selected.fullyGlutenFree?"safe":"options"}`}>{selected.fullyGlutenFree?t("badge.fullyGlutenFree"):t("badge.options")}</div>
            {reportedIds.includes(selected.id)&&<div className="reported-warning" role="status">⚠ {t("map.reportedWarning")}</div>}
            <h2>{selected.name}</h2>
            <p>{selected.cuisineType} · {selected.address}</p>
            {selected.latitude==null&&<div className="pending-location">⚠ {t("map.pendingLocation")}</div>}
            {!expanded && <div className="reviewed">✓ {t("map.reviewed")}</div>}
            {expanded && (
              <div className="place-popup__body">
                <dl className="place-popup__details">
                  <div><dt>{t("map.directions")}</dt><dd>{selected.address}<br/>{selected.postalCode} {selected.locality}</dd></div>
                  {hasCoords && (
                    <div><dt>{t("map.coordinates")}</dt><dd>{selected.latitude.toFixed(5)}, {selected.longitude.toFixed(5)}</dd></div>
                  )}
                </dl>
                <div className="place-popup__actions">
                  {mapsUrl && <a className="place-popup__btn place-popup__btn--ghost" href={mapsUrl} target="_blank" rel="noreferrer">{t("map.openGoogleMaps")}</a>}
                  <button className="place-popup__btn" onClick={recenter}>{t("map.recenter")}</button>
                </div>
                <div className="place-popup__report">
                  {reportStatus === "success" ? (
                    <div className="report-form__status report-form__status--success">{t("report.success")}</div>
                  ) : (
                    <>
                      <button className="place-popup__btn place-popup__btn--ghost" onClick={() => setReportOpen(o => !o)}>{t("report.title")}</button>
                      {reportOpen && (
                        <form className="report-form" onSubmit={(e) => { e.preventDefault(); submitReport(); }}>
                          <label className="report-form__field">{t("report.reason")}
                            <select value={reportReason} onChange={(e) => setReportReason(e.target.value)}>
                              <option value="closed">{t("report.closed")}</option>
                              <option value="incorrect">{t("report.incorrect")}</option>
                              <option value="not-gluten-free">{t("report.notGlutenFree")}</option>
                              <option value="other">{t("report.other")}</option>
                            </select>
                          </label>
                          <label className="report-form__field">{t("report.comment")}
                            <textarea value={reportComment} onChange={(e) => setReportComment(e.target.value)} placeholder={t("report.commentPlaceholder")} rows={3} />
                          </label>
                          <div className="report-form__actions">
                            <button type="button" className="place-popup__btn place-popup__btn--ghost" onClick={() => { setReportOpen(false); setReportStatus("idle"); }}>{t("report.cancel")}</button>
                            <button type="submit" className="place-popup__btn" disabled={reportStatus === "sending"}>{t("report.submit")}</button>
                          </div>
                          {reportStatus === "duplicate" && <div className="report-form__status report-form__status--error">{t("report.alreadyReported")}</div>}
                          {reportStatus === "error" && <div className="report-form__status report-form__status--error">{t("report.error")}</div>}
                        </form>
                      )}
                    </>
                  )}
                </div>
                <PhotoGallery photos={photos} loading={photosLoading} api={api} />
                <div className="place-popup__menu">
                  <h3>{t("map.menuDishes")}</h3>
                  {dishesLoading && <div className="place-popup__loading">{t("map.menuLoading")}</div>}
                  {!dishesLoading && dishes.length === 0 && <div className="place-popup__empty">{t("map.menuEmpty")}</div>}
                  {!dishesLoading && dishes.length > 0 && dishes.map((d, idx) => (
                    <div className="dish-card" key={`${d.name}-${idx}`}>
                      <div className="dish-card__head">
                        <b>{d.name}</b>
                        {d.containsGluten && (
                          <span className={`dish-chip ${hasGluten(d.containsGluten) ? "dish-chip--gluten" : isGlutenFree(d.containsGluten) ? "dish-chip--safe" : "dish-chip--neutral"}`}>{d.containsGluten}</span>
                        )}
                      </div>
                      {d.description && <p className="dish-card__desc">{d.description}</p>}
                      {d.ingredients && <div className="dish-card__row"><span>{t("map.ingredients")}</span><div>{d.ingredients}</div></div>}
                      {d.allergens && <div className="dish-card__row"><span>{t("map.allergens")}</span><div>{d.allergens}</div></div>}
                      {d.crossContaminationRisk && <div className="dish-card__row"><span>{t("map.crossContamination")}</span><div>{d.crossContaminationRisk}</div></div>}
                      {d.observations && <div className="dish-card__row"><span>{t("map.observations")}</span><div>{d.observations}</div></div>}
                    </div>
                  ))}
                </div>
                <div className="reviewed reviewed--expanded">✓ {t("map.reviewed")}</div>
              </div>
            )}
          </article>
        </>
      )}
    </div>
  </section>;
}
