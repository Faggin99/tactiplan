// Foto de um pedaço da TELA em PNG, igual ao que se vê (02/12/2026, "exportar só o campograma").
// Sem biblioteca: clona o elemento com os estilos CALCULADOS em linha, troca as imagens por data URLs,
// põe tudo num <svg><foreignObject> e desenha num <canvas> (é a técnica do html-to-image).
// As fontes já carregadas na página valem no foreignObject do mesmo documento.

const PROPS_IGNORADAS = new Set(['transition', 'animation', 'will-change', 'cursor']);

function copiarEstilos(origem, destino) {
  const cs = getComputedStyle(origem);
  let css = '';
  for (let i = 0; i < cs.length; i++) {
    const p = cs[i];
    if (PROPS_IGNORADAS.has(p) || p.startsWith('transition') || p.startsWith('animation')) continue;
    css += `${p}:${cs.getPropertyValue(p)};`;
  }
  destino.setAttribute('style', css);
  const filhosO = origem.children;
  const filhosD = destino.children;
  for (let i = 0; i < filhosO.length; i++) if (filhosD[i]) copiarEstilos(filhosO[i], filhosD[i]);
}

async function paraDataUrl(url) {
  try {
    const r = await fetch(url, { credentials: 'include' });
    if (!r.ok) return null;
    const b = await r.blob();
    return await new Promise((ok) => { const f = new FileReader(); f.onload = () => ok(f.result); f.onerror = () => ok(null); f.readAsDataURL(b); });
  } catch { return null; }
}

// Fontes da página NÃO valem dentro da imagem SVG (é um documento isolado): embute as @font-face das famílias
// usadas no elemento, com os arquivos em data URL. Sem isso entra uma fonte substituta, mais larga, e os nomes cortam.
async function fontesEmbutidas(familias) {
  const regras = [];
  for (const folha of [...document.styleSheets]) {
    let lista;
    try { lista = folha.cssRules; } catch { continue; } // folha de outro domínio
    for (const r of [...(lista || [])]) {
      if (r.type !== CSSRule.FONT_FACE_RULE) continue;
      const fam = String(r.style.getPropertyValue('font-family') || '').replace(/["']/g, '').trim().toLowerCase();
      if (familias.has(fam)) regras.push({ css: r.cssText, base: folha.href || location.href });
    }
  }
  const out = await Promise.all(regras.map(async ({ css, base }) => {
    const urls = [...css.matchAll(/url\(["']?([^"')]+)["']?\)/g)].map((m) => m[1]);
    let novo = css;
    for (const u of urls) {
      if (u.startsWith('data:')) continue;
      const d = await paraDataUrl(new URL(u, base).href);
      if (d) novo = novo.split(u).join(d);
    }
    return novo;
  }));
  return out.join('\n');
}

function familiasUsadas(el) {
  const f = new Set();
  for (const n of [el, ...el.querySelectorAll('*')]) {
    for (const nome of getComputedStyle(n).fontFamily.split(',')) f.add(nome.replace(/["']/g, '').trim().toLowerCase());
  }
  return f;
}

/**
 * @param {HTMLElement} el     o elemento a fotografar
 * @param {{escala?: number, fundo?: string}} op  escala (padrão 2 = nítido) e cor de fundo
 * @returns {Promise<Blob>} PNG
 */
export async function capturarElemento(el, { escala = 2, fundo = '#ffffff' } = {}) {
  const r = el.getBoundingClientRect();
  const w = Math.ceil(r.width);
  const h = Math.ceil(r.height);
  const clone = el.cloneNode(true);
  copiarEstilos(el, clone);
  clone.style.margin = '0';
  clone.style.maxWidth = 'none';
  clone.style.width = `${w}px`;
  clone.style.height = `${h}px`;
  // imagens → data URL (o SVG desenhado no canvas não busca nada de fora)
  const imgsO = el.querySelectorAll('img');
  const imgsC = clone.querySelectorAll('img');
  await Promise.all([...imgsO].map(async (img, i) => {
    const d = img.currentSrc || img.src ? await paraDataUrl(img.currentSrc || img.src) : null;
    if (d) imgsC[i].setAttribute('src', d);
    else imgsC[i].remove();
  }));
  // botões/inputs viram só visual
  clone.querySelectorAll('button').forEach((b) => b.setAttribute('tabindex', '-1'));
  const fontes = await fontesEmbutidas(familiasUsadas(el));
  if (fontes) {
    const st = document.createElement('style');
    st.textContent = fontes;
    clone.insertBefore(st, clone.firstChild);
  }
  clone.setAttribute('xmlns', 'http://www.w3.org/1999/xhtml');
  const html = new XMLSerializer().serializeToString(clone);
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}"><foreignObject x="0" y="0" width="100%" height="100%">${html}</foreignObject></svg>`;
  const url = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
  const imagem = await new Promise((ok, erro) => {
    const im = new Image();
    im.onload = () => ok(im);
    im.onerror = () => erro(new Error('Não foi possível montar a imagem.'));
    im.src = url;
  });
  const canvas = document.createElement('canvas');
  canvas.width = w * escala;
  canvas.height = h * escala;
  const ctx = canvas.getContext('2d');
  ctx.scale(escala, escala);
  if (fundo) { ctx.fillStyle = fundo; ctx.fillRect(0, 0, w, h); }
  ctx.drawImage(imagem, 0, 0, w, h);
  return await new Promise((ok, erro) => canvas.toBlob((b) => (b ? ok(b) : erro(new Error('Não foi possível gerar o PNG.'))), 'image/png'));
}

export function baixarBlob(blob, nome) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = nome;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 4000);
}
