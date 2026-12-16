// Pequeñas ayudas para construir el DOM sin innerHTML con datos.

export const $ = (selector) => document.querySelector(selector);

export function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs)) {
        if (k === 'class') node.className = v;
        else if (k === 'text') node.textContent = v;
        else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2), v);
        else node.setAttribute(k, v);
    }
    node.append(...children.filter((c) => c != null));
    return node;
}
