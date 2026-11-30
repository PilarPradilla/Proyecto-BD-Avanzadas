/*
 * Selección de restaurantes para comparar (2 a 4). Se guarda en sessionStorage, así sobrevive
 * al cambiar de página y se borra al cerrar la pestaña. Dibuja su propia barra flotante.
 *
 *   Comparar.tiene(id)            ¿está elegido?
 *   Comparar.alternar(id, nombre) lo agrega o lo quita (false si ya hay 4)
 *   Comparar.alCambiar(fn)        fn() se llama cada vez que cambia la selección
 */
(function () {
  const CLAVE = 'comparar';
  const MAXIMO = 4;
  const oyentes = [];

  function leer() {
    try {
      const v = JSON.parse(sessionStorage.getItem(CLAVE));
      return Array.isArray(v) ? v : [];
    } catch (e) { return []; }
  }
  function guardar(lista) {
    try { sessionStorage.setItem(CLAVE, JSON.stringify(lista)); } catch (e) {}
    pintarBarra();
    oyentes.forEach(f => f());
  }

  const Comparar = {
    MAXIMO,
    lista: leer,
    ids: () => leer().map(x => x.id),
    tiene: id => leer().some(x => x.id === id),
    alternar(id, nombre) {
      const lista = leer();
      const i = lista.findIndex(x => x.id === id);
      if (i >= 0) { lista.splice(i, 1); guardar(lista); return true; }
      if (lista.length >= MAXIMO) { aviso('Puedes comparar hasta ' + MAXIMO + ' restaurantes'); return false; }
      lista.push({ id, nombre });
      guardar(lista);
      return true;
    },
    quitar(id) { guardar(leer().filter(x => x.id !== id)); },
    limpiar() { guardar([]); },
    establecer(lista) { guardar(lista); },
    alCambiar(fn) { oyentes.push(fn); }
  };
  window.Comparar = Comparar;

  // ── barra flotante ─────────────────────────────────────────────
  let barra, msg, timer;

  function aviso(texto) {
    if (!msg) return;
    msg.textContent = texto;
    msg.classList.remove('hidden');
    clearTimeout(timer);
    timer = setTimeout(() => msg.classList.add('hidden'), 2500);
  }

  function crearBarra() {
    barra = document.createElement('div');
    barra.id = 'barra-comparar';
    barra.className = 'hidden fixed bottom-6 right-6 z-40 bg-gray-900 text-white rounded-2xl shadow-xl p-4 max-w-sm';
    document.body.appendChild(barra);
    msg = document.createElement('p');
    msg.className = 'hidden text-xs text-yellow-300 mb-2';
  }

  function pintarBarra() {
    if (!barra) crearBarra();
    const lista = leer();
    barra.replaceChildren();
    if (lista.length === 0) { barra.classList.add('hidden'); return; }
    barra.classList.remove('hidden');
    barra.appendChild(msg);

    const titulo = document.createElement('p');
    titulo.className = 'text-sm font-semibold mb-2';
    titulo.textContent = 'Comparar (' + lista.length + '/' + MAXIMO + ')';
    barra.appendChild(titulo);

    const chips = document.createElement('div');
    chips.className = 'flex flex-wrap gap-2 mb-3';
    lista.forEach(x => {
      const c = document.createElement('span');
      c.className = 'bg-gray-700 rounded-full pl-3 pr-1 py-1 text-xs flex items-center gap-1';
      c.appendChild(document.createTextNode(x.nombre || ('#' + x.id)));
      const b = document.createElement('button');
      b.type = 'button';
      b.setAttribute('aria-label', 'Quitar ' + (x.nombre || x.id));
      b.className = 'w-5 h-5 rounded-full hover:bg-gray-600';
      b.textContent = '×';
      b.addEventListener('click', () => Comparar.quitar(x.id));
      c.appendChild(b);
      chips.appendChild(c);
    });
    barra.appendChild(chips);

    const fila = document.createElement('div');
    fila.className = 'flex gap-2';
    const ir = document.createElement('a');
    const listo = lista.length >= 2;
    ir.textContent = listo ? 'Comparar' : 'Elige al menos 2';
    ir.className = 'flex-1 text-center rounded-lg px-3 py-2 text-sm font-semibold ' +
        (listo ? 'bg-white text-gray-900 hover:bg-gray-200' : 'bg-gray-700 text-gray-400 cursor-not-allowed');
    if (listo) ir.href = '/comparacion?ids=' + lista.map(x => x.id).join(',');
    fila.appendChild(ir);
    const lim = document.createElement('button');
    lim.type = 'button';
    lim.textContent = 'Limpiar';
    lim.className = 'rounded-lg px-3 py-2 text-sm hover:bg-gray-700';
    lim.addEventListener('click', () => Comparar.limpiar());
    fila.appendChild(lim);
    barra.appendChild(fila);
  }

  document.addEventListener('DOMContentLoaded', pintarBarra);
  if (document.readyState !== 'loading') pintarBarra();
})();
