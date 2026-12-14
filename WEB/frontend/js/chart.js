// Gráfico de líneas sencillo en SVG (sin librerías).

const NS = 'http://www.w3.org/2000/svg';

function svgEl(tag, attrs) {
    const n = document.createElementNS(NS, tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    return n;
}

/**
 * Dibuja una serie anual.
 * @param {SVGElement} svg  elemento <svg> donde dibujar (se vacía)
 * @param {{label: string, value: number}[]} points
 * @param {(n: number) => string} format  formato de los valores del eje
 */
export function lineChart(svg, points, format) {
    const W = 600, H = 220, left = 64, right = 16, top = 16, bottom = 190;
    svg.setAttribute('viewBox', `0 0 ${W} ${H}`);
    svg.replaceChildren();
    if (points.length === 0) return;

    const values = points.map((p) => p.value);
    const min = Math.min(...values), max = Math.max(...values);
    // Eje con números redondos: paso de 1, 2 o 5 × potencia de 10
    const raw = Math.max((max - min) / 3, max * 0.01, 1);
    const pow = 10 ** Math.floor(Math.log10(raw));
    const step = [1, 2, 5, 10].map((m) => m * pow).find((s) => s >= raw);
    const lo = Math.max(0, Math.floor(min / step) * step - step), hi = Math.ceil(max / step) * step + step;
    const ticks = Math.round((hi - lo) / step);
    const x = (i) => left + (i * (W - left - right)) / Math.max(points.length - 1, 1);
    const y = (v) => bottom - ((v - lo) / (hi - lo)) * (bottom - top);

    for (let i = 0; i <= ticks; i++) {
        const v = lo + step * i;
        svg.append(svgEl('line', { x1: left, x2: W - right, y1: y(v), y2: y(v), class: 'grid' }));
        const t = svgEl('text', { x: left - 8, y: y(v) + 4, 'text-anchor': 'end', class: 'axis' });
        t.textContent = format(Math.round(v));
        svg.append(t);
    }
    svg.append(svgEl('polyline', { points: points.map((p, i) => `${x(i)},${y(p.value)}`).join(' '), class: 'line' }));
    points.forEach((p, i) => {
        const c = svgEl('circle', { cx: x(i), cy: y(p.value), r: 4, class: 'dot' });
        const title = svgEl('title', {});
        title.textContent = `${p.label}: ${format(p.value)}`;
        c.append(title);
        svg.append(c);
        const t = svgEl('text', { x: x(i), y: H - 8, 'text-anchor': 'middle', class: 'axis' });
        t.textContent = p.label;
        svg.append(t);
    });
}
