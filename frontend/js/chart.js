// Gráfico de columnas sencillo en SVG (sin librerías).

const NS = 'http://www.w3.org/2000/svg';

function svgEl(tag, attrs, text) {
    const n = document.createElementNS(NS, tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    if (text != null) n.textContent = text;
    return n;
}

/**
 * Dibuja una serie anual en columnas. El eje empieza siempre en 0: así la altura de cada columna es
 * proporcional a su valor y una bajada del 2 % se ve como un 2 %.
 * Se ve el valor del máximo y del último año; el de los demás, al pasar el ratón o con el tabulador.
 * @param {SVGElement} svg  elemento <svg> donde dibujar (se vacía)
 * @param {{label: string, value: number}[]} points
 * @param {(n: number) => string} format  formato de los valores
 */
export function columnChart(svg, points, format) {
    const W = 600, H = 220, left = 64, right = 8, top = 26, bottom = 190, barWidth = 24;
    svg.setAttribute('viewBox', `0 0 ${W} ${H}`);
    svg.replaceChildren();
    if (points.length === 0) return;

    const max = Math.max(...points.map((p) => p.value), 1);
    // Eje con números redondos: paso de 1, 2 o 5 × potencia de 10
    const pow = 10 ** Math.floor(Math.log10(max / 3));
    const step = Math.max(1, [1, 2, 5, 10].map((m) => m * pow).find((s) => s >= max / 3));
    const ticks = Math.ceil(max / step);
    const y = (v) => bottom - (v / (step * ticks)) * (bottom - top);
    const slot = (W - left - right) / points.length;

    for (let i = 0; i <= ticks; i++) {
        svg.append(svgEl('line', { x1: left, x2: W - right, y1: y(step * i), y2: y(step * i), class: 'grid' }));
        svg.append(svgEl('text', { x: left - 8, y: y(step * i) + 4, 'text-anchor': 'end', class: 'axis' }, format(step * i)));
    }
    const maxIndex = points.findIndex((p) => p.value === max);
    points.forEach((p, i) => {
        const center = left + slot * (i + 0.5), x = center - barWidth / 2, yTop = y(p.value);
        const r = Math.min(4, bottom - yTop); // esquinas redondeadas solo arriba
        const always = i === maxIndex || i === points.length - 1;
        const group = svgEl('g', { class: always ? 'column show-value' : 'column', tabindex: 0, 'aria-label': `${p.label}: ${format(p.value)}` });
        group.append(
            svgEl('rect', { x: center - slot / 2, y: top - 16, width: slot, height: bottom - top + 16, class: 'hit' }),
            svgEl('path', { class: 'bar', d: `M${x},${bottom} V${yTop + r} Q${x},${yTop} ${x + r},${yTop} H${x + barWidth - r} Q${x + barWidth},${yTop} ${x + barWidth},${yTop + r} V${bottom} Z` }),
            svgEl('text', { x: center, y: yTop - 7, 'text-anchor': 'middle', class: 'value' }, format(p.value)),
            svgEl('text', { x: center, y: H - 8, 'text-anchor': 'middle', class: 'axis' }, p.label),
        );
        svg.append(group);
    });
}
