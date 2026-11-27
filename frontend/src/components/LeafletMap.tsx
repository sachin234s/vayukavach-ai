import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Hotspot, RouteSegment } from '../types';

interface Props {
  activeLat: number;
  activeLon: number;
  hotspots: Hotspot[];
  routes: RouteSegment[];
  simulatingMove: boolean;
  compact?: boolean;
  onPinHazard: (lat: number, lon: number) => void;
}

function aqiColor(aqi: number): string {
  if (aqi <= 50) return '#15803D';
  if (aqi <= 100) return '#65A30D';
  if (aqi <= 200) return '#D97706';
  if (aqi <= 300) return '#EA580C';
  if (aqi <= 400) return '#DC2626';
  return '#881337';
}

export const LeafletMap: React.FC<Props> = ({
  activeLat,
  activeLon,
  hotspots,
  routes,
  simulatingMove,
  compact = false,
  onPinHazard
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const layerGroupRef = useRef<L.LayerGroup | null>(null);
  const pinCallbackRef = useRef(onPinHazard);
  const initialCenterRef = useRef<[number, number]>([activeLat || 28.6469, activeLon || 77.3164]);

  useEffect(() => {
    pinCallbackRef.current = onPinHazard;
  }, [onPinHazard]);

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const map = L.map(containerRef.current, {
      center: initialCenterRef.current,
      zoom: 13,
      zoomControl: false,
      attributionControl: false
    });

    // Primary: 100% keyless OpenStreetMap standard tiles with dark-mode CSS styling
    const osmLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      className: 'vayu-dark-tiles'
    });

    // Secondary keyless fallback: Esri World Dark Gray Base (no API key required)
    const esriFallback = L.tileLayer(
      'https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/{z}/{y}/{x}',
      { maxZoom: 16 }
    );

    let switchedToFallback = false;
    osmLayer.on('tileerror', () => {
      if (!switchedToFallback && mapRef.current) {
        switchedToFallback = true;
        mapRef.current.removeLayer(osmLayer);
        esriFallback.addTo(mapRef.current);
      }
    });

    osmLayer.addTo(map);
    L.control.zoom({ position: 'bottomright' }).addTo(map);

    map.on('click', (e: L.LeafletMouseEvent) => {
      pinCallbackRef.current(e.latlng.lat, e.latlng.lng);
    });

    const layerGroup = L.layerGroup().addTo(map);
    mapRef.current = map;
    layerGroupRef.current = layerGroup;

    // Ensure proper tile sizing after initial render / tab mount
    setTimeout(() => map.invalidateSize(), 150);

    return () => {
      map.remove();
      mapRef.current = null;
      layerGroupRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    if (map) {
      setTimeout(() => map.invalidateSize(), 120);
    }
  }, [compact]);

  useEffect(() => {
    const map = mapRef.current;
    const group = layerGroupRef.current;
    if (!map || !group) return;

    group.clearLayers();

    if (activeLat && activeLon) {
      map.setView([activeLat, activeLon], 13, { animate: true });
      L.circleMarker([activeLat, activeLon], {
        radius: 8,
        color: '#38BDF8',
        weight: 3,
        fillColor: '#0284C7',
        fillOpacity: 0.95
      })
        .bindTooltip('Your Active 300m Grid', { direction: 'top' })
        .addTo(group);
    } else if (hotspots.length > 0) {
      map.setView([hotspots[0].lat, hotspots[0].lon], 13, { animate: true });
    }

    routes.forEach((route) => {
      if (route.coordinates.length < 2) return;
      const isSafe = route.type === 'SAFE';
      L.polyline(route.coordinates, {
        color: isSafe ? '#10B981' : '#EF4444',
        weight: isSafe ? 5 : 4,
        dashArray: isSafe ? undefined : '8, 8',
        opacity: 0.9
      })
        .bindTooltip(`${route.label} (AQI ${route.estimatedAqi})`, { sticky: true })
        .addTo(group);
    });

    hotspots.forEach((h) => {
      const color = aqiColor(h.aqi);
      L.circle([h.lat, h.lon], {
        radius: h.isHazardPin ? 380 : 620,
        color,
        fillColor: color,
        fillOpacity: h.isHazardPin ? 0.34 : 0.22,
        weight: h.isHazardPin ? 2.5 : 1.5
      }).addTo(group);

      L.circleMarker([h.lat, h.lon], {
        radius: h.isHazardPin ? 9 : 7,
        color: '#FFFFFF',
        weight: 2,
        fillColor: color,
        fillOpacity: 1
      })
        .bindPopup(() => {
          // Construct DOM nodes with textContent to prevent Stored XSS from hazard pin labels
          const root = document.createElement('div');
          root.style.fontFamily = 'sans-serif';
          root.style.color = '#0f172a';
          root.style.minWidth = '170px';

          const title = document.createElement('strong');
          title.textContent = h.stationName;
          root.appendChild(title);
          root.appendChild(document.createElement('br'));

          const aqiSpan = document.createElement('span');
          aqiSpan.style.color = color;
          aqiSpan.style.fontWeight = '700';
          aqiSpan.textContent = `CPCB AQI: ${h.aqi}`;
          root.appendChild(aqiSpan);
          root.appendChild(document.createTextNode(` • PM2.5: ${Math.round(h.pm25)} µg/m³`));
          root.appendChild(document.createElement('br'));

          const trig = document.createElement('small');
          trig.textContent = h.dominantTrigger;
          root.appendChild(trig);
          root.appendChild(document.createElement('br'));

          const meta = document.createElement('small');
          meta.style.color = '#475569';
          meta.textContent = `Grid: ${h.gridId}${h.isHazardPin ? ' • Expires in 4h' : ''}`;
          root.appendChild(meta);
          return root;
        })
        .addTo(group);
    });

    if (simulatingMove && hotspots.length > 0) {
      const target = hotspots[0];
      L.circleMarker([target.lat - 0.004, target.lon - 0.003], {
        radius: 9,
        color: '#38BDF8',
        weight: 3,
        fillColor: '#0EA5E9',
        fillOpacity: 0.95
      })
        .bindTooltip('Moving User (Ephemeral Vector — Rerouting)', {
          permanent: true,
          direction: 'top'
        })
        .addTo(group);
    }
  }, [activeLat, activeLon, hotspots, routes, simulatingMove]);

  return (
    <div
      role="region"
      aria-label="Interactive Safe Corridor and Pollution Hotspot Map"
      className={`relative w-full ${compact ? 'h-48' : 'h-64 sm:h-72'} rounded-2xl overflow-hidden border border-white/10 transition-all`}
    >
      <div ref={containerRef} className="w-full h-full z-0" />
      <div className="absolute top-3 left-3 z-[400] flex flex-wrap gap-2 pointer-events-none">
        <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-950/85 text-emerald-300 border border-emerald-500/30">
          — Green Corridor
        </span>
        <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-950/85 text-rose-300 border border-rose-500/30">
          -- Polluted Hotspot
        </span>
      </div>
      <div className="absolute bottom-3 left-3 z-[400] px-2.5 py-1 rounded-lg text-[11px] bg-slate-950/85 text-slate-300 border border-white/10 pointer-events-none">
        Tap map to drop 4h Community Hazard Pin
      </div>
    </div>
  );
};
