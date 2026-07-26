import { useEffect, useRef, useState } from "react";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import "./MapExplorer.css";

const examples = [
  { name:"La Trastienda", cuisineType:"Mediterránea", locality:"Madrid", postalCode:"28004", fullyGlutenFree:true, address:"Calle de Fuencarral, 52", latitude:40.425, longitude:-3.699, bboxSouth:40.4245, bboxNorth:40.4255, bboxWest:-3.6995, bboxEast:-3.6985 },
  { name:"Masa Madre", cuisineType:"Italiana", locality:"Madrid", postalCode:"28012", fullyGlutenFree:false, address:"Lavapiés, 18", latitude:40.409, longitude:-3.701, bboxSouth:40.4085, bboxNorth:40.4095, bboxWest:-3.7015, bboxEast:-3.7005 },
  { name:"Verde que te quiero", cuisineType:"Vegana", locality:"Madrid", postalCode:"28010", fullyGlutenFree:true, address:"Calle Santa Engracia, 77", latitude:40.432, longitude:-3.7, bboxSouth:40.4315, bboxNorth:40.4325, bboxWest:-3.7005, bboxEast:-3.6995 }
];
const api = import.meta.env.PUBLIC_API_URL || "http://localhost:8080";

export default function MapExplorer() {
  const mapElement = useRef(null); const map = useRef(null); const markers = useRef([]);
  const [restaurants,setRestaurants] = useState(examples); const [query,setQuery]=useState(""); const [onlySafe,setOnlySafe]=useState(false); const [selected,setSelected]=useState(null);
  useEffect(() => { fetch(`${api}/api/public/restaurants`).then(r=>r.ok?r.json():[]).then(data=>{ if(data.length) setRestaurants(data); }).catch(()=>{}); },[]);
  useEffect(() => { if (!map.current) map.current=L.map(mapElement.current,{zoomControl:false}).setView([40.417,-3.704],13); L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png",{attribution:"© OpenStreetMap"}).addTo(map.current); return () => map.current?.remove(); },[]);
  const shown=restaurants.filter(r=>(!onlySafe||r.fullyGlutenFree)&&`${r.name} ${r.locality} ${r.postalCode}`.toLowerCase().includes(query.toLowerCase()));
  useEffect(()=>{ if(!map.current)return; markers.current.forEach(marker=>marker.remove()); markers.current=shown.filter(r=>r.latitude!=null&&r.longitude!=null).map(r=>{const fillColor=r.fullyGlutenFree?"#42745b":"#e96f57";if(r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null)return L.rectangle([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]],{color:fillColor,weight:2,fillColor,fillOpacity:.25}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",()=>setSelected(r));return L.circleMarker([r.latitude,r.longitude],{radius:11,fillColor,color:"#fffdf8",weight:3,fillOpacity:1}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",()=>setSelected(r));}); },[shown]);
  return <section className="explorer">
    <aside className="filters"><div className="eyebrow">Explora cerca de ti</div><h1>Comer tranquilo<br/><em>empieza aquí.</em></h1><p className="intro">Lugares compartidos y revisados por personas que saben lo que significa preguntar dos veces.</p>
      <label className="search"><span>⌕</span><input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Ciudad, barrio o código postal" /></label>
      <div className="filter-title">Busca a tu manera</div><label className="toggle"><input type="checkbox" checked={onlySafe} onChange={e=>setOnlySafe(e.target.checked)}/><span></span> Solo 100% sin gluten</label>
      <div className="community-note"><b>Tu experiencia importa.</b><br/>Cada sitio compartido hace el mapa más seguro.</div>
      <div className="result-count">{shown.length} sitios para descubrir</div>
      <div className="restaurant-list">{shown.map((r,i)=><button className="restaurant-card" key={`${r.name}-${i}`} onClick={()=>{setSelected(r);if(r.bboxSouth!=null&&r.bboxNorth!=null&&r.bboxWest!=null&&r.bboxEast!=null)map.current.fitBounds([[r.bboxSouth,r.bboxWest],[r.bboxNorth,r.bboxEast]]);else if(r.latitude!=null)map.current.setView([r.latitude,r.longitude],15)}}><div className={`status-dot ${r.fullyGlutenFree?"safe":"options"}`}></div><div><b>{r.name}</b><small>{r.cuisineType} · {r.locality}</small></div><span>{r.fullyGlutenFree?"100% GF":"Opciones"}</span></button>)}</div>
    </aside>
    <div className="map-wrap"><div ref={mapElement} className="map"></div><div className="map-label">Madrid <span>⌄</span></div>{selected&&<article className="place-popup"><button onClick={()=>setSelected(null)}>×</button><div className={`badge ${selected.fullyGlutenFree?"safe":"options"}`}>{selected.fullyGlutenFree?"100% SIN GLUTEN":"CON OPCIONES SIN GLUTEN"}</div><h2>{selected.name}</h2><p>{selected.cuisineType} · {selected.address}</p>{selected.latitude==null&&<div className="pending-location">⚠ Ubicación pendiente de verificar</div>}<div className="reviewed">✓ Información de la comunidad</div></article>}</div>
  </section>;
}
