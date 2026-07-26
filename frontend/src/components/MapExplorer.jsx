import { useEffect, useRef, useState } from "react";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import "./MapExplorer.css";

const examples = [
  { name:"La Trastienda", cuisineType:"Mediterránea", locality:"Madrid", postalCode:"28004", fullyGlutenFree:true, address:"Calle de Fuencarral, 52", lat:40.425, lng:-3.699 },
  { name:"Masa Madre", cuisineType:"Italiana", locality:"Madrid", postalCode:"28012", fullyGlutenFree:false, address:"Lavapiés, 18", lat:40.409, lng:-3.701 },
  { name:"Verde que te quiero", cuisineType:"Vegana", locality:"Madrid", postalCode:"28010", fullyGlutenFree:true, address:"Calle Santa Engracia, 77", lat:40.432, lng:-3.7 }
];
const api = import.meta.env.PUBLIC_API_URL || "http://localhost:8080";

export default function MapExplorer() {
  const mapElement = useRef(null); const map = useRef(null); const markers = useRef([]);
  const [restaurants,setRestaurants] = useState(examples); const [query,setQuery]=useState(""); const [onlySafe,setOnlySafe]=useState(false); const [selected,setSelected]=useState(null);
  useEffect(() => { fetch(`${api}/api/public/restaurants`).then(r=>r.ok?r.json():[]).then(data=>{ if(data.length) setRestaurants(data.map((item,index)=>({...item,lat:40.41+index*.012,lng:-3.71+index*.016}))); }).catch(()=>{}); },[]);
  useEffect(() => { if (!map.current) map.current=L.map(mapElement.current,{zoomControl:false}).setView([40.417,-3.704],13); L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png",{attribution:"© OpenStreetMap"}).addTo(map.current); return () => map.current?.remove(); },[]);
  const shown=restaurants.filter(r=>(!onlySafe||r.fullyGlutenFree)&&`${r.name} ${r.locality} ${r.postalCode}`.toLowerCase().includes(query.toLowerCase()));
  useEffect(()=>{ if(!map.current)return; markers.current.forEach(marker=>marker.remove()); markers.current=shown.filter(r=>r.lat).map(r=>L.circleMarker([r.lat,r.lng],{radius:11,fillColor:r.fullyGlutenFree?"#42745b":"#e96f57",color:"#fffdf8",weight:3,fillOpacity:1}).addTo(map.current).bindTooltip(r.name,{direction:"top"}).on("click",()=>setSelected(r))); },[shown]);
  return <section className="explorer">
    <aside className="filters"><div className="eyebrow">Explora cerca de ti</div><h1>Comer tranquilo<br/><em>empieza aquí.</em></h1><p className="intro">Lugares compartidos y revisados por personas que saben lo que significa preguntar dos veces.</p>
      <label className="search"><span>⌕</span><input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Ciudad, barrio o código postal" /></label>
      <div className="filter-title">Busca a tu manera</div><label className="toggle"><input type="checkbox" checked={onlySafe} onChange={e=>setOnlySafe(e.target.checked)}/><span></span> Solo 100% sin gluten</label>
      <div className="community-note"><b>Tu experiencia importa.</b><br/>Cada sitio compartido hace el mapa más seguro.</div>
      <div className="result-count">{shown.length} sitios para descubrir</div>
      <div className="restaurant-list">{shown.map((r,i)=><button className="restaurant-card" key={`${r.name}-${i}`} onClick={()=>{setSelected(r);if(r.lat)map.current.setView([r.lat,r.lng],15)}}><div className={`status-dot ${r.fullyGlutenFree?"safe":"options"}`}></div><div><b>{r.name}</b><small>{r.cuisineType} · {r.locality}</small></div><span>{r.fullyGlutenFree?"100% GF":"Opciones"}</span></button>)}</div>
    </aside>
    <div className="map-wrap"><div ref={mapElement} className="map"></div><div className="map-label">Madrid <span>⌄</span></div>{selected&&<article className="place-popup"><button onClick={()=>setSelected(null)}>×</button><div className={`badge ${selected.fullyGlutenFree?"safe":"options"}`}>{selected.fullyGlutenFree?"100% SIN GLUTEN":"CON OPCIONES SIN GLUTEN"}</div><h2>{selected.name}</h2><p>{selected.cuisineType} · {selected.address}</p><div className="reviewed">✓ Información de la comunidad</div></article>}</div>
  </section>;
}
