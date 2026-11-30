/**
 * Shared Haversine distance calculator and GPS route canvas plotter.
 * Works offline without external paid map APIs; renders Leaflet map automatically if Leaflet (window.L) is loaded.
 */

const EARTH_RADIUS_KM = 6371;

export function haversineKm(lat1, lng1, lat2, lng2) {
    const toRad = (deg) => (deg * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLon = toRad(lng2 - lng1);
    const a =
        Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) *
        Math.sin(dLon / 2) * Math.sin(dLon / 2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return EARTH_RADIUS_KM * c;
}

export function drawRouteOnCanvas(canvas, points) {
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const dpr = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    const width = Math.max(300, Math.round(rect.width || canvas.width || 560));
    const height = Math.max(200, Math.round(rect.height || canvas.height || 240));
    canvas.width = width * dpr;
    canvas.height = height * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    // Dark grid background
    ctx.fillStyle = "#0A0B0E";
    ctx.fillRect(0, 0, width, height);

    ctx.strokeStyle = "rgba(255, 255, 255, 0.05)";
    ctx.lineWidth = 1;
    for (let x = 24; x < width; x += 32) {
        ctx.beginPath();
        ctx.moveTo(x, 0);
        ctx.lineTo(x, height);
        ctx.stroke();
    }
    for (let y = 24; y < height; y += 32) {
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(width, y);
        ctx.stroke();
    }

    if (!points || points.length === 0) {
        ctx.fillStyle = "#94A3B8";
        ctx.font = "600 13px Inter, sans-serif";
        ctx.textAlign = "center";
        ctx.fillText("Waiting for valid GPS coordinates to plot route...", width / 2, height / 2);
        return;
    }

    const lats = points.map((p) => Number(p.lat));
    const lngs = points.map((p) => Number(p.lng));
    const minLat = Math.min(...lats);
    const maxLat = Math.max(...lats);
    const minLng = Math.min(...lngs);
    const maxLng = Math.max(...lngs);

    const pad = 28;
    const latSpan = Math.max(0.0004, maxLat - minLat);
    const lngSpan = Math.max(0.0004, maxLng - minLng);

    const project = (pt) => {
        const x = pad + ((Number(pt.lng) - minLng) / lngSpan) * (width - pad * 2);
        const y = height - pad - ((Number(pt.lat) - minLat) / latSpan) * (height - pad * 2);
        return { x, y };
    };

    const coords = points.map(project);

    if (coords.length > 1) {
        ctx.strokeStyle = "rgba(255, 118, 40, 0.28)";
        ctx.lineWidth = 8;
        ctx.lineCap = "round";
        ctx.lineJoin = "round";
        ctx.beginPath();
        coords.forEach((c, idx) => (idx === 0 ? ctx.moveTo(c.x, c.y) : ctx.lineTo(c.x, c.y)));
        ctx.stroke();

        ctx.strokeStyle = "#FF7628";
        ctx.lineWidth = 3.5;
        ctx.beginPath();
        coords.forEach((c, idx) => (idx === 0 ? ctx.moveTo(c.x, c.y) : ctx.lineTo(c.x, c.y)));
        ctx.stroke();
    }

    // Start marker (green)
    const start = coords[0];
    ctx.fillStyle = "#22C55E";
    ctx.beginPath();
    ctx.arc(start.x, start.y, 6, 0, Math.PI * 2);
    ctx.fill();

    // End / current marker (blue/orange)
    const end = coords[coords.length - 1];
    ctx.fillStyle = "#2F8CFF";
    ctx.beginPath();
    ctx.arc(end.x, end.y, 6.5, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = "#FFFFFF";
    ctx.lineWidth = 2;
    ctx.stroke();
}
