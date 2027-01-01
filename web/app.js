/* =====================================================================
   La Mar 2020 — Control de Edificio (Web / PWA)
   Réplica web de la app Android: Supabase Auth + PostgREST (esquema
   "condominio") + Storage privado (bucket "incidencias"), permisos por rol
   espejo de Reglas.kt y diseño Resort Boutique.
   ===================================================================== */
(function () {
  'use strict';

  const CFG = window.SUPABASE_CONFIG || {};
  const appRoot = document.getElementById('app');

  if (window.__configMissing || !CFG.url || !CFG.anonKey || !window.supabase) {
    appRoot.innerHTML = `
      <div class="min-h-screen flex items-center justify-center p-6 bg-fondo">
        <div class="card max-w-md w-full p-7 text-center space-y-4">
          <img src="icono_app.png" alt="La Mar 2020" class="w-20 h-20 rounded-3xl mx-auto shadow-card" />
          <h1 class="text-xl font-extrabold text-principal">Falta configurar Supabase</h1>
          <p class="text-sm text-secundario">Crea el archivo <code class="font-mono bg-azulSuave text-primarioOscuro px-1.5 py-0.5 rounded">web/config.js</code> con
          <code class="font-mono">SUPABASE_URL</code> y <code class="font-mono">SUPABASE_ANON_KEY</code>, o revisa tu conexión a internet para cargar las librerías CDN.</p>
        </div>
      </div>`;
    return;
  }

  const sb = window.supabase.createClient(CFG.url, CFG.anonKey, {
    db: { schema: 'condominio' },
    auth: { persistSession: true, autoRefreshToken: true, detectSessionInUrl: true }
  });

  const BUCKET = 'incidencias';
  const ROLES = { ADMIN: 'admin', CONSERJE: 'conserje', PROPIETARIO: 'propietario', INQUILINO: 'inquilino' };
  const ROLE_LABEL = { admin: 'Administrador', conserje: 'Conserjería', propietario: 'Propietario', inquilino: 'Inquilino' };
  const EDIFICIO = { lat: -12.3335, lng: -76.8245, nombre: 'Edificio La Mar 2020', direccion: 'Punta Hermosa, Lima' };
  const RUBROS = [
    ['COMIDA_RESTAURANTES', 'Comida / Restaurantes', '🍽️'],
    ['ABASTOS_BODEGAS', 'Abastos / Bodegas', '🛒'],
    ['FARMACIAS', 'Farmacias', '💊'],
    ['FERRETERIAS', 'Ferreterías', '🔧'],
    ['GAS_AGUA', 'Gas / Agua', '💧']
  ];
  const CAT_GASTO = ['Cuota mensual', 'Fondo de reserva', 'Multa', 'Mantenimiento', 'Extraordinario', 'Consumo de agua', 'Consumo de luz', 'Lavandería'];
  const ROLES_INTEGRANTE = ['Propietario', 'Cónyuge', 'Hijo/a', 'Familiar', 'Inquilino', 'Otro'];
  const CAT_LOCAL = ['Restaurante', 'Bodega', 'Farmacia', 'Gas', 'Delivery', 'Comercio local'];
  const CAT_SERVICIO = ['Limpieza', 'Pintura', 'Gasfitería', 'Electricidad', 'Técnico', 'Otro'];
  const CAT_EMERGENCIA = ['Emergencia', 'Servicios', 'Edificio'];
  const TIPOS_PAQUETE = ['Paquete', 'Correspondencia'];
  const CONDICIONES = [['NO_PERECIBLE', 'No perecible'], ['PERECIBLE', 'Perecible']];
  const TIPOS_ACCESO = ['Visita residente', 'Servicio / técnico'];
  const ESTADOS_ENTREGA = ['Limpio y conforme', 'Requiere limpieza adicional', 'Con observaciones'];
  const TURNOS = ['Mañana', 'Tarde', 'Noche'];
  const TIPOS_MEDIDOR = ['Agua departamento', 'Agua general', 'Luz general'];
  const CAT_INV = ['Herramientas y equipos', 'Insumos de limpieza', 'Piezas y repuestos'];
  const EST_FISICO = ['Bueno', 'Regular', 'Malo', 'Incompleto'];
  const EST_REPOSICION = ['Disponible', 'Se está terminando', 'Por pedir'];
  const ESTADOS_CAMARA = ['OK', 'Con observación', 'Fallando', 'Sin señal', 'No aplica'];
  const CAMARAS = Array.from({ length: 10 }, (_, i) => `Cámara ${i + 1}`).concat('DVR');
  const AREAS = ['Parrilla / Azotea'];
  const MANT_TECNICOS = [
    ['Piscina', 'PISCINA_LIMPIEZA_BASICA', 'Mantenimiento filtro de piscina · Limpieza básica'],
    ['Piscina', 'PISCINA_LIMPIEZA_PROFUNDA', 'Mantenimiento filtro de piscina · Limpieza profunda'],
    ['Piscina', 'PISCINA_BOMBA', 'Mantenimiento de bomba de piscina'],
    ['Piscina', 'PISCINA_LUCES', 'Mantenimiento luces de piscina'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_LIMPIEZA_CISTERNA', 'Limpieza de cisterna'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_ACCESORIOS_CISTERNA', 'Cambio de accesorios de cisterna'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_TABLERO_BOMBA_DESAGUE', 'Revisión de tablero de bomba de desagüe'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_TABLERO_BOMBA_AGUA', 'Revisión de tablero de bomba de agua'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_BOMBA_1_DESAGUE', 'Bomba 1 de desagüe'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_BOMBA_2_DESAGUE', 'Bomba 2 de desagüe'],
    ['Sótano y Sistemas Hidráulicos', 'SOTANO_ACCESORIOS_BOMBAS', 'Accesorio de bombas'],
    ['Cámaras y Seguridad', 'CAMARAS_VIGILANCIA', 'Mantenimiento de cámaras de videovigilancia (10 cámaras + DVR)'],
    ['Equipos y Accesos', 'EQUIPOS_ASCENSOR', 'Mantenimiento del ascensor'],
    ['Equipos y Accesos', 'EQUIPOS_LAVADORA', 'Mantenimiento de lavadora'],
    ['Equipos y Accesos', 'EQUIPOS_PUERTA_1', 'Aperturas de puerta · Puerta 1 (Izquierda cochera)'],
    ['Equipos y Accesos', 'EQUIPOS_PUERTA_2', 'Aperturas de puerta · Puerta 2 (Derecha cochera)'],
    ['Equipos y Accesos', 'EQUIPOS_PUERTA_3', 'Aperturas de puerta · Puerta 3 (Sótano)'],
    ['Extintores', 'EXTINTORES_RECARGA', 'Recarga de extintores']
  ];
  const TIPOS_TRABAJO = ['Piscina', 'Bombas de agua', 'Otro equipo'];
  const TITULOS = {
    panel: 'Panel principal', paquetes: 'Paquetes', visitas: 'Accesos y visitas', reservas: 'Reservas', medidores: 'Medidores y lavandería',
    checklist: 'Checklist diario', anuncios: 'Anuncios', directorio: 'Directorio y servicios', emergencias: 'Teléfonos de emergencia',
    plano: 'Plano comercial', reglamento: 'Reglamento y convivencia', padron: 'Padrón y residentes', incidencias: 'Incidencias',
    danos: 'Daños y reparaciones', mantenimientos_tecnicos: 'Mantenimientos técnicos', inventario: 'Inventario', reposicion: 'Reposición de inventario',
    compras: 'Compras y reembolsos', trabajos: 'Mis trabajos adicionales', rutinas: 'Mis rutinas', gastos: 'Gastos y cuotas',
    bitacora: 'Bitácora', mantenimientos: 'Mantenimientos y alarmas', mas: 'Gestión y más', perfil: 'Mi Perfil'
  };
  const ICONO = {
    panel: '🏠', paquetes: '📦', visitas: '🛂', reservas: '🔥', medidores: '💧', checklist: '✅', anuncios: '📣', directorio: '🏪',
    emergencias: '🚨', plano: '🗺️', reglamento: '📘', padron: '👥', incidencias: '⚠️', danos: '💡', mantenimientos_tecnicos: '🛠️',
    inventario: '🧰', reposicion: '📦', compras: '🛒', trabajos: '💼', rutinas: '⏱️', gastos: '💵', bitacora: '🧾', mantenimientos: '🔔', mas: '✨', perfil: '👤'
  };
  const NAV = [
    { group: 'Principal', items: [
      { id: 'panel', label: 'Panel', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'perfil', label: 'Mi Perfil', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] }
    ] },
    { group: 'Recepción y control', items: [
      { id: 'paquetes', label: 'Paquetes', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'visitas', label: 'Accesos y visitas', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'reservas', label: 'Reservas', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'medidores', label: 'Medidores', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO] },
      { id: 'checklist', label: 'Checklist diario', roles: [ROLES.CONSERJE] }
    ]},
    { group: 'Edificio y comunidad', items: [
      { id: 'anuncios', label: 'Anuncios', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'directorio', label: 'Directorio y servicios', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'emergencias', label: 'Teléfonos de emergencia', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'plano', label: 'Plano comercial', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'reglamento', label: 'Reglamento y convivencia', roles: [ROLES.ADMIN, ROLES.CONSERJE, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'padron', label: 'Padrón y residentes', roles: [ROLES.ADMIN, ROLES.CONSERJE] },
      { id: 'incidencias', label: 'Incidencias', roles: [ROLES.ADMIN, ROLES.PROPIETARIO, ROLES.INQUILINO] },
      { id: 'danos', label: 'Daños y reparaciones', roles: [ROLES.ADMIN, ROLES.CONSERJE] }
    ]},
    { group: 'Mantenimiento y stock', items: [
      { id: 'mantenimientos', label: 'Mantenimientos y alarmas', roles: [ROLES.CONSERJE] },
      { id: 'mantenimientos_tecnicos', label: 'Mantenimientos técnicos', roles: [ROLES.ADMIN, ROLES.CONSERJE] },
      { id: 'inventario', label: 'Inventario', roles: [ROLES.CONSERJE] },
      { id: 'reposicion', label: 'Reposición de inventario', roles: [ROLES.ADMIN] },
      { id: 'compras', label: 'Compras y reembolsos', roles: [ROLES.ADMIN, ROLES.CONSERJE] },
      { id: 'trabajos', label: 'Mis trabajos adicionales', roles: [ROLES.CONSERJE] },
      { id: 'rutinas', label: 'Mis rutinas', roles: [ROLES.CONSERJE] }
    ]},
    { group: 'Mi espacio privado', items: [
      { id: 'gastos', label: 'Gastos y cuotas', roles: [ROLES.ADMIN, ROLES.PROPIETARIO] },
      { id: 'bitacora', label: 'Bitácora', roles: [ROLES.ADMIN] }
    ]}
  ];
  const TABLES = ['perfiles', 'departamentos', 'inquilinos', 'integrantes', 'paquetes', 'visitas', 'reservas', 'reserva_fotos', 'gastos', 'anuncios',
    'incidencias', 'incidencia_fotos', 'medidores', 'directorio', 'solicitudes_servicio', 'inventario', 'compras', 'solicitudes_reposicion',
    'checklist_plantilla', 'checklist_registros', 'checklist_items', 'eventos', 'reglamento_convivencia', 'telefonos_emergencia',
    'monedas_lavanderia', 'reporte_danos_reparaciones', 'mantenimientos_detalle'];

  const state = {
    perfil: null, data: {}, loadedAt: null, tab: 'panel', recovery: false, realtime: null,
    ui: {}, priv: { tareas: [], historial: [], trabajos: [], mantenimientos: [], alarmas: [] }, map: null,
    failed: [], signed: new Map(), firedAlarms: new Set(), alarmTimer: null, timerTick: null, avatarVer: 0
  };
  Object.keys(TITULOS).forEach(() => {});

  /* ============================ HELPERS ============================ */
  const $ = (id) => document.getElementById(id);
  const pad2 = (n) => String(n).padStart(2, '0');
  const esc = (v) => String(v == null ? '' : v).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const role = () => state.perfil?.rol || '';
  const uid = () => state.perfil?.id || '';
  const myDepto = () => state.perfil?.depto || '';
  const esAdmin = () => role() === ROLES.ADMIN;
  const esConserje = () => role() === ROLES.CONSERJE;
  const esStaff = () => esAdmin() || esConserje();
  const esResidente = () => role() === ROLES.PROPIETARIO || role() === ROLES.INQUILINO;
  const byIdDesc = (a) => [...(a || [])].sort((x, y) => Number(y.id) - Number(x.id));
  const byIdAsc = (a) => [...(a || [])].sort((x, y) => Number(x.id) - Number(y.id));
  const localISO = (d = new Date()) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
  const todayISO = () => localISO();
  const nowHM = () => { const d = new Date(); return `${pad2(d.getHours())}:${pad2(d.getMinutes())}`; };
  const nowDbTime = () => `${nowHM()}:00`;
  const nowIso = () => new Date().toISOString();
  const currentMonth = () => { const d = new Date(); return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`; };
  const fmtD = (v) => v ? String(v).slice(0, 10) : '—';
  const fmtT = (v) => v ? String(v).slice(0, 5) : '—';
  const fmtDT = (v) => { if (!v) return '—'; const d = new Date(v); if (isNaN(d.getTime())) return String(v).slice(0, 16).replace('T', ' '); return `${localISO(d)} ${pad2(d.getHours())}:${pad2(d.getMinutes())}`; };
  const money = (n) => `S/ ${Number(n || 0).toFixed(2)}`;
  const num = (v) => { const n = Number(v); return Number.isFinite(n) ? n : 0; };
  const cleanPhone = (n) => { const d = String(n || '').replace(/\D/g, ''); return d ? (d.startsWith('51') && d.length >= 11 ? d : `51${d}`) : ''; };
  const datePlus = (days, base = todayISO()) => { const [y, m, d] = base.split('-').map(Number); const dt = new Date(y, m - 1, d + days); return localISO(dt); };
  const daysUntil = (dateStr) => { const v = String(dateStr || '').slice(0, 10); if (!/^\d{4}-\d{2}-\d{2}$/.test(v)) return null; const [y, m, d] = v.split('-').map(Number); return Math.round((new Date(y, m - 1, d) - new Date(todayISO().replace(/-/g, '/')) ) / 86400000); };
  const fmtDur = (seg) => { const s = Math.max(0, Math.floor(seg)); const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), r = s % 60; return h ? `${h}:${pad2(m)}:${pad2(r)}` : `${pad2(m)}:${pad2(r)}`; };

  function periodoCorte() {
    const h = new Date(); let y = h.getFullYear(), m = h.getMonth(), d = h.getDate();
    if (d > 12) { m += 1; if (m > 11) { m = 0; y += 1; } }
    const fin = new Date(y, m, 12), ini = new Date(y, m - 1, 13);
    return { inicio: localISO(ini), fin: localISO(fin), label: `${localISO(ini)} al ${localISO(fin)}` };
  }
  function haversine(lat1, lng1, lat2, lng2) {
    const R = 6371000, rad = (x) => x * Math.PI / 180;
    const dLat = rad(lat2 - lat1), dLng = rad(lng2 - lng1);
    const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLng / 2) ** 2;
    return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }
  const fmtDist = (m) => m == null ? '—' : (m < 1000 ? `${Math.round(m)} m` : `${(m / 1000).toFixed(2)} km`);

  function estadoTone(s) {
    const x = String(s || '').toLowerCase();
    if (/requiere limpieza|vencid|vencida|cancelad|rechazad|desactivad|perecible|fallando|sin señal|malo|incompleto|error/.test(x)) return 'red';
    if (/entregad|pagad|resuelt|reparad|finalizad|disponible|vigente|publicad|activ|confirmad|limpio|en edificio|bueno|^ok$|en línea|completad/.test(x)) return 'green';
    if (/recibid|pendiente|por pagar|reportad|en revisi|en curso|programad|por pedir|se está terminando|regular|con observaci/.test(x)) return /revisi/.test(x) ? 'violet' : (/se está|con observaci/.test(x) ? 'blue' : 'amber');
    if (/retirad|comprad|en coordinaci|no perecible/.test(x)) return 'blue';
    return 'slate';
  }
  function pill(text, tone) {
    const t = tone || estadoTone(text);
    const bg = { green: 'bg-exitoFondo text-exito', amber: 'bg-pendienteFondo text-pendiente', red: 'bg-errorFondo text-error', blue: 'bg-azulSuave text-primarioOscuro', violet: 'bg-violet-100 text-violet-700', slate: 'bg-slate-100 text-slate-600', dark: 'bg-slate-900 text-white' }[t] || 'bg-slate-100 text-slate-600';
    return `<span class="pill ${bg}">${esc(text)}</span>`;
  }
  function toast(msg, type = 'ok') {
    const root = $('toast-root'); if (!root) return;
    const box = document.createElement('div');
    const cls = type === 'error' ? 'bg-error text-white' : type === 'warn' ? 'bg-pendiente text-white' : 'bg-slate-900 text-white';
    box.className = `pointer-events-auto max-w-md w-full rounded-2xl px-4 py-3 text-sm font-semibold shadow-xl flex items-start gap-2 fade-up ${cls}`;
    box.innerHTML = `<span class="shrink-0">${type === 'error' ? '⚠️' : type === 'warn' ? '🔔' : '✓'}</span><span class="flex-1">${esc(msg)}</span>`;
    root.appendChild(box);
    setTimeout(() => { box.style.opacity = '0'; box.style.transform = 'translateY(-6px)'; box.style.transition = 'all .25s'; setTimeout(() => box.remove(), 260); }, type === 'error' ? 5200 : 3400);
  }
  function emptyState(icon, title, sub = '') {
    return `<div class="card p-8 text-center"><div class="text-4xl mb-2">${icon}</div><div class="font-extrabold text-principal">${esc(title)}</div>${sub ? `<div class="text-sm text-secundario mt-1 max-w-md mx-auto">${esc(sub)}</div>` : ''}</div>`;
  }
  function sectionTitle(title, sub = '', right = '') {
    return `<div class="flex items-end justify-between gap-3 mb-3"><div><h2 class="text-base sm:text-lg font-extrabold text-principal">${esc(title)}</h2>${sub ? `<p class="text-xs sm:text-sm text-secundario mt-0.5">${esc(sub)}</p>` : ''}</div>${right}</div>`;
  }
  function chips(items, active, onclickPrefix) {
    return `<div class="flex gap-2 overflow-x-auto no-scrollbar pb-1 -mx-1 px-1">${items.map((it) => {
      const [v, l] = Array.isArray(it) ? it : [it, it];
      return `<button type="button" onclick="${onclickPrefix}('${esc(v)}')" class="chip ${String(v) === String(active) ? 'chip-active' : ''}">${esc(l)}</button>`;
    }).join('')}</div>`;
  }
  function dataTableWrap(headers, rows) {
    return `<div class="card overflow-x-auto"><table class="w-full text-left text-xs sm:text-sm"><thead class="bg-slate-50 text-secundario text-[11px] uppercase tracking-wide"><tr>${headers.map((h) => `<th class="px-4 py-3 font-bold whitespace-nowrap">${esc(h)}</th>`).join('')}</tr></thead><tbody class="divide-y divide-borde">${rows}</tbody></table></div>`;
  }
  function downloadCSV(filename, headers, rows) {
    const q = (v) => `"${String(v == null ? '' : v).replace(/"/g, '""')}"`;
    const csv = '\uFEFF' + [headers, ...rows].map((r) => r.map(q).join(',')).join('\r\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = filename;
    document.body.appendChild(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(a.href), 1500);
    toast(`Archivo ${filename} generado`);
  }

  /* ============================ FOTOS (Storage privado) ============================ */
  async function signedUrl(path) {
    if (!path) return null;
    const hit = state.signed.get(path);
    if (hit && hit.exp > Date.now() + 30000) return hit.url;
    try {
      const { data, error } = await sb.storage.from(BUCKET).createSignedUrl(path, 3600);
      if (error || !data?.signedUrl) return null;
      state.signed.set(path, { url: data.signedUrl, exp: Date.now() + 3500 * 1000 });
      return data.signedUrl;
    } catch (e) { return null; }
  }
  function photoHtml(path, cls = 'w-full h-36 object-cover', alt = 'Foto') {
    if (!path) return '';
    return `<img data-path="${esc(path)}" alt="${esc(alt)}" loading="lazy" class="${cls} bg-azulSuave cursor-pointer" onclick="App.viewPhoto(this.dataset.path)">`;
  }
  function hydrateSigned(root = document) {
    root.querySelectorAll('img[data-path]').forEach(async (img) => {
      if (img.dataset.loading === '1') return; img.dataset.loading = '1';
      const url = await signedUrl(img.dataset.path);
      if (url) img.src = url; else { img.replaceWith(Object.assign(document.createElement('div'), { className: 'rounded-xl bg-slate-100 text-slate-400 text-xs p-3 text-center', textContent: 'Foto no disponible' })); }
    });
    hydrateAvatars(root);
  }
  function avatarHtml(cls = 'w-10 h-10 rounded-xl text-base', extra = '') {
    const inicial = String(state.perfil?.nombre || '?').trim().charAt(0).toUpperCase() || '?';
    const path = state.perfil?.foto_url;
    const fallback = `<span data-avatar-fallback class="leading-none">${esc(inicial)}</span>`;
    const img = path ? `<img data-avatar="${esc(path)}" alt="Foto de perfil" class="hidden w-full h-full object-cover">` : '';
    return `<div class="${cls} overflow-hidden bg-gradient-to-br from-cyan-400 to-primario grid place-items-center font-black text-white shrink-0 ${extra}">${img}${fallback}</div>`;
  }
  function hydrateAvatars(root = document) {
    root.querySelectorAll('img[data-avatar]').forEach(async (img) => {
      if (img.dataset.loading === '1') return; img.dataset.loading = '1';
      const url = await signedUrl(img.dataset.avatar);
      if (!url) return;
      img.onload = () => {
        const fallback = img.parentElement?.querySelector('[data-avatar-fallback]');
        if (fallback) fallback.classList.add('hidden');
        img.classList.remove('hidden');
      };
      img.onerror = () => { img.classList.add('hidden'); };
      img.src = url + (state.avatarVer ? `&v=${state.avatarVer}` : '');
    });
  }
  async function viewPhoto(path) {
    if (!path) return;
    const url = await signedUrl(path);
    if (!url) return toast('No se pudo abrir la foto', 'error');
    $('modal-root').innerHTML = `<div class="fixed inset-0 z-[110] bg-slate-950/90 flex items-center justify-center p-4" id="photo-backdrop"><img src="${esc(url)}" alt="Foto" class="max-h-[88vh] max-w-full rounded-2xl shadow-2xl object-contain"><button type="button" class="absolute top-5 right-5 w-11 h-11 rounded-full bg-white/15 text-white text-xl backdrop-blur" onclick="App.closePhoto()">✕</button></div>`;
    $('photo-backdrop').onclick = (e) => { if (e.target.id === 'photo-backdrop') closePhoto(); };
  }
  function closePhoto() { $('modal-root').innerHTML = ''; }
  async function uploadFile(file, folder) {
    if (!file || !file.size) return null;
    if (!file.type.startsWith('image/')) throw new Error('El archivo debe ser una imagen.');
    if (file.size > 15 * 1024 * 1024) throw new Error('La imagen supera los 15 MB.');
    const safe = file.name.replace(/[^a-zA-Z0-9._-]/g, '_');
    const path = `${uid()}/${folder}/${Date.now()}_${safe}`;
    const { error } = await sb.storage.from(BUCKET).upload(path, file, { upsert: false, contentType: file.type || 'image/jpeg' });
    if (error) throw new Error('No se pudo subir la foto: ' + error.message);
    return path;
  }
  async function uploadFiles(files, folder) {
    const out = [];
    for (const f of files || []) { const p = await uploadFile(f, folder); if (p) out.push(p); }
    return out;
  }
  function parseCoordsGoogle(text) {
    let raw = String(text || '').trim();
    if (!raw) return null;
    try { raw = decodeURIComponent(raw.replace(/\+/g, ' ')); } catch (e) {}
    const candidatos = [];
    const emb = raw.match(/!3d(-?\d{1,3}(?:\.\d+)?)!4d(-?\d{1,3}(?:\.\d+)?)/);
    if (emb) candidatos.push([emb[1], emb[2]]);
    const par = raw.match(/(-?\d{1,3}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)/);
    if (par) candidatos.push([par[1], par[2]]);
    const esp = raw.match(/(-?\d{1,3}(?:\.\d+)?)\s+(-?\d{1,3}(?:\.\d+)?)/);
    if (esp) candidatos.push([esp[1], esp[2]]);
    for (const [a, b] of candidatos) {
      const lat = Number(a), lng = Number(b);
      if (Number.isFinite(lat) && Number.isFinite(lng) && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180) return { lat, lng };
    }
    return null;
  }
  function wireCoordsGoogle(form) {
    if (!form) return;
    const latEl = form.elements['latitud'], lngEl = form.elements['longitud'], quick = form.elements['coords_google'];
    if (!latEl || !lngEl) return;
    const aplicar = (c) => { latEl.value = String(c.lat); lngEl.value = String(c.lng); };
    const escuchar = (input, esCampoCoordenada) => {
      if (!input) return;
      const handler = () => {
        const c = parseCoordsGoogle(input.value);
        if (!c) return;
        aplicar(c);
        if (esCampoCoordenada && input !== quick) input.value = String(c.lat);
      };
      input.addEventListener('input', handler);
      input.addEventListener('paste', () => setTimeout(handler, 0));
    };
    escuchar(quick, false);
    escuchar(latEl, true);
    escuchar(lngEl, true);
  }
  function textoBotonCapa(satelite) { return satelite ? '🗺️ Mapa' : '🛰️ Satélite'; }
  function crearCapasMapa(map) {
    const opciones = { maxNativeZoom: 19, maxZoom: 20 };
    const calles = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      ...opciones, attribution: '© OpenStreetMap',
    }).addTo(map);
    const satelite = L.layerGroup();
    L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
      ...opciones, attribution: 'Tiles &copy; Esri &mdash; Source: Esri, Maxar, Earthstar Geographics, and the GIS User Community',
    }).addTo(satelite);
    L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/{z}/{y}/{x}', {
      ...opciones, attribution: '',
    }).addTo(satelite);
    L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}', {
      ...opciones, attribution: '',
    }).addTo(satelite);
    let activo = false;
    return {
      setSatelite(encender) {
        activo = !!encender;
        if (activo) {
          if (map.hasLayer(calles)) map.removeLayer(calles);
          if (!map.hasLayer(satelite)) satelite.addTo(map);
        } else {
          if (map.hasLayer(satelite)) map.removeLayer(satelite);
          if (!map.hasLayer(calles)) calles.addTo(map);
        }
      },
      esSatelite() { return activo; },
    };
  }
  function mapPickerHtml() {
    return `<div class="rounded-2xl border border-borde bg-slate-50 p-3 space-y-2.5" data-map-picker>
      <button type="button" class="btn-primary w-full !py-2.5" data-map-toggle>📍 Elegir ubicación en el mapa</button>
      <div class="hidden space-y-2.5" data-map-panel>
        <div class="relative z-0 w-full h-64 rounded-2xl overflow-hidden border border-borde bg-slate-100" data-map-canvas>
          <div style="position:absolute;left:50%;top:50%;transform:translate(-50%,-100%);z-index:700;pointer-events:none;filter:drop-shadow(0 4px 6px rgba(15,23,42,.35));">
            <svg width="40" height="48" viewBox="0 0 24 24" fill="#1F4FD8" stroke="#ffffff" stroke-width="1.5" stroke-linejoin="round"><path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"/></svg>
          </div>
          <button type="button" data-map-layer class="absolute top-2 right-2 z-[800] bg-white/95 backdrop-blur border border-borde rounded-full px-3 py-2 text-xs font-extrabold text-principal shadow-lg">🛰️ Satélite</button>
        </div>
        <div class="rounded-xl bg-white border border-borde px-3 py-2 text-xs font-bold text-principal text-center" data-map-coords>Lat: —, Lng: —</div>
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
          <button type="button" class="btn-soft !py-2.5 !text-xs" data-map-gps>📍 Usar mi ubicación GPS actual</button>
          <button type="button" class="btn-primary !py-2.5 !text-xs" data-map-ok>Aceptar ubicación</button>
        </div>
      </div>
    </div>`;
  }
  function wireMapPicker(form) {
    const root = form?.querySelector('[data-map-picker]');
    if (!root || root.dataset.wired === '1') return;
    root.dataset.wired = '1';
    const toggleBtn = root.querySelector('[data-map-toggle]');
    const panel = root.querySelector('[data-map-panel]');
    const canvas = root.querySelector('[data-map-canvas]');
    const coordsEl = root.querySelector('[data-map-coords]');
    const gpsBtn = root.querySelector('[data-map-gps]');
    const okBtn = root.querySelector('[data-map-ok]');
    const layerBtn = root.querySelector('[data-map-layer]');
    const latEl = form.elements['latitud'], lngEl = form.elements['longitud'];
    if (!toggleBtn || !panel || !canvas || !coordsEl || !gpsBtn || !okBtn || !latEl || !lngEl) return;
    let map = null;
    let capas = null;
    let satelite = false;
    const fmt = (n) => Number(n).toFixed(6);
    const actualizarTexto = (lat, lng) => { coordsEl.textContent = `Lat: ${fmt(lat)}, Lng: ${fmt(lng)}`; };
    const leerValor = (el, fallback) => {
      const n = Number(String(el.value || '').trim().replace(',', '.'));
      return Number.isFinite(n) ? n : fallback;
    };
    const actualizarDesdeMapa = () => {
      if (!map) return;
      const c = map.getCenter();
      actualizarTexto(c.lat, c.lng);
    };
    const initMapa = () => {
      if (map || !window.L) return;
      const lat = leerValor(latEl, EDIFICIO.lat), lng = leerValor(lngEl, EDIFICIO.lng);
      map = L.map(canvas, { zoomControl: true, scrollWheelZoom: true, maxZoom: 20 }).setView([lat, lng], 17);
      capas = crearCapasMapa(map);
      form._pickerLayers = capas;
      map.on('move', actualizarDesdeMapa);
      map.on('moveend', actualizarDesdeMapa);
      map.on('zoomend', actualizarDesdeMapa);
      form._pickerMap = map;
      actualizarTexto(lat, lng);
      setTimeout(() => { try { map.invalidateSize(); actualizarDesdeMapa(); } catch (e) {} }, 80);
    };
    toggleBtn.addEventListener('click', () => {
      const abrir = panel.classList.contains('hidden');
      if (!abrir) {
        panel.classList.add('hidden');
        toggleBtn.textContent = '📍 Elegir ubicación en el mapa';
        return;
      }
      if (!window.L) { toast('No se pudo cargar el mapa. Revisa tu conexión.', 'error'); return; }
      panel.classList.remove('hidden');
      toggleBtn.textContent = '🗺️ Ocultar mapa';
      initMapa();
      if (map) {
        const lat = leerValor(latEl, EDIFICIO.lat), lng = leerValor(lngEl, EDIFICIO.lng);
        map.setView([lat, lng], 17);
        actualizarTexto(lat, lng);
        setTimeout(() => { try { map.invalidateSize(); actualizarTexto(lat, lng); } catch (e) {} }, 80);
      }
    });
    gpsBtn.addEventListener('click', () => {
      if (!navigator.geolocation) { toast('Tu navegador no permite geolocalización.', 'error'); return; }
      const txt = gpsBtn.textContent;
      gpsBtn.disabled = true; gpsBtn.textContent = 'Obteniendo ubicación…';
      navigator.geolocation.getCurrentPosition((pos) => {
        gpsBtn.disabled = false; gpsBtn.textContent = txt;
        const lat = pos.coords.latitude, lng = pos.coords.longitude;
        if (map) { map.setView([lat, lng], 17); actualizarTexto(lat, lng); }
        toast('Ubicación GPS centrada en el mapa');
      }, (err) => {
        gpsBtn.disabled = false; gpsBtn.textContent = txt;
        const msg = err && err.code === 1 ? 'Permiso de ubicación denegado. Actívalo en los ajustes del navegador.' : 'No se pudo obtener tu ubicación. Inténtalo de nuevo.';
        toast(msg, 'error');
      }, { enableHighAccuracy: true, timeout: 12000, maximumAge: 60000 });
    });
    okBtn.addEventListener('click', () => {
      let lat, lng;
      if (map) { const c = map.getCenter(); lat = c.lat; lng = c.lng; }
      else { lat = leerValor(latEl, EDIFICIO.lat); lng = leerValor(lngEl, EDIFICIO.lng); }
      latEl.value = fmt(lat); lngEl.value = fmt(lng);
      actualizarTexto(lat, lng);
      panel.classList.add('hidden');
      toggleBtn.textContent = '📍 Elegir ubicación en el mapa';
      toast('Ubicación seleccionada');
    });
    layerBtn?.addEventListener('click', () => {
      satelite = !satelite;
      if (capas) capas.setSatelite(satelite);
      layerBtn.textContent = textoBotonCapa(satelite);
    });
  }
  function comprimirImagenLocal(file, max = 1280, quality = 0.82) {
    return new Promise((resolve, reject) => {
      if (!file || !String(file.type || '').startsWith('image/')) return reject(new Error('Selecciona una imagen válida.'));
      const url = URL.createObjectURL(file);
      const img = new Image();
      img.onload = () => {
        try {
          const w = img.naturalWidth || img.width, h = img.naturalHeight || img.height;
          if (!w || !h) throw new Error('No se pudo leer la imagen.');
          const escala = Math.min(1, max / Math.max(w, h));
          const outW = Math.max(1, Math.round(w * escala)), outH = Math.max(1, Math.round(h * escala));
          const canvas = document.createElement('canvas');
          canvas.width = outW; canvas.height = outH;
          const ctx = canvas.getContext('2d');
          ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, outW, outH);
          ctx.drawImage(img, 0, 0, outW, outH);
          URL.revokeObjectURL(url);
          canvas.toBlob((blob) => blob ? resolve(blob) : reject(new Error('No se pudo procesar la imagen.')), 'image/jpeg', quality);
        } catch (e) { URL.revokeObjectURL(url); reject(e); }
      };
      img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('No se pudo leer la imagen.')); };
      img.src = url;
    });
  }
  async function subirFotoDirectorio(file) {
    if (!file || !file.size) return null;
    const blob = await comprimirImagenLocal(file);
    const path = `directorio/${Date.now()}.jpg`;
    const { error } = await sb.storage.from(BUCKET).upload(path, blob, { upsert: false, contentType: 'image/jpeg', cacheControl: '3600' });
    if (error) throw new Error('No se pudo subir la foto: ' + error.message);
    return path;
  }

  /* ============================ FORM / MODAL ============================ */
  const fld = (label, inner, hint = '') => `<label class="block"><span class="form-label">${esc(label)}</span>${inner}${hint ? `<span class="text-[11px] text-secundario mt-1 block">${hint}</span>` : ''}</label>`;
  const inp = (name, label, o = {}) => fld(label, `<input class="form-input" name="${esc(name)}" type="${o.type || 'text'}" ${o.value != null ? `value="${esc(o.value)}"` : ''} ${o.placeholder ? `placeholder="${esc(o.placeholder)}"` : ''} ${o.attrs || ''}>`, o.hint || '');
  const ta = (name, label, o = {}) => fld(label, `<textarea class="form-input" name="${esc(name)}" ${o.placeholder ? `placeholder="${esc(o.placeholder)}"` : ''} ${o.attrs || ''}>${esc(o.value || '')}</textarea>`, o.hint || '');
  const sel = (name, label, options, value = '', o = {}) => fld(label, `<select class="form-input" name="${esc(name)}" ${o.attrs || ''}>${options.map((op) => { const [v, l] = Array.isArray(op) ? op : [op, op]; return `<option value="${esc(v)}" ${String(v) === String(value) ? 'selected' : ''}>${esc(l)}</option>`; }).join('')}</select>`, o.hint || '');
  const chk = (name, label, checked = false, attrs = '') => `<label class="flex items-center gap-2.5 text-sm font-semibold text-principal"><input type="checkbox" name="${esc(name)}" class="w-4.5 h-4.5 rounded accent-primario" ${checked ? 'checked' : ''} ${attrs}><span>${esc(label)}</span></label>`;
  const fileInp = (name, label, o = {}) => fld(label, `<input class="form-input" type="file" name="${esc(name)}" accept="image/*" ${o.multiple ? 'multiple' : ''} ${o.attrs || ''}>`, o.hint || '');
  const formVal = (fd, n) => String(fd.get(n) || '').trim();
  const formNum = (fd, n) => { const raw = String(fd.get(n) || '').trim(); return raw === '' ? null : Number(raw); };
  const formCoord = (fd, n) => { const raw = String(fd.get(n) || '').trim().replace(',', '.'); return raw === '' ? null : Number(raw); };
  const formBool = (form, n) => !!form.elements[n]?.checked;
  function closeModal() {
    const form = $('modal-form');
    if (form && form._pickerMap) {
      try { form._pickerMap.remove(); } catch (e) {}
      form._pickerMap = null;
    }
    $('modal-root').innerHTML = '';
  }
  function openModal(o) {
    const { title, html = '', submitText = 'Guardar', cancelText = 'Cancelar', onSubmit, size = 'md', hideFooter = false, onMount, danger = false } = o;
    const max = size === 'xl' ? 'sm:max-w-2xl' : size === 'lg' ? 'sm:max-w-xl' : size === 'sm' ? 'sm:max-w-sm' : 'sm:max-w-lg';
    $('modal-root').innerHTML = `<div class="fixed inset-0 z-[100] flex items-end sm:items-center justify-center bg-slate-950/55 backdrop-blur-sm p-0 sm:p-4" id="modal-backdrop">
      <div class="w-full ${max} bg-white rounded-t-3xl sm:rounded-3xl shadow-2xl max-h-[93vh] flex flex-col sheet-in overflow-hidden">
        <div class="flex items-center justify-between gap-3 px-5 py-4 border-b border-borde shrink-0">
          <h3 class="text-base font-extrabold text-principal truncate">${esc(title)}</h3>
          <button type="button" data-modal-close class="w-9 h-9 rounded-full bg-slate-100 text-slate-500 grid place-items-center text-lg shrink-0">✕</button>
        </div>
        <form id="modal-form" class="flex flex-col min-h-0 flex-1" novalidate>
          <div class="p-5 overflow-y-auto space-y-4">${html}</div>
          ${hideFooter ? '' : `<div class="p-4 border-t border-borde flex gap-2 justify-end shrink-0 modal-safe bg-white"><button type="button" data-modal-close class="btn-ghost px-4 py-2.5">${esc(cancelText)}</button><button type="submit" id="modal-submit" class="${danger ? 'btn-danger' : 'btn-primary'} flex-1 sm:flex-none px-5 py-2.5">${esc(submitText)}</button></div>`}
        </form>
      </div></div>`;
    $('modal-root').querySelectorAll('[data-modal-close]').forEach((b) => { b.onclick = closeModal; });
    $('modal-backdrop').addEventListener('mousedown', (e) => { if (e.target.id === 'modal-backdrop' && $('modal-form')?.dataset.busy !== '1') closeModal(); });
    const form = $('modal-form');
    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      if (form.dataset.busy === '1') return;
      const btn = $('modal-submit'); const txt = btn?.textContent;
      form.dataset.busy = '1'; if (btn) { btn.disabled = true; btn.textContent = 'Procesando…'; }
      try { const res = await onSubmit(new FormData(form), form); if (res !== false) closeModal(); }
      catch (err) { console.error(err); toast(err?.message || 'No se pudo completar la operación', 'error'); }
      finally { form.dataset.busy = '0'; if (btn && document.body.contains(btn)) { btn.disabled = false; btn.textContent = txt || submitText; } }
    });
    if (onMount) onMount(form, $('modal-root'));
    hydrateSigned($('modal-root'));
  }
  function confirmModal(title, message, onYes, confirmText = 'Confirmar', danger = true) {
    openModal({ title, html: `<p class="text-sm text-secundario leading-relaxed">${esc(message)}</p>`, submitText: confirmText, onSubmit: async () => { await onYes(); }, size: 'sm', danger });
  }

  /* ============================ AUTH ============================ */
  const authErr = (e) => {
    const m = String(e?.message || e || '').toLowerCase();
    if (m.includes('invalid login credentials')) return 'Correo o contraseña incorrectos.';
    if (m.includes('email not confirmed')) return 'Debes confirmar tu correo antes de ingresar.';
    if (m.includes('rate limit') || m.includes('too many')) return 'Demasiados intentos. Espera unos minutos e inténtalo nuevamente.';
    if (m.includes('failed to fetch') || m.includes('network')) return 'Sin conexión con el servidor. Revisa tu internet e intenta otra vez.';
    return e?.message || 'Ocurrió un error inesperado.';
  };
  async function fetchPerfil(userId) {
    const { data, error } = await sb.from('perfiles').select('*').eq('id', userId).maybeSingle();
    if (error && !String(error.message || '').includes('0 rows')) throw error;
    return data || null;
  }
  async function logEvent(tipo, detalle) { try { await sb.rpc('registrar_evento', { p_tipo: tipo, p_detalle: detalle }); } catch (e) { console.warn('registrar_evento', e); } }

  function renderLogin(view = 'login') {
    const v = view || 'login';
    state.perfil = null;
    appRoot.innerHTML = `<div class="min-h-screen hero-marino relative overflow-hidden flex items-center justify-center p-4 sm:p-8">
      <div class="absolute -top-24 -right-24 w-80 h-80 rounded-full bg-cyan-400/20 blur-3xl"></div>
      <div class="absolute -bottom-32 -left-20 w-96 h-96 rounded-full bg-indigo-500/20 blur-3xl"></div>
      <div class="relative w-full max-w-5xl grid lg:grid-cols-[1.05fr_.95fr] gap-8 items-center">
        <div class="text-white px-2 sm:px-4 pt-4 lg:pt-0">
          <div class="inline-flex items-center gap-3 glass rounded-2xl px-4 py-3 mb-6">
            <img src="icono_app.png" alt="La Mar 2020" class="w-12 h-12 rounded-2xl shadow-lg">
            <div><div class="text-lg font-extrabold leading-tight">La Mar 2020</div><div class="text-[11px] text-cyan-100/80 font-semibold tracking-wide uppercase">Punta Hermosa · Control de edificio</div></div>
          </div>
          <h1 class="text-3xl sm:text-5xl font-black tracking-tight leading-[1.08]">Tu edificio,<br><span class="text-cyan-300">en un solo lugar.</span></h1>
          <p class="text-sm sm:text-base text-slate-200/85 mt-4 max-w-md leading-relaxed">Paquetes, visitas, reservas de parrilla, medidores, incidencias y toda la comunidad de La Mar 2020, disponible desde tu laptop o iPhone.</p>
          <div class="hidden sm:grid grid-cols-2 gap-3 mt-7 max-w-md">
            ${[['📦', 'Paquetes y pases rápidos'], ['🔥', 'Reservas de parrilla'], ['💧', 'Medidores y lavandería'], ['🧰', 'Módulos de conserjería']].map(([i, t]) => `<div class="glass-soft rounded-2xl px-3.5 py-3 text-xs font-semibold flex items-center gap-2.5 text-slate-100"><span class="text-lg">${i}</span>${esc(t)}</div>`).join('')}
          </div>
        </div>
        <div class="bg-white rounded-3xl shadow-2xl p-5 sm:p-8 w-full max-w-md mx-auto fade-up">
          <div class="flex items-center gap-3 mb-5 lg:hidden">
            <img src="icono_app.png" alt="La Mar 2020" class="w-11 h-11 rounded-2xl shadow-soft"><div><div class="font-extrabold text-principal">La Mar 2020</div><div class="text-[11px] text-secundario font-semibold">Control de edificio</div></div>
          </div>
          ${v === 'login' ? `
            <h2 class="text-xl font-extrabold text-principal">Bienvenido</h2>
            <p class="text-sm text-secundario mt-1 mb-5">Ingresa con tu correo y contraseña.</p>
            <form id="login-form" class="space-y-4">
              ${inp('email', 'Correo electrónico', { type: 'email', placeholder: 'tucorreo@ejemplo.com', attrs: 'autocomplete="username" inputmode="email"' })}
              ${inp('password', 'Contraseña', { type: 'password', placeholder: '••••••••', attrs: 'autocomplete="current-password"' })}
              <button type="submit" id="login-btn" class="btn-primary w-full py-3.5 text-[15px]">Ingresar</button>
            </form>
            <div class="flex items-center justify-between gap-2 mt-4 text-xs sm:text-[13px] font-bold">
              <button type="button" class="text-primario" onclick="App.loginView('recuperar')">¿Olvidaste tu contraseña?</button>
              <button type="button" class="text-primarioOscuro" onclick="App.loginView('activar')">Activar mi cuenta</button>
            </div>
            <div class="mt-6 rounded-2xl bg-azulSuave/70 px-3.5 py-3 text-[11px] leading-relaxed text-primarioOscuro font-medium">💡 Si eres propietario o inquilino y aún no tienes contraseña, pulsa <b>Activar mi cuenta</b> con el correo que registraste en portería.</div>` : v === 'activar' ? `
            <button type="button" class="text-xs font-bold text-secundario mb-3" onclick="App.loginView('login')">← Volver al ingreso</button>
            <h2 class="text-xl font-extrabold text-principal">Activar mi cuenta</h2>
            <p class="text-sm text-secundario mt-1 mb-5">Crea tu contraseña con el correo preautorizado en el padrón del edificio.</p>
            <form id="activate-form" class="space-y-3.5">
              ${inp('nombre', 'Nombre completo', { placeholder: 'Nombres y apellidos' })}
              ${inp('email', 'Correo electrónico', { type: 'email', placeholder: 'tucorreo@ejemplo.com', attrs: 'autocomplete="username" inputmode="email"' })}
              ${inp('password', 'Crea tu contraseña', { type: 'password', placeholder: 'Mínimo 6 caracteres', attrs: 'autocomplete="new-password"' })}
              <button type="submit" id="activate-btn" class="btn-primary w-full py-3.5 text-[15px]">Activar mi cuenta</button>
            </form>` : `
            <button type="button" class="text-xs font-bold text-secundario mb-3" onclick="App.loginView('login')">← Volver al ingreso</button>
            <h2 class="text-xl font-extrabold text-principal">Recuperar contraseña</h2>
            <p class="text-sm text-secundario mt-1 mb-5">Te enviaremos un enlace a tu correo para crear una Nueva contraseña.</p>
            <form id="recover-form" class="space-y-3.5">
              ${inp('email', 'Correo electrónico', { type: 'email', placeholder: 'tucorreo@ejemplo.com', attrs: 'autocomplete="email" inputmode="email"' })}
              <button type="submit" id="recover-btn" class="btn-primary w-full py-3.5 text-[15px]">Enviar enlace</button>
            </form>`}
          <p class="text-center text-[11px] text-secundario mt-6">🔒 Acceso privado · Edificio La Mar 2020</p>
        </div>
      </div>
    </div>`;
    const loginForm = $('login-form');
    if (loginForm) loginForm.addEventListener('submit', async (e) => { e.preventDefault(); const f = loginForm; const btn = $('login-btn'); const email = formVal(new FormData(f), 'email'), pass = String(f.elements.password.value || ''); if (!email || !pass) return toast('Ingresa tu correo y contraseña.', 'error'); setBtn(btn, true, 'Ingresando…'); try { const { data, error } = await sb.auth.signInWithPassword({ email, password: pass }); if (error) throw error; await enterSession(data.user); } catch (err) { console.error(err); toast(authErr(err), 'error'); } finally { if ($('login-btn')) setBtn($('login-btn'), false, 'Ingresar'); } });
    const actForm = $('activate-form');
    if (actForm) actForm.addEventListener('submit', async (e) => { e.preventDefault(); const f = actForm; const fd = new FormData(f); const nombre = formVal(fd, 'nombre'), email = formVal(fd, 'email').toLowerCase(), pass = String(f.elements.password.value || ''); if (!nombre) return toast('Ingresa tu nombre completo.', 'error'); if (!email.includes('@')) return toast('Ingresa un correo válido.', 'error'); if (pass.length < 6) return toast('La contraseña debe tener al menos 6 caracteres.', 'error'); const btn = $('activate-btn'); setBtn(btn, true, 'Activando…'); try { await activarCuenta(email, pass, nombre); } catch (err) { console.error(err); toast(authErr(err), 'error'); } finally { if ($('activate-btn')) setBtn($('activate-btn'), false, 'Activar mi cuenta'); } });
    const recForm = $('recover-form');
    if (recForm) recForm.addEventListener('submit', async (e) => { e.preventDefault(); const email = formVal(new FormData(recForm), 'email'); if (!email.includes('@')) return toast('Ingresa un correo válido.', 'error'); const btn = $('recover-btn'); setBtn(btn, true, 'Enviando…'); try { const { error } = await sb.auth.resetPasswordForEmail(email, { redirectTo: location.href.split('#')[0] }); if (error) throw error; toast('Te enviamos un enlace de recuperación. Revisa tu correo (y spam).'); renderLogin('login'); } catch (err) { toast(authErr(err), 'error'); } finally { if ($('recover-btn')) setBtn($('recover-btn'), false, 'Enviar enlace'); } });
  }
  function setBtn(btn, busy, busyText) {
    if (!btn) return;
    if (busy) { btn.dataset.txt = btn.textContent; btn.disabled = true; btn.textContent = busyText || 'Procesando…'; }
    else { btn.disabled = false; btn.textContent = btn.dataset.txt || busyText || btn.textContent; }
  }

  async function activarCuenta(email, pass, nombre) {
    let user = null;
    const si = await sb.auth.signInWithPassword({ email, password: pass });
    if (!si.error) user = si.data.user;
    else {
      const su = await sb.auth.signUp({ email, password: pass });
      if (su.error) {
        if (String(su.error.message || '').toLowerCase().includes('already')) throw new Error('Ese correo ya está registrado. Ingresa con tu contraseña o usa “¿Olvidaste tu contraseña?”.');
        throw su.error;
      }
      if (!su.data.session) throw new Error('Cuenta creada. Revisa tu correo, confirma tu cuenta e inicia sesión para completar la activación.');
      user = su.data.user;
    }
    const { error: errAct } = await sb.rpc('activar_cuenta', { p_nombre: nombre || null });
    if (errAct) { await sb.auth.signOut().catch(() => {}); const msg = String(errAct.message || ''); if (/padr[oó]n|figura/i.test(msg)) throw new Error('Ese correo no figura en el padrón del edificio. Pide al conserje que te registre.'); throw errAct; }
    let perfil = await fetchPerfil(user.id);
    if (!perfil) { await sb.auth.signOut().catch(() => {}); throw new Error('Ese correo no figura en el padrón del edificio. Pide al conserje que te registre.'); }
    await enterSession(user);
  }

  async function enterSession(user) {
    let perfil = await fetchPerfil(user.id);
    if (!perfil) {
      try { await sb.rpc('activar_cuenta', { p_nombre: null }); } catch (e) { console.warn('activar_cuenta auto', e); }
      perfil = await fetchPerfil(user.id);
    }
    if (!perfil) { await sb.auth.signOut().catch(() => {}); throw new Error('Tu cuenta no figura en el padrón del edificio. Pide al conserje que te registre.'); }
    state.perfil = {
      id: perfil.id, nombre: perfil.nombre, email: perfil.email, rol: String(perfil.rol || '').toLowerCase(), depto: perfil.depto || null,
      foto_url: perfil.foto_url || null, telefono: perfil.telefono || ''
    };
    state.signed.clear();
    state.avatarVer = Date.now();
    await loadAll();
    if (state.perfil.rol === ROLES.INQUILINO) {
      const email = String(state.perfil.email || '').toLowerCase();
      const ok = (state.data.inquilinos || []).some((i) => (i.usuario_id === state.perfil.id || String(i.email || '').toLowerCase() === email) && i.activo && String(i.fecha_fin || '').slice(0, 10) >= todayISO());
      if (!ok) { await sb.auth.signOut().catch(() => {}); state.perfil = null; throw new Error('Tu acceso como inquilino temporal venció. Contacta al propietario.');
      }
    }
    loadPrivate(); resetUiForRole();
    await logEvent('Acceso', `${state.perfil.nombre} (${state.perfil.rol}) inició sesión`);
    subscribeRealtime(); startAlarmWatcher(); buildShell(); navigate('panel', false);
  }

  async function logout() {
    try { if (state.realtime) await sb.removeChannel(state.realtime); } catch (e) {}
    state.realtime = null; stopAlarmWatcher(); if (state.timerTick) { clearInterval(state.timerTick); state.timerTick = null; }
    destroyMap(); state.perfil = null; state.data = {}; state.signed.clear(); state.avatarVer = 0; state.priv = { tareas: [], historial: [], trabajos: [], mantenimientos: [], alarmas: [] };
    closeModal();
    try { await sb.auth.signOut(); } catch (e) {}
    renderLogin('login');
  }

  function showResetPasswordModal() {
    openModal({
      title: 'Nueva contraseña', size: 'sm', submitText: 'Guardar contraseña',
      html: `<p class="text-sm text-secundario">Ingresa tu nueva contraseña (mínimo 6 caracteres).</p>${inp('p1', 'Nueva contraseña', { type: 'password', attrs: 'autocomplete="new-password"' })}${inp('p2', 'Repetir contraseña', { type: 'password', attrs: 'autocomplete="new-password"' })}`,
      onSubmit: async (fd) => {
        const p1 = String(fd.get('p1') || ''), p2 = String(fd.get('p2') || '');
        if (p1.length < 6) throw new Error('La contraseña debe tener al menos 6 caracteres.');
        if (p1 !== p2) throw new Error('Las contraseñas no coinciden.');
        const { data, error } = await sb.auth.updateUser({ password: p1 });
        if (error) throw error;
        state.recovery = false; toast('Contraseña actualizada. Ya puedes ingresar.');
        if (data?.user && !state.perfil) { try { await enterSession(data.user); } catch (e) { toast(authErr(e), 'error'); renderLogin('login'); } }
      }
    });
  }
  async function bootAuth() {
    sb.auth.onAuthStateChange((event) => {
      if (event === 'PASSWORD_RECOVERY') { state.recovery = true; setTimeout(() => { if (!document.querySelector('#modal-form')) showResetPasswordModal(); }, 60); }
    });
    try {
      const { data: { session } } = await sb.auth.getSession();
      if (session && !state.recovery) {
        try { await enterSession(session.user); } catch (e) { console.error(e); if (!state.perfil) renderLogin('login'); toast(authErr(e), 'error'); }
      } else if (!session && !state.recovery) renderLogin('login');
      else if (state.recovery) setTimeout(() => { if (!document.querySelector('#modal-form')) showResetPasswordModal(); }, 250);
    } catch (e) { console.error(e); renderLogin('login'); }
  }

  /* ============================ DATA / REALTIME ============================ */
  async function fetchTable(t) {
    try {
      const orderCol = t === 'departamentos' ? 'numero' : 'id';
      const { data, error } = await sb.from(t).select('*').order(orderCol, { ascending: false }).limit(3000);
      if (error) { console.warn('[fetch]', t, error.message); state.failed.push(t); return []; }
      return data || [];
    } catch (e) { console.warn('[fetch]', t, e); state.failed.push(t); return []; }
  }
  async function loadAll() {
    state.failed = [];
    const rows = await Promise.all(TABLES.map(fetchTable));
    const d = {}; TABLES.forEach((t, i) => { d[t] = rows[i] || []; });
    d.integrantes?.sort((a, b) => Number(a.id) - Number(b.id));
    d.checklist_plantilla?.sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0));
    d.checklist_items?.sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0));
    d.reglamento_convivencia?.sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0) || Number(a.id) - Number(b.id));
    d.telefonos_emergencia?.sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0) || Number(a.id) - Number(b.id));
    d.departamentos?.sort((a, b) => String(a.numero || '').localeCompare(String(b.numero || ''), 'es', { numeric: true }));
    state.data = d; state.loadedAt = new Date();
    // Respaldo local de los módulos privados del conserje (si Supabase no responde).
    if (esConserje()) {
      if (!state.failed.includes('checklist_registros') && !state.failed.includes('checklist_items') && !state.failed.includes('checklist_plantilla')) {
        try { localStorage.setItem('conserje_checklist_cache_' + uid(), JSON.stringify({ plantilla: d.checklist_plantilla, registros: d.checklist_registros, items: d.checklist_items })); } catch (e) {}
      } else {
        try { const c = JSON.parse(localStorage.getItem('conserje_checklist_cache_' + uid()) || 'null'); if (c) { d.checklist_plantilla = c.plantilla || []; d.checklist_registros = c.registros || []; d.checklist_items = c.items || []; } } catch (e) {}
      }
      if (!state.failed.includes('inventario')) { try { localStorage.setItem('conserje_inventario_cache_' + uid(), JSON.stringify(d.inventario)); } catch (e) {} }
      else { try { const c = JSON.parse(localStorage.getItem('conserje_inventario_cache_' + uid()) || 'null'); if (Array.isArray(c)) d.inventario = c; } catch (e) {} }
    }
  }
  let reloadTimer = null;
  function scheduleReload() {
    clearTimeout(reloadTimer);
    reloadTimer = setTimeout(async () => {
      if (!state.perfil) return;
      await loadAll();
      if (!document.querySelector('#modal-form') && !document.getElementById('photo-backdrop')) renderPage();
    }, 900);
  }
  function subscribeRealtime() {
    try {
      if (state.realtime) sb.removeChannel(state.realtime);
      let ch = sb.channel('lamar2020-web');
      ['paquetes', 'visitas', 'reservas', 'incidencias', 'anuncios', 'solicitudes_servicio', 'solicitudes_reposicion', 'compras', 'reporte_danos_reparaciones', 'medidores', 'monedas_lavanderia', 'gastos', 'inquilinos', 'checklist_registros', 'checklist_items', 'inventario', 'eventos'].forEach((t) => { ch = ch.on('postgres_changes', { event: '*', schema: 'condominio', table: t }, scheduleReload); });
      state.realtime = ch.subscribe();
    } catch (e) { console.warn('Realtime no disponible', e); }
  }
  async function refreshData(showToast = true) {
    await loadAll();
    if (showToast) toast('Datos actualizados');
    if (state.tab === 'plano') renderPage(false); else renderPage();
  }

  /* ============================ VISIBILIDAD (Reglas.kt) ============================ */
  const veTodo = () => esStaff();
  function navAllowed(tab) {
    if (tab === 'mas') return true;
    return NAV.some((g) => g.items.some((it) => it.id === tab && it.roles.includes(role())));
  }
  function paquetesVisibles() { return byIdDesc(state.data.paquetes).filter((p) => veTodo() || p.depto === myDepto()); }
  function visitasVisibles() { return byIdDesc(state.data.visitas).filter((v) => veTodo() || v.depto === myDepto()); }
  function reservasVisibles() { return byIdDesc(state.data.reservas).filter((r) => veTodo() || r.depto === myDepto()); }
  function gastosVisibles() { if (esAdmin()) return byIdDesc(state.data.gastos); if (role() === ROLES.PROPIETARIO) return byIdDesc(state.data.gastos).filter((g) => g.depto === myDepto()); return []; }
  function incidenciasVisibles() {
    if (esAdmin()) return byIdDesc(state.data.incidencias);
    if (esConserje()) return [];
    const u = state.perfil;
    return byIdDesc(state.data.incidencias).filter((i) => i.reportado_por === u.id || (u.depto && i.depto_reportante === u.depto) || (!i.depto_reportante && u.depto && i.depto === u.depto));
  }
  function medidoresVisibles() {
    if (veTodo()) return byIdDesc(state.data.medidores);
    if (role() === ROLES.PROPIETARIO) return byIdDesc(state.data.medidores).filter((m) => m.tipo === 'Agua departamento' && m.depto === myDepto());
    return [];
  }
  function monedasVisibles() {
    if (veTodo()) return byIdDesc(state.data.monedas_lavanderia);
    if (role() === ROLES.PROPIETARIO) return byIdDesc(state.data.monedas_lavanderia).filter((m) => m.depto === myDepto());
    return [];
  }
  function comprasVisibles() {
    if (esAdmin()) return byIdDesc(state.data.compras);
    if (esConserje()) return byIdDesc(state.data.compras).filter((c) => c.tipo === 'Reembolso conserje');
    return [];
  }
  function solicitudesServicioVisibles() {
    if (veTodo()) return byIdDesc(state.data.solicitudes_servicio);
    return byIdDesc(state.data.solicitudes_servicio).filter((s) => s.depto === myDepto());
  }
  function solicitudesReposicionVisibles() {
    if (esAdmin()) return byIdDesc(state.data.solicitudes_reposicion);
    if (esConserje()) return byIdDesc(state.data.solicitudes_reposicion).filter((s) => !s.solicitado_por || s.solicitado_por === uid());
    return [];
  }
  function deptoRow(depto) { return (state.data.departamentos || []).find((d) => d.numero === depto); }
  function integrantesDe(depto) { return (state.data.integrantes || []).filter((i) => i.depto === depto); }
  function integrantesActivosDe(depto) { return integrantesDe(depto).filter((i) => i.activo); }
  function inquilinoVigenteDe(depto) { return (state.data.inquilinos || []).filter((i) => i.depto === depto && i.activo && String(i.fecha_fin || '').slice(0, 10) >= todayISO()).sort((a, b) => Number(b.id) - Number(a.id))[0] || null; }
  function destinatariosDe(depto) {
    const names = integrantesActivosDe(depto).map((i) => String(i.nombre || '').trim()).filter(Boolean);
    const inq = inquilinoVigenteDe(depto); if (inq?.nombre) names.push(inq.nombre.trim());
    return [...new Set(names)];
  }
  function deptoContacto(depto) {
    const d = deptoRow(depto);
    if (d?.whatsapp) return d.whatsapp;
    const inq = inquilinoVigenteDe(depto); if (inq?.whatsapp) return inq.whatsapp;
    const it = integrantesActivosDe(depto).find((i) => i.whatsapp); if (it?.whatsapp) return it.whatsapp;
    return d?.telefono || d?.whatsapp || '';
  }
  function waLink(numero, texto) { const p = cleanPhone(numero); if (!p) return ''; return `https://wa.me/${p}?text=${encodeURIComponent(texto || '')}`; }
  function openWaLibre(texto) { window.open(`https://wa.me/?text=${encodeURIComponent(texto || '')}`, '_blank', 'noopener'); }
  function alertaExtintor() {
    const rows = (state.data.mantenimientos_detalle || []).filter((m) => m.servicio === 'EXTINTORES_RECARGA' && m.proxima_recarga).sort((a, b) => Number(b.id) - Number(a.id));
    const last = rows[0]; if (!last) return null;
    const d = daysUntil(last.proxima_recarga);
    return d != null && d <= 30 ? { ...last, dias: d } : null;
  }
  function estadoInquilino(i) { if (!i.activo) return 'Desactivado'; return String(i.fecha_fin || '').slice(0, 10) < todayISO() ? 'Vencido' : 'Vigente'; }
  function deptoOptions(includeGeneral = false) {
    const opts = (state.data.departamentos || []).map((d) => [d.numero, `${d.numero}${d.propietario && d.propietario !== '—' ? ' · ' + d.propietario : ''}`]);
    return includeGeneral ? [['', 'Sin departamento'], ...opts] : opts;
  }
  function resetUiForRole() {
    state.ui = {
      paqFilter: 'Recibido', paqQ: '', visFilter: 'Todas', visQ: '', resFilter: 'Todas', anQ: '',
      medSub: 'lecturas', medPeriodo: 'Todos', medTipo: 'Todos',
      checklistFecha: todayISO(), checklistTurno: 'Mañana', checklistSoloAbiertos: false,
      invFilter: 'Todos', invQ: '', repFilter: 'Pendiente', compFilter: 'Todos', compQ: '', gastoFilter: 'Todos',
      incFilter: 'Todas', incQ: '', danoFilter: 'Todos', dirSub: 'directorio', dirQ: '', dirTipo: 'Todos', solFilter: 'Todas',
      bitQ: '', bitTipo: 'Todos', padronSub: 'deptos', padronQ: '', padronTipo: 'Todos', planoRubro: 'TODOS', pickLocal: null
    };
  }

  /* ============================ SHELL / NAVEGACIÓN ============================ */
  function navSideHtml() {
    return NAV.map((g) => {
      const items = g.items.filter((it) => it.roles.includes(role())); if (!items.length) return '';
      return `<div class="mb-4"><div class="px-3 mb-1.5 text-[10px] font-extrabold uppercase tracking-[0.14em] text-slate-400/80">${esc(g.group)}</div><div class="space-y-0.5">${items.map((it) => `<button type="button" data-side="${it.id}" onclick="App.go('${it.id}')" class="side-item w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-[13px] font-bold text-slate-300 hover:bg-white/10 hover:text-white transition text-left"><span class="w-7 h-7 rounded-lg bg-white/10 grid place-items-center text-[15px] shrink-0">${ICONO[it.id] || '•'}</span><span class="truncate">${esc(it.label)}</span></button>`).join('')}</div></div>`;
    }).join('');
  }
  function buildShell() {
    appRoot.innerHTML = `<div class="min-h-screen bg-fondo flex">
      <aside class="sidebar-marino hidden lg:flex lg:flex-col w-[272px] fixed inset-y-0 left-0 z-40 text-white">
        <div class="px-5 pt-6 pb-4">
          <div class="flex items-center gap-3">
            <img src="icono_app.png" alt="La Mar 2020" class="w-11 h-11 rounded-2xl shadow-lg">
            <div><div class="font-extrabold text-[17px] leading-tight">La Mar 2020</div><div class="text-[10px] uppercase tracking-[0.16em] text-cyan-200/70 font-bold">Control de edificio</div></div>
          </div>
        </div>
        <button type="button" onclick="App.go('perfil')" class="mx-4 mb-3 rounded-2xl glass-soft p-3 flex items-center gap-3 text-left hover:bg-white/10 transition" title="Mi Perfil">
          ${avatarHtml('w-10 h-10 rounded-xl text-base')}
          <div class="min-w-0 flex-1"><div class="text-[13px] font-extrabold truncate">${esc(state.perfil?.nombre || '')}</div><div class="text-[11px] text-cyan-100/80 font-semibold truncate">${esc(ROLE_LABEL[role()] || role())}${myDepto() ? ` · Depto. ${esc(myDepto())}` : ''}</div></div>
          <span class="text-cyan-100/60 text-xs shrink-0">›</span>
        </button>
        <div class="flex-1 overflow-y-auto px-3 pb-3 no-scrollbar">${navSideHtml()}</div>
        <div class="p-3 border-t border-white/10 space-y-1">
          <button type="button" onclick="App.refreshData()" class="w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-[13px] font-bold text-slate-300 hover:bg-white/10 hover:text-white transition text-left"><span class="w-7 h-7 rounded-lg bg-white/10 grid place-items-center">↻</span>Actualizar datos</button>
          <button type="button" onclick="App.askLogout()" class="w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-[13px] font-bold text-rose-200 hover:bg-rose-500/20 transition text-left"><span class="w-7 h-7 rounded-lg bg-rose-400/15 grid place-items-center">⎋</span>Cerrar sesión</button>
        </div>
      </aside>
      <div class="flex-1 lg:pl-[272px] min-h-screen flex flex-col min-w-0">
        <header class="lg:hidden sticky top-0 z-30 bg-fondo/90 backdrop-blur border-b border-borde px-4 pt-safe">
          <div class="h-14 flex items-center justify-between gap-3">
            <button type="button" onclick="App.go('panel')" class="flex items-center gap-2.5 text-left min-w-0"><img src="icono_app.png" alt="" class="w-9 h-9 rounded-xl shadow-soft shrink-0"><div class="min-w-0"><div class="text-[13px] font-extrabold text-principal leading-tight truncate">La Mar 2020</div><div id="mobile-title" class="text-[10px] text-secundario font-bold truncate">Panel principal</div></div></button>
            <div class="flex items-center gap-1.5 shrink-0">
              <button type="button" onclick="App.go('perfil')" class="rounded-full shrink-0 active:scale-95 transition" title="Mi Perfil · ${esc(state.perfil?.nombre || '')}">${avatarHtml('w-8 h-8 rounded-full text-xs')}</button>
              <button type="button" onclick="App.refreshData()" class="w-9 h-9 rounded-xl bg-white border border-borde grid place-items-center text-secundario" title="Actualizar">↻</button>
              <button type="button" onclick="App.askLogout()" class="w-9 h-9 rounded-xl bg-white border border-borde grid place-items-center text-error" title="Cerrar sesión">⎋</button>
            </div>
          </div>
        </header>
        <main class="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-4 sm:py-6 pb-28 lg:pb-10">
          <div id="page-head" class="hidden lg:block"></div>
          <div id="page-content" class="fade-up"></div>
        </main>
      </div>
      <nav class="lg:hidden fixed bottom-0 inset-x-0 z-40 bg-white/95 backdrop-blur border-t border-borde pb-safe">
        <div class="grid grid-cols-4 max-w-lg mx-auto px-1">
          ${[['panel', '🏠', 'Inicio'], ['paquetes', '📦', 'Operación'], ['anuncios', '📣', 'Comunidad'], ['mas', '✨', 'Más']].map(([id, ic, lb]) => `<button type="button" data-bottom="${id}" onclick="App.go('${id}')" class="bottom-item flex flex-col items-center gap-0.5 py-2.5 text-[10px] font-extrabold text-secundario"><span class="text-[19px] leading-none">${ic}</span><span>${lb}</span></button>`).join('')}
        </div>
      </nav>
    </div>`;
    if (esConserje() && state.timerTick) clearInterval(state.timerTick);
    state.timerTick = setInterval(updateTimerDom, 1000);
    hydrateAvatars(appRoot);
  }
  function updateNavState() {
    const activeBottom = ['panel', 'paquetes', 'anuncios'].includes(state.tab) ? state.tab : 'mas';
    document.querySelectorAll('[data-bottom]').forEach((b) => {
      const on = b.dataset.bottom === activeBottom;
      b.classList.toggle('text-primario', on); b.classList.toggle('text-secundario', !on);
      b.classList.toggle('bg-azulSuave/70', on); b.classList.toggle('rounded-2xl', on); b.classList.toggle('my-1', on);
    });
    document.querySelectorAll('[data-side]').forEach((b) => {
      const on = b.dataset.side === state.tab;
      b.classList.toggle('bg-white/15', on); b.classList.toggle('text-white', on); b.classList.toggle('shadow-inner', on);
    });
    document.querySelectorAll('[data-hub]').forEach((b) => {
      const on = b.dataset.hub === state.tab;
      b.classList.toggle('ring-2', on); b.classList.toggle('ring-primario', on); b.classList.toggle('bg-azulSuave', on);
    });
    const mt = $('mobile-title'); if (mt) mt.textContent = TITULOS[state.tab] || 'La Mar 2020';
  }
  function destroyMap() { try { if (state.map) { state.map.remove(); state.map = null; } } catch (e) {} }
  function pageHtml() {
    switch (state.tab) {
      case 'panel': return pagePanel();
      case 'paquetes': return pagePaquetes();
      case 'visitas': return pageVisitas();
      case 'reservas': return pageReservas();
      case 'anuncios': return pageAnuncios();
      case 'medidores': return pageMedidores();
      case 'gastos': return pageGastos();
      case 'compras': return pageCompras();
      case 'incidencias': return pageIncidencias();
      case 'danos': return pageDanos();
      case 'mantenimientos_tecnicos': return pageMantTecnicos();
      case 'directorio': return pageDirectorio();
      case 'emergencias': return pageEmergencias();
      case 'reglamento': return pageReglamento();
      case 'padron': return pagePadron();
      case 'plano': return pagePlano();
      case 'bitacora': return pageBitacora();
      case 'inventario': return pageInventario();
      case 'reposicion': return pageReposicion();
      case 'checklist': return pageChecklist();
      case 'mantenimientos': return pageMantenimientos();
      case 'rutinas': return pageRutinas();
      case 'trabajos': return pageTrabajos();
      case 'mas': return pageMas();
      case 'perfil': return pagePerfil();
      default: return emptyState('🧭', 'Módulo no disponible');
    }
  }
  function afterPage() {
    if (state.tab === 'plano') initPlanoMap();
  }
  function renderPage(opts = {}) {
    const preserve = opts.preserve !== false;
    const y = preserve ? window.scrollY : 0;
    const ae = document.activeElement; const aid = ae?.id; let ss = null, se = null;
    try { if (aid && typeof ae.selectionStart === 'number') { ss = ae.selectionStart; se = ae.selectionEnd; } } catch (e) {}
    if (state.tab !== 'plano') destroyMap();
    const content = $('page-content'); if (!content) return;
    const head = $('page-head');
    if (head) head.innerHTML = `<div class="mb-5 flex items-end justify-between gap-4"><div><div class="text-[11px] font-extrabold uppercase tracking-[0.16em] text-primario">La Mar 2020 · ${esc(ROLE_LABEL[role()] || '')}${myDepto() ? ` · Depto. ${esc(myDepto())}` : ''}</div><h1 class="text-[28px] font-black text-principal mt-0.5 leading-tight">${esc(TITULOS[state.tab] || '')}</h1></div><button type="button" onclick="App.refreshData()" class="btn-ghost"><span>↻</span> Actualizar</button></div>`;
    content.innerHTML = pageHtml();
    hydrateSigned(content); updateNavState(); afterPage();
    if (aid && document.getElementById(aid)) { const el = document.getElementById(aid); try { el.focus({ preventScroll: true }); if (ss != null && el.setSelectionRange) el.setSelectionRange(ss, se); } catch (e) {} }
    window.scrollTo({ top: y, behavior: 'instant' });
  }
  function navigate(tab, scroll = true) {
    if (!state.perfil) return;
    if (!navAllowed(tab)) tab = 'panel';
    state.tab = tab;
    if (tab !== 'plano') destroyMap();
    renderPage({ preserve: false });
    if (scroll) window.scrollTo({ top: 0, behavior: 'instant' });
  }
  function askLogout() { confirmModal('Cerrar sesión', '¿Deseas cerrar sesión en este dispositivo?', async () => { await logout(); }, 'Cerrar sesión', true); }

  /* ============================ PANEL PRINCIPAL ============================ */
  function vitalCard(v) {
    const tones = { blue: 'bg-azulSuave text-primarioOscuro', green: 'bg-exitoFondo text-exito', amber: 'bg-pendienteFondo text-pendiente', red: 'bg-errorFondo text-error', violet: 'bg-violet-100 text-violet-700', slate: 'bg-slate-100 text-slate-600', cyan: 'bg-cyan-100 text-cyan-700' };
    const onClick = v.onclick || `App.go('${v.tab}')`;
    return `<button type="button" onclick="${onClick}" class="card p-3.5 sm:p-4 text-left hover:-translate-y-0.5 active:scale-[.98] transition w-full"><div class="flex items-start justify-between gap-2"><span class="text-[11px] font-extrabold text-secundario leading-tight">${esc(v.label)}</span><span class="w-9 h-9 rounded-xl grid place-items-center text-[18px] shrink-0 ${tones[v.tone || 'blue']}">${v.icon}</span></div><div class="text-[22px] sm:text-2xl font-black text-principal mt-1.5 leading-tight break-words">${esc(String(v.value))}</div><div class="text-[11px] text-secundario mt-0.5 truncate">${esc(v.sub || '')}</div></button>`;
  }
  function pagePanel() {
    const p = state.perfil; const hr = new Date().getHours(); const saludo = hr < 12 ? 'Buenos días' : hr < 19 ? 'Buenas tardes' : 'Buenas noches';
    const fecha = new Date().toLocaleDateString('es-PE', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
    const first = String(p.nombre || '').trim().split(/\s+/)[0] || '';
    const paq = paquetesVisibles(), vis = visitasVisibles(), res = reservasVisibles(), inc = incidenciasVisibles();
    const meds = medidoresVisibles(), monedas = monedasVisibles(), danos = state.data.reporte_danos_reparaciones || [], compras = comprasVisibles();
    const priv = state.priv || {}; const ext = alertaExtintor();
    let vitals = [], actions = [], heroSub = '';
    if (esAdmin()) {
      heroSub = 'Resumen operativo del edificio y pendientes por atender.';
      const reembolsos = compras.filter((c) => c.tipo === 'Reembolso conserje' && c.estado === 'Por pagar').length;
      const repPend = solicitudesReposicionVisibles().filter((s) => s.estado === 'Pendiente').length;
      const monedasPend = (state.data.monedas_lavanderia || []).filter((m) => !m.liquidado).reduce((a, m) => a + Number(m.cantidad || 0), 0);
      const gastosPend = (state.data.gastos || []).filter((g) => g.estado === 'Pendiente');
      const incAbiertas = inc.filter((i) => i.estado !== 'Resuelto').length;
      vitals = [
        { label: 'Paquetes pendientes', value: paq.filter((x) => x.estado === 'Recibido').length, sub: 'En recepción', icon: '📦', tab: 'paquetes', tone: 'blue' },
        { label: 'Personas dentro', value: vis.filter((x) => x.estado === 'En edificio').length, sub: 'Visitas en el edificio', icon: '🛂', tab: 'visitas', tone: 'cyan' },
        { label: 'Reservas pendientes', value: res.filter((x) => x.estado === 'Pendiente').length, sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas', tone: 'amber' },
        { label: 'Incidencias abiertas', value: incAbiertas, sub: 'Pendientes o en revisión', icon: '⚠️', tab: 'incidencias', tone: 'red' },
        { label: 'Daños por revisar', value: danos.filter((d) => d.estado === 'Reportado').length, sub: 'Reportados por conserjería', icon: '💡', tab: 'danos', tone: 'amber' },
        { label: 'Reembolsos por pagar', value: reembolsos, sub: 'Compras de conserjería', icon: '🛒', tab: 'compras', tone: 'violet' },
        { label: 'Reposición pendiente', value: repPend, sub: 'Solicitudes del inventario', icon: '📥', tab: 'reposicion', tone: 'blue' },
        { label: 'Monedas por liquidar', value: monedasPend, sub: 'Lavandería pendiente', icon: '🪙', tab: 'medidores', tone: 'cyan' },
        { label: 'Extintores', value: ext ? fmtD(ext.proxima_recarga) : 'Sin alerta', sub: ext ? (ext.dias < 0 ? 'Recarga vencida' : `Vence en ${ext.dias} día(s)`) : 'Próximas recargas al día', icon: '🧯', tab: 'mantenimientos_tecnicos', tone: ext ? 'red' : 'green' },
        { label: 'Gastos por cobrar', value: money(gastosPend.reduce((a, g) => a + Number(g.monto || 0), 0)), sub: `${gastosPend.length} pendiente(s)`, icon: '💵', tab: 'gastos', tone: 'green' }
      ];
      actions = [
        { label: 'Aprobar reservas', sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas' },
        { label: 'Publicar anuncio', sub: 'Comunicados del edificio', icon: '📣', tab: 'anuncios' },
        { label: 'Registrar gasto', sub: 'Cuotas y consumos', icon: '💵', tab: 'gastos' },
        { label: 'Ver bitácora', sub: 'Historial de actividad', icon: '🧾', tab: 'bitacora' }
      ];
    } else if (esConserje()) {
      heroSub = 'Recepción, accesos y tareas de conserjería del día.';
      const turnosCurso = (state.data.checklist_registros || []).filter((r) => r.estado === 'En curso').length;
      const alarmas = (priv.alarmas || []).filter((a) => a.activa);
      const proxAlarma = alarmas.filter((a) => a.disparaEl >= `${todayISO()} ${nowHM()}`).sort((a, b) => a.disparaEl.localeCompare(b.disparaEl))[0];
      const rutinasAct = (priv.tareas || []).filter((t) => t.enCurso).length;
      const repPend = solicitudesReposicionVisibles().filter((s) => s.estado === 'Pendiente').length;
      vitals = [
        { label: 'Paquetes por entregar', value: paq.filter((x) => x.estado === 'Recibido').length, sub: 'Pendientes de entrega', icon: '📦', tab: 'paquetes', tone: 'blue' },
        { label: 'Visitas dentro', value: vis.filter((x) => x.estado === 'En edificio').length, sub: 'Personas en el edificio', icon: '🛂', tab: 'visitas', tone: 'cyan' },
        { label: 'Checklist en curso', value: turnosCurso, sub: turnosCurso ? 'Turno(s) sin finalizar' : 'Sin turnos abiertos', icon: '✅', tab: 'checklist', tone: turnosCurso ? 'amber' : 'green' },
        { label: 'Medidores del mes', value: meds.filter((m) => m.periodo === currentMonth()).length, sub: currentMonth(), icon: '💧', tab: 'medidores', tone: 'blue' },
        { label: 'Monedas pendientes', value: monedas.filter((m) => !m.liquidado).reduce((a, m) => a + Number(m.cantidad || 0), 0), sub: 'Lavandería sin liquidar', icon: '🪙', tab: 'medidores', tone: 'cyan' },
        { label: 'Próxima alarma', value: proxAlarma ? fmtT(proxAlarma.disparaEl.slice(11)) : 'Sin alarmas', sub: proxAlarma ? proxAlarma.titulo : 'Llave de paso / cisterna', icon: '🔔', tab: 'mantenimientos', tone: proxAlarma ? 'amber' : 'slate' },
        { label: 'Rutinas activas', value: `${rutinasAct}/${(priv.tareas || []).length}`, sub: rutinasAct ? 'Cronómetro en marcha' : 'Mis rutinas', icon: '⏱️', tab: 'rutinas', tone: rutinasAct ? 'green' : 'slate' },
        { label: 'Inventario por pedir', value: (state.data.inventario || []).filter((i) => i.estado_reposicion === 'Por pedir').length, sub: `${repPend} reposición(es) pendiente(s)`, icon: '🧰', tab: 'inventario', tone: 'amber' },
        { label: 'Mant. técnicos del mes', value: (state.data.mantenimientos_detalle || []).filter((m) => String(m.fecha || '').startsWith(currentMonth())).length, sub: 'Visitas registradas', icon: '🛠️', tab: 'mantenimientos_tecnicos', tone: 'violet' },
        { label: 'Daños reportados', value: danos.filter((d) => d.estado === 'Reportado').length, sub: 'Pendientes de reparación', icon: '💡', tab: 'danos', tone: 'amber' }
      ];
      actions = [
        { label: 'Registrar paquete', sub: 'Con foto y condición', icon: '📦', tab: 'paquetes' },
        { label: 'Registrar visita', sub: 'Ingreso directo o pase', icon: '🛂', tab: 'visitas' },
        { label: 'Checklist diario', sub: 'Turnos y plantilla', icon: '✅', tab: 'checklist' },
        { label: 'Inventario', sub: 'Stock y reposición', icon: '🧰', tab: 'inventario' }
      ];
    } else if (role() === ROLES.PROPIETARIO) {
      heroSub = 'Tu departamento, paquetes, visitas y reservas en un vistazo.';
      const myPaq = paq.filter((x) => x.depto === myDepto());
      const myVis = vis.filter((v) => v.depto === myDepto());
      const agua = meds.filter((m) => m.tipo === 'Agua departamento' && m.depto === myDepto());
      const ultPer = agua.map((m) => m.periodo).sort().pop();
      const consumo = agua.filter((m) => m.periodo === ultPer).reduce((a, m) => a + (Number(m.lectura_actual) - Number(m.lectura_anterior ?? m.lectura_actual)), 0);
      const inqVig = inquilinoVigenteDe(myDepto());
      const cuotas = gastosVisibles().filter((g) => g.estado === 'Pendiente');
      vitals = [
        { label: 'Paquetes por recoger', value: myPaq.filter((x) => x.estado === 'Recibido').length, sub: 'En recepción', icon: '📦', tab: 'paquetes', tone: 'blue' },
        { label: 'Visitas programadas', value: myVis.filter((x) => x.estado === 'Programado').length, sub: 'Con pase rápido', icon: '🛂', tab: 'visitas', tone: 'cyan' },
        { label: 'Consumo de agua', value: ultPer ? `${consumo.toFixed(1)} m³` : '—', sub: ultPer ? `Periodo ${ultPer}` : 'Sin lecturas registradas', icon: '💧', tab: 'medidores', tone: 'blue' },
        { label: 'Inquilino', value: inqVig ? inqVig.nombre.split(/\s+/)[0] : 'Sin inquilino', sub: inqVig ? `Vigente hasta ${fmtD(inqVig.fecha_fin)}` : 'Departamento sin inquilino vigente', icon: '👤', onclick: "document.getElementById('mi-inquilino')?.scrollIntoView({behavior:'smooth'})", tone: inqVig ? 'green' : 'slate' },
        { label: 'Reservas pendientes', value: res.filter((r) => r.depto === myDepto() && r.estado === 'Pendiente').length, sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas', tone: 'amber' },
        { label: 'Cuotas pendientes', value: money(cuotas.reduce((a, g) => a + Number(g.monto || 0), 0)), sub: `${cuotas.length} pendiente(s)`, icon: '💵', tab: 'gastos', tone: cuotas.length ? 'red' : 'green' }
      ];
      actions = [
        { label: 'Pre-registrar visita', sub: 'Genera pase de 4 dígitos', icon: '🛂', tab: 'visitas' },
        { label: 'Reservar parrilla', sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas' },
        { label: 'Reportar incidencia', sub: 'Con foto opcional', icon: '⚠️', tab: 'incidencias' },
        { label: 'Directorio', sub: 'Locales y servicios', icon: '🏪', tab: 'directorio' }
      ];
    } else {
      heroSub = 'Tu estadía en La Mar 2020: paquetes, visitas y novedades.';
      const myPaq = paq.filter((x) => x.depto === myDepto()); const myVis = vis.filter((v) => v.depto === myDepto());
      vitals = [
        { label: 'Paquetes por recoger', value: myPaq.filter((x) => x.estado === 'Recibido').length, sub: 'En recepción', icon: '📦', tab: 'paquetes', tone: 'blue' },
        { label: 'Visitas programadas', value: myVis.filter((x) => x.estado === 'Programado').length, sub: 'Con pase rápido', icon: '🛂', tab: 'visitas', tone: 'cyan' },
        { label: 'Incidencias abiertas', value: inc.filter((i) => i.estado !== 'Resuelto').length, sub: 'Reportadas por ti o tu depto.', icon: '⚠️', tab: 'incidencias', tone: inc.filter((i) => i.estado !== 'Resuelto').length ? 'amber' : 'green' },
        { label: 'Reservas pendientes', value: res.filter((r) => r.depto === myDepto() && r.estado === 'Pendiente').length, sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas', tone: 'amber' }
      ];
      actions = [
        { label: 'Pre-registrar visita', sub: 'Genera pase de 4 dígitos', icon: '🛂', tab: 'visitas' },
        { label: 'Reservar parrilla', sub: 'Parrilla / Azotea', icon: '🔥', tab: 'reservas' },
        { label: 'Reportar incidencia', sub: 'Con foto opcional', icon: '⚠️', tab: 'incidencias' },
        { label: 'Directorio', sub: 'Locales y servicios', icon: '🏪', tab: 'directorio' }
      ];
    }
    const anuncios = byIdDesc(state.data.anuncios).slice(0, 3);
    const miInquilino = role() === ROLES.PROPIETARIO ? (() => {
      const list = byIdDesc(state.data.inquilinos).filter((i) => i.depto === myDepto());
      return `<div id="mi-inquilino" class="card p-4 sm:p-5 mt-5 scroll-mt-24">
        <div class="flex items-start justify-between gap-3 mb-3"><div><h2 class="font-extrabold text-principal flex items-center gap-2">👤 Mi Inquilino</h2><p class="text-xs text-secundario mt-0.5">Accesos temporales del Depto. ${esc(myDepto())}</p></div><button type="button" class="btn-soft" onclick="App.openInquilinoModal('${esc(myDepto())}')">＋ Crear inquilino</button></div>
        ${list.length ? `<div class="space-y-2.5">${list.map((i) => { const st = estadoInquilino(i); return `<div class="rounded-2xl border border-borde p-3.5 flex flex-col sm:flex-row sm:items-center gap-3"><div class="flex-1 min-w-0"><div class="flex items-center gap-2 flex-wrap"><span class="font-bold text-principal text-sm">${esc(i.nombre)}</span>${pill(st)}</div><div class="text-xs text-secundario mt-1 break-all">${esc(i.email)}${i.telefono ? ' · ' + esc(i.telefono) : ''}</div><div class="text-[11px] text-secundario mt-0.5">📅 ${fmtD(i.fecha_inicio)} → ${fmtD(i.fecha_fin)}${i.recomendaciones ? ` · ${esc(i.recomendaciones)}` : ''}</div></div>${i.activo ? `<button type="button" class="btn-danger self-start sm:self-center" onclick="App.desactivarInquilino(${Number(i.id)})">Desactivar</button>` : ''}</div>`; }).join('')}</div>` : `<div class="rounded-2xl bg-slate-50 p-4 text-center text-sm text-secundario">No hay inquilinos registrados para tu departamento.</div>`}
      </div>`;
    })() : '';
    return `<div class="space-y-5">
      <section class="hero-marino rounded-[28px] p-5 sm:p-7 text-white relative overflow-hidden shadow-card">
        <div class="absolute -right-10 -top-16 w-56 h-56 rounded-full bg-cyan-400/20 blur-2xl"></div>
        <div class="absolute right-24 -bottom-20 w-48 h-48 rounded-full bg-indigo-400/20 blur-2xl"></div>
        <div class="relative flex items-start justify-between gap-4">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2 mb-3">
              <span class="pill bg-white/15 text-cyan-100 border border-white/10">● En línea</span>
              <span class="pill bg-white/10 text-white border border-white/10">La Mar 2020</span>
              ${myDepto() ? `<span class="pill bg-cyan-300/20 text-cyan-100 border border-cyan-200/20">Depto. ${esc(myDepto())}</span>` : ''}
            </div>
            <div class="text-xs sm:text-sm text-cyan-100/85 font-semibold capitalize">${esc(fecha)}</div>
            <h1 class="text-2xl sm:text-4xl font-black tracking-tight mt-1 leading-tight">${esc(saludo)}, ${esc(first)}</h1>
            <p class="text-xs sm:text-sm text-slate-200/85 mt-2 max-w-xl leading-relaxed">${esc(heroSub)}</p>
            <div class="flex items-center gap-2 mt-4 text-[11px] font-bold text-cyan-100/90"><span class="px-2.5 py-1 rounded-full bg-white/10 border border-white/10">${esc(ROLE_LABEL[role()] || role())}</span><span class="truncate">${esc(p.email || '')}</span></div>
          </div>
          <button type="button" onclick="App.go('perfil')" class="shrink-0 active:scale-95 transition" title="Mi Perfil">
            ${avatarHtml('w-16 h-16 sm:w-20 sm:h-20 rounded-3xl text-2xl', 'ring-4 ring-white/20 shadow-xl')}
          </button>
        </div>
      </section>
      <section><div class="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-3">${vitals.map(vitalCard).join('')}</div></section>
      <section>
        ${sectionTitle('Accesos rápidos', 'Ve directo a lo que necesitas')}
        <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">${actions.map((a) => `<button type="button" onclick="App.go('${a.tab}')" class="card p-4 text-left flex items-center gap-3 hover:-translate-y-0.5 transition active:scale-[.98]"><span class="w-11 h-11 rounded-2xl bg-azulSuave grid place-items-center text-xl shrink-0">${a.icon}</span><span class="min-w-0"><span class="block text-[13px] font-extrabold text-principal leading-tight">${esc(a.label)}</span><span class="block text-[11px] text-secundario truncate mt-0.5">${esc(a.sub)}</span></span></button>`).join('')}</div>
      </section>
      ${miInquilino}
      <section>
        ${sectionTitle('Últimos anuncios', 'Comunicados recientes de administración', `<button type="button" class="text-xs font-extrabold text-primario" onclick="App.go('anuncios')">Ver todos →</button>`)}
        ${anuncios.length ? `<div class="grid md:grid-cols-3 gap-3">${anuncios.map((a) => `<button type="button" onclick="App.go('anuncios')" class="card p-4 text-left hover:-translate-y-0.5 transition"><div class="flex items-center justify-between gap-2 mb-1.5"><span class="w-8 h-8 rounded-xl bg-azulSuave grid place-items-center">📣</span><span class="text-[10px] text-secundario font-semibold">${esc(fmtDT(a.fecha))}</span></div><div class="font-extrabold text-principal text-sm leading-snug line-clamp-2">${esc(a.titulo)}</div><div class="text-xs text-secundario mt-1 line-clamp-3 leading-relaxed">${esc(a.texto)}</div></button>`).join('')}</div>` : `<div class="card p-6 text-center text-sm text-secundario">Aún no hay anuncios publicados.</div>`}
      </section>
    </div>`;
  }
  function deptoBadge(depto) { return `<span class="pill bg-slate-100 text-slate-700">Depto. ${esc(depto || '—')}</span>`; }
  async function desactivarInquilino(id) {
    const inq = (state.data.inquilinos || []).find((i) => Number(i.id) === Number(id)); if (!inq) return;
    confirmModal('Desactivar inquilino', `Se desactivará el acceso de ${inq.nombre} (Depto. ${inq.depto}) y se cerrará su perfil. ¿Continuar?`, async () => {
      const { error } = await sb.rpc('desactivar_inquilino', { p_id: Number(id) }); if (error) throw error;
      await logEvent('Inquilino', `Desactivó el acceso del inquilino ${inq.nombre} (Depto. ${inq.depto})`);
      toast('Acceso del inquilino desactivado'); await loadAll(); renderPage();
    }, 'Desactivar');
  }
  function openInquilinoModal(deptoPreset) {
    const depto = deptoPreset || myDepto();
    const deptoField = esPropietarioOrSelf() ? `<div class="rounded-xl bg-azulSuave px-3.5 py-2.5 text-sm font-bold text-primarioOscuro">Depto. ${esc(depto)}</div>` : sel('depto', 'Departamento', deptoOptions(), depto);
    openModal({
      title: 'Crear inquilino temporal', size: 'lg', submitText: 'Crear acceso',
      html: `${deptoField}${inp('nombre', 'Nombre completo', { placeholder: 'Nombres y apellidos' })}${inp('email', 'Correo electrónico', { type: 'email', placeholder: 'inquilino@ejemplo.com' })}${inp('password', 'Contraseña temporal', { value: 'inquilino123', hint: 'Mínimo 6 caracteres. Compártela con el inquilino.' })}<div class="grid grid-cols-2 gap-3">${inp('telefono', 'Teléfono', { placeholder: '999 999 999' })}${inp('whatsapp', 'WhatsApp', { placeholder: '999 999 999' })}</div><div class="grid grid-cols-2 gap-3">${inp('fecha_inicio', 'Inicio', { type: 'date', value: todayISO() })}${inp('fecha_fin', 'Fin', { type: 'date', value: datePlus(30) })}</div>${ta('recomendaciones', 'Recomendaciones', { placeholder: 'Indicaciones para conserjería (opcional)' })}`,
      onSubmit: async (fd) => {
        const d = esPropietarioOrSelf() ? depto : formVal(fd, 'depto') || depto;
        const nombre = formVal(fd, 'nombre'), email = formVal(fd, 'email').toLowerCase(), pass = String(fd.get('password') || 'inquilino123');
        const fi = formVal(fd, 'fecha_inicio'), ff = formVal(fd, 'fecha_fin');
        if (!d) throw new Error('Selecciona un departamento.');
        if (!nombre) throw new Error('Ingresa el nombre completo.');
        if (!email.includes('@')) throw new Error('Ingresa un correo válido.');
        if (pass.length < 6) throw new Error('La contraseña debe tener al menos 6 caracteres.');
        if (!fi || !ff) throw new Error('Indica las fechas de inicio y fin.');
        if (ff < fi) throw new Error('La fecha de fin no puede ser anterior al inicio.');
        const { error } = await sb.rpc('crear_inquilino_temporal', { p_depto: d, p_nombre: nombre, p_email: email, p_password: pass, p_telefono: formVal(fd, 'telefono'), p_whatsapp: formVal(fd, 'whatsapp'), p_fecha_inicio: fi, p_fecha_fin: ff, p_recomendaciones: formVal(fd, 'recomendaciones') });
        if (error) throw error;
        await logEvent('Inquilino', `Registró inquilino temporal en Depto. ${d}: ${nombre} (${fi} → ${ff})`);
        toast('Inquilino temporal creado. Ya puede iniciar sesión con su correo y contraseña.'); await loadAll(); renderPage();
      }
    });
  }
  function esPropietarioOrSelf() { return role() === ROLES.PROPIETARIO || role() === ROLES.INQUILINO; }
  function pageMas() {
    const groups = NAV.map((g) => {
      const items = g.items.filter((it) => it.roles.includes(role())); if (!items.length) return '';
      return `<section class="card p-4 sm:p-5"><h2 class="text-sm font-extrabold text-principal mb-3 flex items-center gap-2">${esc(g.group)}</h2><div class="grid grid-cols-2 sm:grid-cols-3 gap-2.5">${items.map((it) => `<button type="button" data-hub="${it.id}" onclick="App.go('${it.id}')" class="rounded-2xl border border-borde bg-slate-50/70 p-3 text-left flex items-center gap-3 hover:bg-azulSuave transition"><span class="w-10 h-10 rounded-xl bg-white grid place-items-center text-xl shadow-soft shrink-0">${ICONO[it.id] || '•'}</span><span class="min-w-0"><span class="block text-[12px] font-extrabold text-principal leading-tight">${esc(it.label)}</span></span></button>`).join('')}</div></section>`;
    }).join('');
    return `<div class="space-y-4">
      <section class="hero-marino rounded-[28px] p-5 sm:p-6 text-white relative overflow-hidden"><div class="absolute -right-8 -top-12 w-44 h-44 rounded-full bg-cyan-400/20 blur-2xl"></div><div class="relative flex items-center gap-4"><button type="button" onclick="App.go('perfil')" class="shrink-0 active:scale-95 transition" title="Mi Perfil">${avatarHtml('w-14 h-14 rounded-2xl text-2xl', 'bg-white/15 border border-white/20')}</button><div class="min-w-0"><div class="font-extrabold text-lg truncate">${esc(state.perfil?.nombre || '')}</div><div class="text-xs text-cyan-100/85 font-semibold truncate">${esc(ROLE_LABEL[role()] || '')}${myDepto() ? ` · Depto. ${esc(myDepto())}` : ''} · ${esc(state.perfil?.email || '')}</div></div></div><div class="relative flex flex-wrap gap-2 mt-4"><button type="button" class="glass rounded-xl px-3.5 py-2 text-xs font-bold" onclick="App.go('perfil')">👤 Mi Perfil</button><button type="button" class="glass rounded-xl px-3.5 py-2 text-xs font-bold" onclick="App.refreshData()">↻ Actualizar datos</button><button type="button" class="rounded-xl px-3.5 py-2 text-xs font-bold bg-rose-500/25 text-rose-100 border border-rose-300/20" onclick="App.askLogout()">Cerrar sesión</button></div></section>
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold">✨ <b>Gestión y más</b> · Todos los módulos disponibles para tu rol. En la app instalada en iPhone también puedes usar esta pantalla como menú principal.</div>
      ${groups}
      <p class="text-center text-[11px] text-secundario pt-1">La Mar 2020 · Punta Hermosa · Datos protegidos con Supabase</p>
    </div>`;
  }

  /* ============================ MI PERFIL ============================ */
  function pagePerfil() {
    const p = state.perfil || {};
    const rolLabel = ROLE_LABEL[p.rol] || p.rol || '';
    return `<div class="space-y-5">
      <section class="hero-marino rounded-[28px] p-5 sm:p-7 text-white relative overflow-hidden shadow-card">
        <div class="absolute -right-10 -top-16 w-56 h-56 rounded-full bg-cyan-400/20 blur-2xl"></div>
        <div class="absolute right-24 -bottom-20 w-48 h-48 rounded-full bg-indigo-400/20 blur-2xl"></div>
        <div class="relative flex flex-col sm:flex-row sm:items-center gap-5">
          <div class="relative shrink-0 self-start">
            ${avatarHtml('w-24 h-24 rounded-3xl text-3xl', 'ring-4 ring-white/20 shadow-xl')}
            <button type="button" onclick="document.getElementById('perfil-foto-input')?.click()" class="absolute -bottom-2 -right-2 w-9 h-9 rounded-full bg-white text-primario shadow-lg grid place-items-center text-base" title="Cambiar foto">📷</button>
          </div>
          <div class="min-w-0 flex-1">
            <div class="text-[11px] font-extrabold uppercase tracking-[0.16em] text-cyan-200/80">Mi cuenta</div>
            <h2 class="text-xl sm:text-2xl font-black truncate mt-0.5">${esc(p.nombre || '')}</h2>
            <p class="text-xs sm:text-sm text-cyan-100/85 font-semibold mt-1 break-all">${esc(rolLabel)}${p.depto ? ` · Depto. ${esc(p.depto)}` : ''} · ${esc(p.email || '')}</p>
            <div class="flex flex-wrap gap-2 mt-4">
              <button type="button" class="glass rounded-xl px-3.5 py-2 text-xs font-bold" onclick="document.getElementById('perfil-foto-input')?.click()">📷 Cambiar foto</button>
            </div>
            <input id="perfil-foto-input" type="file" accept="image/*" class="hidden" onchange="App.subirFotoPerfil(this)">
            <p class="text-[11px] text-cyan-100/70 mt-2">La foto se recorta en cuadrado y se guarda de forma privada en tu perfil.</p>
          </div>
        </div>
      </section>

      <div class="grid lg:grid-cols-2 gap-4">
        <form id="perfil-form" class="card p-5 space-y-4" onsubmit="event.preventDefault(); App.guardarPerfil(this)">
          <div>
            <h3 class="text-base font-extrabold text-principal flex items-center gap-2">📝 Datos personales</h3>
            <p class="text-xs text-secundario mt-0.5">Actualiza tu nombre y tu número de contacto.</p>
          </div>
          ${inp('nombre', 'Nombre completo', { value: p.nombre || '', placeholder: 'Nombres y apellidos', attrs: 'autocomplete="name" required' })}
          ${inp('telefono', 'Teléfono / WhatsApp', { value: p.telefono || '', placeholder: 'Ej. 999 999 999', attrs: 'autocomplete="tel" inputmode="tel"' })}
          <div class="grid sm:grid-cols-2 gap-3">
            ${inp('email', 'Correo electrónico', { value: p.email || '', attrs: 'readonly' })}
            ${inp('depto', 'Departamento', { value: p.depto || 'Sin departamento', attrs: 'readonly' })}
          </div>
          <p class="text-[11px] text-secundario leading-relaxed">Tu correo, rol y departamento los gestiona administración. Si necesitas corregirlos, contacta a conserjería.</p>
          <div class="flex justify-end pt-1"><button type="submit" class="btn-primary px-5 py-2.5">Guardar cambios</button></div>
        </form>

        <div class="card p-5 space-y-4">
          <div>
            <h3 class="text-base font-extrabold text-principal flex items-center gap-2">🔒 Seguridad</h3>
            <p class="text-xs text-secundario mt-0.5">Protege tu acceso a la comunidad.</p>
          </div>
          <div class="rounded-2xl bg-slate-50 border border-borde p-4 flex items-center gap-3">
            <span class="w-10 h-10 rounded-xl bg-azulSuave grid place-items-center text-lg shrink-0">🔑</span>
            <div class="flex-1 min-w-0">
              <div class="text-sm font-extrabold text-principal">Contraseña</div>
              <div class="text-xs text-secundario mt-0.5">Cambia tu contraseña cuando lo necesites. Mínimo 6 caracteres.</div>
            </div>
          </div>
          <button type="button" class="btn-soft w-full py-2.5" onclick="App.openPasswordModal()">Cambiar contraseña</button>
          <div class="rounded-2xl bg-slate-50 border border-borde p-4 text-xs text-secundario leading-relaxed">
            <div class="font-extrabold text-principal text-sm mb-1">Resumen de tu cuenta</div>
            <div><b class="text-principal">Rol:</b> ${esc(rolLabel)}</div>
            ${p.depto ? `<div><b class="text-principal">Departamento:</b> ${esc(p.depto)}</div>` : ''}
            <div><b class="text-principal">Correo:</b> <span class="break-all">${esc(p.email || '')}</span></div>
            <div><b class="text-principal">Teléfono:</b> ${esc(p.telefono || 'No registrado')}</div>
          </div>
        </div>
      </div>
    </div>`;
  }
  function comprimirImagenPerfil(file, max = 512, quality = 0.85) {
    return new Promise((resolve, reject) => {
      if (!file || !String(file.type || '').startsWith('image/')) return reject(new Error('Selecciona una imagen válida.'));
      const url = URL.createObjectURL(file);
      const img = new Image();
      img.onload = () => {
        try {
          const w = img.naturalWidth || img.width, h = img.naturalHeight || img.height;
          if (!w || !h) throw new Error('No se pudo leer la imagen.');
          const lado = Math.min(w, h);
          const sx = (w - lado) / 2, sy = (h - lado) / 2;
          const out = Math.min(max, lado);
          const canvas = document.createElement('canvas');
          canvas.width = out; canvas.height = out;
          const ctx = canvas.getContext('2d');
          ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, out, out);
          ctx.drawImage(img, sx, sy, lado, lado, 0, 0, out, out);
          URL.revokeObjectURL(url);
          canvas.toBlob((blob) => blob ? resolve(blob) : reject(new Error('No se pudo procesar la imagen.')), 'image/jpeg', quality);
        } catch (e) { URL.revokeObjectURL(url); reject(e); }
      };
      img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('No se pudo leer la imagen.')); };
      img.src = url;
    });
  }
  async function subirFotoPerfil(input) {
    const file = input?.files?.[0];
    if (!file || !state.perfil) return;
    const path = `perfiles/${uid()}.jpg`;
    try {
      toast('Optimizando foto…', 'warn');
      const blob = await comprimirImagenPerfil(file);
      const { error: upErr } = await sb.storage.from(BUCKET).upload(path, blob, { upsert: true, contentType: 'image/jpeg', cacheControl: '3600' });
      if (upErr) throw new Error('No se pudo subir la foto: ' + upErr.message);
      const { error: dbErr } = await sb.from('perfiles').update({ foto_url: path }).eq('id', uid());
      if (dbErr) throw dbErr;
      state.perfil.foto_url = path;
      state.signed.delete(path);
      state.avatarVer = Date.now();
      const row = (state.data.perfiles || []).find((x) => x.id === uid()); if (row) row.foto_url = path;
      await logEvent('Perfil', `${state.perfil.nombre} actualizó su foto de perfil`);
      toast('Foto de perfil actualizada');
      buildShell(); renderPage({ preserve: false });
    } catch (err) {
      console.error(err);
      toast(err?.message || 'No se pudo actualizar la foto de perfil', 'error');
    } finally { if (input) input.value = ''; }
  }
  async function guardarPerfil(form) {
    if (!form || !state.perfil) return;
    const fd = new FormData(form);
    const nombre = formVal(fd, 'nombre');
    const telefono = formVal(fd, 'telefono');
    if (!nombre) { toast('Ingresa tu nombre completo.', 'error'); return; }
    if (telefono && !/^[0-9+\s().-]{6,20}$/.test(telefono)) { toast('Ingresa un teléfono válido (solo números y símbolos permitidos).', 'error'); return; }
    const btn = form.querySelector('button[type="submit"]');
    setBtn(btn, true, 'Guardando…');
    try {
      const { error } = await sb.from('perfiles').update({ nombre, telefono: telefono || null }).eq('id', uid());
      if (error) throw error;
      state.perfil.nombre = nombre;
      state.perfil.telefono = telefono;
      const row = (state.data.perfiles || []).find((x) => x.id === uid()); if (row) { row.nombre = nombre; row.telefono = telefono || null; }
      await logEvent('Perfil', `${nombre} actualizó sus datos personales`);
      toast('Datos actualizados');
      buildShell(); renderPage({ preserve: false });
    } catch (err) {
      console.error(err);
      toast(err?.message || 'No se pudieron guardar los cambios', 'error');
      if (btn && document.body.contains(btn)) setBtn(btn, false, 'Guardar cambios');
    }
  }
  function openPasswordModal() {
    if (!state.perfil) return;
    openModal({
      title: 'Cambiar contraseña', size: 'sm', submitText: 'Actualizar contraseña',
      html: `<p class="text-sm text-secundario">Ingresa tu nueva contraseña (mínimo 6 caracteres).</p>${inp('p1', 'Nueva contraseña', { type: 'password', attrs: 'autocomplete="new-password"' })}${inp('p2', 'Repetir contraseña', { type: 'password', attrs: 'autocomplete="new-password"' })}`,
      onSubmit: async (fd) => {
        const p1 = String(fd.get('p1') || ''), p2 = String(fd.get('p2') || '');
        if (p1.length < 6) throw new Error('La contraseña debe tener al menos 6 caracteres.');
        if (p1 !== p2) throw new Error('Las contraseñas no coinciden.');
        const { error } = await sb.auth.updateUser({ password: p1 });
        if (error) throw error;
        await logEvent('Perfil', `${state.perfil?.nombre || 'Usuario'} cambió su contraseña`);
        toast('Contraseña actualizada');
      }
    });
  }

  /* ============================ UI FILTER HELPERS ============================ */
  function setFilter(key, val) { state.ui[key] = val; renderPage(); }
  function filterBar(inner) { return `<div class="card p-3 mb-4 flex flex-col sm:flex-row sm:items-center gap-3">${inner}</div>`; }
  function searchInput(id, key, placeholder) { return `<div class="relative flex-1 min-w-[160px]"><span class="absolute left-3 top-1/2 -translate-y-1/2 text-secundario text-sm">🔎</span><input id="${id}" class="form-input pl-9" value="${esc(state.ui[key] || '')}" placeholder="${esc(placeholder)}" oninput="App.setFilter('${key}', this.value)"></div>`; }
  function pageHeadActions(actions) { return `<div class="flex flex-wrap gap-2 mb-4">${actions}</div>`; }

  /* ============================ PAQUETES ============================ */
  function pagePaquetes() {
    const f = state.ui.paqFilter || 'Todos', q = String(state.ui.paqQ || '').toLowerCase();
    const all = paquetesVisibles();
    const list = all.filter((p) => (f === 'Todos' || p.estado === f) && (!q || [p.depto, p.destinatario, p.remitente, p.descripcion, p.tipo].join(' ').toLowerCase().includes(q)));
    const counts = { Todos: all.length, Recibido: all.filter((p) => p.estado === 'Recibido').length, Entregado: all.filter((p) => p.estado === 'Entregado').length };
    const canGestionar = esConserje(), canConfirmar = esResidente(), canAutorizar = role() === ROLES.PROPIETARIO;
    return `<div class="space-y-4">
      ${canGestionar ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openPaqueteModal()">＋ Registrar paquete</button>`]) : ''}
      ${filterBar(`<div class="flex-1">${chips([['Todos', `Todos (${counts.Todos})`], ['Recibido', `Recibidos (${counts.Recibido})`], ['Entregado', `Entregados (${counts.Entregado})`]], f, 'App.setPaqFilter')}</div>${searchInput('paq-q', 'paqQ', 'Buscar depto, destinatario, remitente…')}`)}
      <p class="text-xs text-secundario px-1">${all.length} registro(s) visible(s) para tu rol.${canGestionar ? ' Registra con foto y condición; el residente confirma la recepción.' : ''}</p>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((p) => {
        const wa = deptoContacto(p.depto); const pere = p.condicion === 'PERECIBLE';
        return `<article class="card p-4 flex flex-col gap-3">
          <div class="flex items-start justify-between gap-2">
            <div class="min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(p.estado)}${pill(p.tipo, 'blue')}${pere ? pill('Perecible', 'red') : pill('No perecible', 'slate')}</div><div class="mt-2 flex items-center gap-2 flex-wrap"><span class="text-lg font-black text-principal">Depto. ${esc(p.depto)}</span>${p.destinatario ? `<span class="text-xs text-secundario font-semibold">para ${esc(p.destinatario)}</span>` : ''}</div></div>
            <div class="text-right text-[11px] text-secundario shrink-0"><div>${esc(fmtD(p.fecha))}</div><div>${esc(fmtT(p.fecha))}</div></div>
          </div>
          <div class="text-sm text-principal"><span class="font-bold">${esc(p.remitente || 'Remitente no indicado')}</span>${p.descripcion ? `<div class="text-xs text-secundario mt-1 leading-relaxed">${esc(p.descripcion)}</div>` : ''}</div>
          ${p.foto_storage_path ? `<div class="rounded-2xl overflow-hidden">${photoHtml(p.foto_storage_path, 'w-full h-36 object-cover')}</div>` : ''}
          <div class="text-[11px] text-secundario space-y-1 leading-relaxed">
            <div>Registró: <b>${esc(p.registrado_por_nombre || '—')}</b></div>
            ${p.confirmado_por_residente ? `<div class="text-exito font-semibold">✓ Recepción confirmada${p.confirmado_por_nombre ? ' por ' + esc(p.confirmado_por_nombre) : ''}${p.fecha_confirmacion ? ' · ' + esc(fmtDT(p.fecha_confirmacion)) : ''}</div>` : ''}
            ${p.autorizado_recojo_por ? `<div class="text-primarioOscuro font-semibold">👤 Autorizado para recoger: ${esc(p.autorizado_recojo_por)}</div>` : ''}
            ${p.persona_recoge ? `<div>Recogió: <b>${esc(p.persona_recoge)}</b></div>` : ''}
            ${p.entregado_el ? `<div>Entregado: ${esc(fmtDT(p.entregado_el))}</div>` : ''}
          </div>
          <div class="flex flex-wrap gap-2 mt-auto pt-1">
            ${canGestionar && p.estado !== 'Entregado' ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.entregarPaquete(${Number(p.id)})">Marcar entregado</button>` : ''}
            ${canConfirmar && !p.confirmado_por_residente ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.confirmarPaquete(${Number(p.id)})">✓ Confirmar recepción</button>` : ''}
            ${canAutorizar && p.estado !== 'Entregado' ? `<button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs" onclick="App.autorizarRecojo(${Number(p.id)})">Autorizar recojo</button>` : ''}
            ${(canGestionar || canConfirmar) ? `<button type="button" class="btn-wa !py-2 !px-3.5 !text-xs" onclick="App.waPaquete(${Number(p.id)})">💬 WhatsApp${wa ? '' : ' (sin número)'}</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('📦', 'No hay paquetes para mostrar', canGestionar ? 'Registra el primer paquete o correspondencia del día.' : 'Cuando recepción registre un paquete para tu departamento aparecerá aquí.')}
    </div>`;
  }
  function setPaqFilter(v) { state.ui.paqFilter = v; renderPage(); }
  function onDeptoDestChange(form, depto, dlId, inputName) {
    const dl = document.getElementById(dlId); if (dl) dl.innerHTML = destinatariosDe(depto).map((n) => `<option value="${esc(n)}"></option>`).join('');
  }
  function openPaqueteModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Registrar paquete o correspondencia', size: 'lg', submitText: 'Registrar paquete',
      html: `${sel('depto', 'Departamento', deptoOptions(), '', { attrs: 'onchange="App.paqDeptoChange(this.value)"' })}${sel('tipo', 'Tipo', TIPOS_PAQUETE, 'Paquete')}${sel('condicion', 'Condición', CONDICIONES, 'NO_PERECIBLE')}${inp('destinatario', 'Destinatario', { placeholder: 'Nombre de quien recibe', attrs: 'list="dl-dest-paq" autocomplete="off"' })}<datalist id="dl-dest-paq"></datalist>${inp('remitente', 'Remitente / empresa', { placeholder: 'Ej. Olva Courier, Rappi, familiar' })}${ta('descripcion', 'Descripción', { placeholder: 'Detalle o número de guía (opcional)' })}${fileInp('foto', 'Foto del paquete (opcional)', { hint: 'Se guarda en el almacenamiento privado del edificio.' })}`,
      onMount: (form) => { const d = form.elements.depto?.value; if (d) onDeptoDestChange(form, d, 'dl-dest-paq', 'destinatario'); },
      onSubmit: async (fd, form) => {
        const depto = formVal(fd, 'depto'), tipo = formVal(fd, 'tipo'), condicion = formVal(fd, 'condicion'), destinatario = formVal(fd, 'destinatario'), remitente = formVal(fd, 'remitente');
        if (!depto) throw new Error('Selecciona un departamento.');
        if (!destinatario) throw new Error('Ingresa el destinatario.');
        if (!remitente) throw new Error('Ingresa el remitente.');
        const foto = fd.get('foto'); const path = foto && foto.size ? await uploadFile(foto, 'paquetes') : null;
        const { error } = await sb.from('paquetes').insert({ depto, remitente, descripcion: formVal(fd, 'descripcion'), tipo, destinatario, registrado_por: uid(), registrado_por_nombre: state.perfil.nombre, foto_storage_path: path, condicion, estado: 'Recibido' });
        if (error) throw error;
        await logEvent('Paquete', `Registró ${tipo.toLowerCase()} (${condicion}) para Depto. ${depto} (${remitente}) · destinatario: ${destinatario}`);
        toast('Paquete registrado'); await loadAll(); renderPage();
      }
    });
  }
  function paqDeptoChange(depto) { const dl = document.getElementById('dl-dest-paq'); if (dl) dl.innerHTML = destinatariosDe(depto).map((n) => `<option value="${esc(n)}"></option>`).join(''); }
  function entregarPaquete(id) {
    const p = (state.data.paquetes || []).find((x) => Number(x.id) === Number(id)); if (!p || !esConserje()) return;
    confirmModal('Entregar paquete', `¿Confirmas la entrega del paquete del Depto. ${p.depto} (${p.remitente})?`, async () => {
      const { error } = await sb.from('paquetes').update({ estado: 'Entregado', entregado_el: nowIso() }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Paquete', `Entregó paquete del Depto. ${p.depto} (${p.remitente})`); toast('Paquete entregado'); await loadAll(); renderPage();
    }, 'Marcar entregado', false);
  }
  function confirmarPaquete(id) {
    const p = (state.data.paquetes || []).find((x) => Number(x.id) === Number(id)); if (!p || !esResidente() || p.depto !== myDepto()) return;
    confirmModal('Confirmar recepción', `¿Confirmas que recibiste el ${String(p.tipo || 'paquete').toLowerCase()} de ${p.remitente}?`, async () => {
      const { error } = await sb.rpc('confirmar_recepcion_paquete', { p_id: Number(id) }); if (error) throw error;
      await logEvent('Paquete', `El residente ${state.perfil.nombre} confirmó recepción del paquete del Depto. ${p.depto}`); toast('Recepción confirmada'); await loadAll(); renderPage();
    }, 'Confirmar', false);
  }
  function autorizarRecojo(id) {
    const p = (state.data.paquetes || []).find((x) => Number(x.id) === Number(id)); if (!p || role() !== ROLES.PROPIETARIO || p.depto !== myDepto()) return;
    if (p.estado === 'Entregado') return toast('Este paquete ya fue entregado.');
    const opts = destinatariosDe(p.depto).map((n) => `<option value="${esc(n)}"></option>`).join('');
    openModal({
      title: 'Autorizar recojo de paquete', size: 'sm', submitText: 'Autorizar',
      html: `<p class="text-sm text-secundario">Indica quién recogerá el paquete del Depto. ${esc(p.depto)}. Puede ser un integrante, el inquilino o un tercero.</p>${fld('Persona que recoge', `<input class="form-input" name="persona" list="dl-aut" placeholder="Nombre completo" autocomplete="off" value="${esc(p.autorizado_recojo_por || '')}"><datalist id="dl-aut">${opts}</datalist>`)}`,
      onSubmit: async (fd) => {
        const persona = formVal(fd, 'persona'); if (!persona) throw new Error('Ingresa el nombre de la persona.');
        const { error } = await sb.rpc('autorizar_recojo_paquete', { p_id: Number(id), p_persona: persona }); if (error) throw error;
        await logEvent('Paquete', `${state.perfil.nombre} autorizó recojo del paquete del Depto. ${p.depto}: ${persona}`); toast('Recojo autorizado'); await loadAll(); renderPage();
      }
    });
  }
  function waPaquete(id) {
    const p = (state.data.paquetes || []).find((x) => Number(x.id) === Number(id)); if (!p) return;
    const num = deptoContacto(p.depto); if (!num) return toast('No hay un número de WhatsApp registrado para el Depto. ' + p.depto, 'error');
    const msg = `Hola, te saluda Conserjería de La Mar 2020. Tienes un ${String(p.tipo || 'paquete').toLowerCase()} de ${p.remitente || 'remitente'} pendiente de recojo en recepción para el Depto. ${p.depto}.${p.condicion === 'PERECIBLE' ? ' ⚠️ Es PERECIBLE, por favor recógelo a la brevedad.' : ''}${p.autorizado_recojo_por ? ` Autorizado para recoger: ${p.autorizado_recojo_por}.` : ''}`;
    window.open(waLink(num, msg), '_blank', 'noopener');
  }

  /* ============================ VISITAS / ACCESOS ============================ */
  function pageVisitas() {
    const f = state.ui.visFilter || 'Todas', q = String(state.ui.visQ || '').toLowerCase();
    const all = visitasVisibles();
    const list = all.filter((v) => (f === 'Todas' || v.estado === f) && (!q || [v.visitante, v.depto, v.motivo, v.autorizado_por, v.codigo_acceso].join(' ').toLowerCase().includes(q)));
    const staff = esStaff();
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openPreregVisitaModal()">＋ Pre-registrar visita / pase</button>`, staff ? `<button type="button" class="btn-ghost" onclick="App.openRegistrarVisitaModal()">Registrar ingreso directo</button>` : ''])}
      ${filterBar(`<div class="flex-1">${chips(['Todas', 'Programado', 'En edificio', 'Retirado'], f, 'App.setVisFilter')}</div>${searchInput('vis-q', 'visQ', 'Buscar visitante, depto, motivo…')}`)}
      <p class="text-xs text-secundario px-1">Las visitas programadas generan un <b>pase rápido de 4 dígitos</b>. ${staff ? 'Valida el ingreso y marca la salida desde aquí.' : 'Muestra el código a conserjería al llegar.'}</p>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((v) => {
        const cod = v.codigo_acceso;
        const wa = deptoContacto(v.depto);
        return `<article class="card p-4 flex flex-col gap-3">
          <div class="flex items-start justify-between gap-2"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(v.estado)}${pill(v.tipo, 'blue')}</div><div class="text-lg font-black text-principal mt-1.5 leading-tight">${esc(v.visitante)}</div><div class="text-xs text-secundario font-semibold mt-0.5">Depto. ${esc(v.depto)}${v.motivo ? ` · ${esc(v.motivo)}` : ''}</div></div>${cod ? `<div class="text-right shrink-0"><div class="text-[10px] uppercase font-extrabold tracking-wider text-secundario">Pase rápido</div><button type="button" class="mt-1 px-3 py-1.5 rounded-xl bg-slate-900 text-white font-black tracking-[.25em] text-lg" onclick="App.copyText('${esc(cod)}')" title="Copiar código">${esc(cod)}</button></div>` : ''}</div>
          <div class="rounded-2xl bg-slate-50 p-3 text-xs text-secundario space-y-1 leading-relaxed">
            ${v.programado_para ? `<div>📅 Programada: <b class="text-principal">${esc(fmtDT(v.programado_para))}</b></div>` : ''}
            ${v.hora_ingreso ? `<div>➡️ Ingreso: <b class="text-principal">${esc(fmtT(v.hora_ingreso))}</b></div>` : ''}
            ${v.hora_salida ? `<div>⬅️ Salida: <b class="text-principal">${esc(fmtT(v.hora_salida))}</b></div>` : ''}
            ${v.autorizado_por ? `<div>👤 Autoriza: <b class="text-principal">${esc(v.autorizado_por)}</b></div>` : ''}
            ${v.registrado_por_nombre ? `<div>Registró: ${esc(v.registrado_por_nombre)}${v.registrado_por_rol ? ` (${esc(v.registrado_por_rol)})` : ''}</div>` : ''}
            <div>Registro: ${esc(fmtDT(v.fecha))}</div>
          </div>
          ${v.foto_documento ? `<div class="rounded-2xl overflow-hidden">${photoHtml(v.foto_documento, 'w-full h-36 object-cover', 'Documento de identidad')}</div>` : ''}
          <div class="flex flex-wrap gap-2 mt-auto pt-1">
            ${staff && v.estado === 'Programado' ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.validarIngreso(${Number(v.id)})">Validar ingreso</button>` : ''}
            ${staff && v.estado === 'En edificio' ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.marcarSalidaVisita(${Number(v.id)})">Marcar salida</button>` : ''}
            ${staff ? `<button type="button" class="btn-wa !py-2 !px-3.5 !text-xs" onclick="App.waVisita(${Number(v.id)})">💬 Avisar por WhatsApp${wa ? '' : ' (sin número)'}</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('🛂', 'No hay visitas registradas', 'Pre-registra una visita para generar su pase rápido de 4 dígitos.')}
    </div>`;
  }
  function setVisFilter(v) { state.ui.visFilter = v; renderPage(); }
  function copyText(txt) {
    if (navigator.clipboard?.writeText) navigator.clipboard.writeText(txt).then(() => toast('Copiado: ' + txt)).catch(() => toast('Código: ' + txt));
    else toast('Código: ' + txt);
  }
  function openRegistrarVisitaModal() {
    if (!esStaff()) return;
    openModal({
      title: 'Registrar ingreso directo', size: 'lg', submitText: 'Registrar ingreso',
      html: `${inp('visitante', 'Nombre del visitante', { placeholder: 'Nombres y apellidos' })}${sel('depto', 'Departamento que visita', deptoOptions(), '')}${sel('tipo', 'Tipo de acceso', TIPOS_ACCESO, 'Visita residente')}${inp('motivo', 'Motivo', { placeholder: 'Visita, delivery, mantenimiento…' })}${inp('autorizado_por', 'Autorizado por', { placeholder: 'Nombre del residente que autoriza', attrs: 'list="dl-aut-vis" autocomplete="off"' })}<datalist id="dl-aut-vis"></datalist>${fileInp('foto', 'Foto del documento (opcional)', { hint: 'DNI u otro documento de identidad.' })}`,
      onMount: (form) => { const d = form.elements.depto?.value; const dl = document.getElementById('dl-aut-vis'); if (dl) dl.innerHTML = destinatariosDe(d).map((n) => `<option value="${esc(n)}"></option>`).join(''); form.elements.depto?.addEventListener('change', (e) => { const dl2 = document.getElementById('dl-aut-vis'); if (dl2) dl2.innerHTML = destinatariosDe(e.target.value).map((n) => `<option value="${esc(n)}"></option>`).join(''); }); },
      onSubmit: async (fd) => {
        const visitante = formVal(fd, 'visitante'), depto = formVal(fd, 'depto'), tipo = formVal(fd, 'tipo'), autorizado = formVal(fd, 'autorizado_por');
        if (!visitante) throw new Error('Ingresa el nombre del visitante.'); if (!depto) throw new Error('Selecciona el departamento.');
        const foto = fd.get('foto'); const path = foto && foto.size ? await uploadFile(foto, 'verificacion') : null;
        const { error } = await sb.from('visitas').insert({ visitante, depto, motivo: formVal(fd, 'motivo'), tipo, estado: 'En edificio', hora_ingreso: nowDbTime(), registrado_por: uid(), registrado_por_nombre: state.perfil.nombre, autorizado_por: autorizado, registrado_por_rol: role(), foto_documento: path });
        if (error) throw error;
        await logEvent('Acceso', `Ingreso de ${visitante} (${tipo}) al Depto. ${depto}${autorizado ? ' · autoriza ' + autorizado : ''}`); toast('Ingreso registrado'); await loadAll(); renderPage();
      }
    });
  }
  function openPreregVisitaModal() {
    const staff = esStaff();
    const deptoField = staff ? sel('depto', 'Departamento', deptoOptions(), '') : `<div class="rounded-xl bg-azulSuave px-3.5 py-2.5 text-sm font-bold text-primarioOscuro">Depto. ${esc(myDepto() || '—')}</div>`;
    openModal({
      title: 'Pre-registrar visita o servicio', size: 'lg', submitText: 'Generar pase rápido',
      html: `<p class="text-xs text-secundario -mt-1">Se generará un código de 4 dígitos que el visitante mostrará al ingresar.</p>${inp('visitante', 'Nombre del visitante', { placeholder: 'Nombres y apellidos' })}${sel('tipo', 'Tipo de acceso', TIPOS_ACCESO, 'Visita residente')}${deptoField}${inp('autorizado_por', 'Autorizado por', { placeholder: 'Residente que autoriza', value: role() === ROLES.PROPIETARIO || role() === ROLES.INQUILINO ? state.perfil.nombre : '', attrs: 'list="dl-aut-pre" autocomplete="off"' })}<datalist id="dl-aut-pre"></datalist>${inp('motivo', 'Motivo', { placeholder: 'Visita familiar, delivery, gasfitería…' })}${inp('programado_para', 'Fecha y hora programada', { type: 'datetime-local', value: `${todayISO()}T${nowHM()}` })}`,
      onMount: (form) => { const d = staff ? form.elements.depto?.value : myDepto(); const dl = document.getElementById('dl-aut-pre'); if (dl) dl.innerHTML = destinatariosDe(d).map((n) => `<option value="${esc(n)}"></option>`).join(''); if (staff) form.elements.depto?.addEventListener('change', (e) => { const dl2 = document.getElementById('dl-aut-pre'); if (dl2) dl2.innerHTML = destinatariosDe(e.target.value).map((n) => `<option value="${esc(n)}"></option>`).join(''); }); },
      onSubmit: async (fd) => {
        const visitante = formVal(fd, 'visitante'), autoriza = formVal(fd, 'autorizado_por'), prog = formVal(fd, 'programado_para'), tipo = formVal(fd, 'tipo');
        const depto = staff ? formVal(fd, 'depto') : myDepto();
        if (!visitante) throw new Error('Ingresa el nombre del visitante.'); if (!depto) throw new Error('Selecciona un departamento.'); if (!autoriza) throw new Error('Indica quién autoriza la visita.'); if (!prog) throw new Error('Indica la fecha y hora programada.');
        const dt = new Date(prog); if (isNaN(dt.getTime())) throw new Error('La fecha y hora programada no es válida.');
        const { data, error } = await sb.rpc('pre_registrar_visita_codigo', { p_visitante: visitante, p_depto: depto, p_motivo: formVal(fd, 'motivo'), p_tipo: tipo, p_autorizado_por: autoriza, p_programado_para: dt.toISOString() });
        if (error) throw error;
        const row = Array.isArray(data) ? data[0] : data; const codigo = String(row?.codigo || '').trim();
        await loadAll(); renderPage(); toast(codigo ? `Pase rápido generado · Código ${codigo}` : 'Visita pre-registrada');
      }
    });
  }
  function validarIngreso(id) {
    const v = (state.data.visitas || []).find((x) => Number(x.id) === Number(id)); if (!v || !esStaff() || v.estado !== 'Programado') return;
    openModal({
      title: 'Validar ingreso de visita', size: 'sm', submitText: 'Validar ingreso',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(v.visitante)}</b><div class="text-xs text-secundario mt-1">Depto. ${esc(v.depto)} · ${esc(v.tipo)}${v.motivo ? ' · ' + esc(v.motivo) : ''}</div>${v.codigo_acceso ? `<div class="text-xs text-secundario mt-1">Pase: <b class="text-principal tracking-widest">${esc(v.codigo_acceso)}</b></div>` : ''}</div>${fileInp('foto', 'Foto del documento (opcional)')}`,
      onSubmit: async (fd) => {
        const foto = fd.get('foto'); const path = foto && foto.size ? await uploadFile(foto, 'verificacion') : null;
        const patch = { estado: 'En edificio', hora_ingreso: nowDbTime() }; if (path) patch.foto_documento = path;
        const { error } = await sb.from('visitas').update(patch).eq('id', Number(id)); if (error) throw error;
        await logEvent('Acceso', `Validó ingreso de ${v.visitante} (${v.tipo}) al Depto. ${v.depto}${path ? ' · documento fotografiado' : ''}`); toast('Ingreso validado'); await loadAll(); renderPage();
      }
    });
  }
  function marcarSalidaVisita(id) {
    const v = (state.data.visitas || []).find((x) => Number(x.id) === Number(id)); if (!v || !esStaff() || v.estado === 'Retirado') return;
    confirmModal('Marcar salida', `¿Registrar la salida de ${v.visitante} (Depto. ${v.depto})?`, async () => {
      const { error } = await sb.from('visitas').update({ estado: 'Retirado', hora_salida: nowDbTime() }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Acceso', `Salida de ${v.visitante} del Depto. ${v.depto}`); toast('Salida registrada'); await loadAll(); renderPage();
    }, 'Marcar salida', false);
  }
  function waVisita(id) {
    const v = (state.data.visitas || []).find((x) => Number(x.id) === Number(id)); if (!v) return;
    const num = deptoContacto(v.depto); if (!num) return toast('No hay WhatsApp registrado para el Depto. ' + v.depto, 'error');
    const msg = `Hola, te saluda Conserjería de La Mar 2020. ${v.visitante} (${v.tipo}) ${v.estado === 'En edificio' ? 'se encuentra en recepción para ingresar' : 'tiene una visita programada'} para el Depto. ${v.depto}.${v.motivo ? ' Motivo: ' + v.motivo + '.' : ''}${v.codigo_acceso ? ' Pase rápido: ' + v.codigo_acceso + '.' : ''} Autoriza: ${v.autorizado_por || '—'}.`;
    window.open(waLink(num, msg), '_blank', 'noopener');
  }

  /* ============================ RESERVAS PARRILLA ============================ */
  function pageReservas() {
    const f = state.ui.resFilter || 'Todas'; const all = reservasVisibles();
    const list = all.filter((r) => f === 'Todas' || r.estado === f);
    const staff = esStaff();
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openReservaModal()">＋ Solicitar reserva</button>`])}
      ${filterBar(`${chips(['Todas', 'Pendiente', 'Confirmada', 'Cancelada'], f, 'App.setResFilter')}<div class="text-xs text-secundario font-semibold">Solo área <b class="text-principal">Parrilla / Azotea</b></div>`)}
      <p class="text-xs text-secundario px-1">Solicita con al menos una hora de inicio y fin. Administración confirma o rechaza; conserjería registra el cierre con fotos.</p>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((r) => {
        const fotos = (state.data.reserva_fotos || []).filter((f2) => Number(f2.reserva_id) === Number(r.id)).sort((a, b) => String(b.ts || '').localeCompare(String(a.ts || '')));
        return `<article class="card p-4 flex flex-col gap-3">
          <div class="flex items-start justify-between gap-2"><div><div class="flex items-center gap-2 flex-wrap">${pill(r.estado)}${r.solicita_limpieza ? pill('Solicita limpieza', 'violet') : ''}${r.estado_entrega ? pill('Entrega: ' + r.estado_entrega) : ''}</div><div class="text-lg font-black text-principal mt-1.5">${esc(r.area)}</div><div class="text-sm font-bold text-primarioOscuro">Depto. ${esc(r.depto)}</div></div><div class="text-right text-xs text-secundario font-semibold shrink-0"><div>📅 ${esc(fmtD(r.fecha))}</div><div>🕒 ${esc(fmtT(r.hora))}–${esc(fmtT(r.hora_fin) || '—')}</div></div></div>
          ${r.estado_entrega ? `<div class="rounded-2xl bg-slate-50 p-3 text-xs text-secundario leading-relaxed"><b class="text-principal">Cierre reportado:</b> ${esc(r.entrega_reportada_por_nombre || '—')} · ${esc(fmtDT(r.entrega_el))}${r.observaciones_entrega ? `<div class="mt-1">${esc(r.observaciones_entrega)}</div>` : ''}</div>` : ''}
          ${fotos.length ? `<div class="grid grid-cols-3 gap-2">${fotos.slice(0, 6).map((f2) => `<div class="rounded-xl overflow-hidden">${photoHtml(f2.storage_path, 'w-full h-24 object-cover')}</div>`).join('')}</div>` : ''}
          <div class="flex flex-wrap gap-2 mt-auto pt-1">
            ${esAdmin() && r.estado === 'Pendiente' ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.cambiarEstadoReserva(${Number(r.id)},'Confirmada')">✓ Confirmar</button><button type="button" class="btn-danger !py-2 !px-3.5 !text-xs" onclick="App.cambiarEstadoReserva(${Number(r.id)},'Cancelada')">Rechazar</button>` : ''}
            ${staff && r.estado === 'Confirmada' ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.openCierreReservaModal(${Number(r.id)})">📷 ${r.estado_entrega ? 'Actualizar cierre' : 'Registrar cierre'}</button>` : ''}
            ${!staff ? `<button type="button" class="btn-wa !py-2 !px-3.5 !text-xs" onclick="App.waReserva(${Number(r.id)})">💬 Consultar por WhatsApp</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('🔥', 'Sin reservas por ahora', 'Solicita la Parrilla / Azotea para tu próximo encuentro.')}
    </div>`;
  }
  function setResFilter(v) { state.ui.resFilter = v; renderPage(); }
  function toDbTime(v) { const s = String(v || '').trim(); return /^\d{2}:\d{2}/.test(s) ? `${s.slice(0, 5)}:00` : ''; }
  function openReservaModal() {
    const staff = esStaff();
    const deptoField = staff ? sel('depto', 'Departamento', deptoOptions(), '') : `<div class="rounded-xl bg-azulSuave px-3.5 py-2.5 text-sm font-bold text-primarioOscuro">Depto. ${esc(myDepto() || '—')}</div>`;
    openModal({
      title: 'Solicitar reserva · Parrilla / Azotea', size: 'lg', submitText: 'Enviar solicitud',
      html: `${sel('area', 'Área común', AREAS, AREAS[0])}${deptoField}<div class="grid grid-cols-1 sm:grid-cols-3 gap-3">${inp('fecha', 'Fecha', { type: 'date', value: todayISO() })}${inp('hora', 'Hora de inicio', { type: 'time', value: '12:00' })}${inp('hora_fin', 'Hora de fin', { type: 'time', value: '16:00' })}</div>${chk('solicita_limpieza', 'Solicitar limpieza del área', false)}<p class="text-[11px] text-secundario">La solicitud queda <b>Pendiente</b> hasta que administración la confirme.</p>`,
      onSubmit: async (fd, form) => {
        const area = formVal(fd, 'area') || AREAS[0], depto = staff ? formVal(fd, 'depto') : myDepto(), fecha = formVal(fd, 'fecha');
        let hora = formVal(fd, 'hora'), horaFin = formVal(fd, 'hora_fin');
        if (!depto) throw new Error('Selecciona un departamento.'); if (!fecha) throw new Error('Selecciona una fecha.');
        if (!/^\d{2}:\d{2}/.test(hora) || !/^\d{2}:\d{2}/.test(horaFin)) throw new Error('Indica hora de inicio y fin.');
        hora = hora.slice(0, 5); horaFin = horaFin.slice(0, 5); if (horaFin <= hora) throw new Error('La hora de fin debe ser posterior a la hora de inicio.');
        const { error } = await sb.from('reservas').insert({ area, depto, fecha, hora: toDbTime(hora), hora_fin: toDbTime(horaFin), estado: 'Pendiente', solicita_limpieza: formBool(form, 'solicita_limpieza'), solicitado_por: uid(), solicitado_por_nombre: state.perfil.nombre });
        if (error) throw error;
        await logEvent('Reserva', `Solicitó reserva: ${area} · Depto. ${depto} · ${fecha} ${hora}–${horaFin}`); toast('Solicitud de reserva enviada'); await loadAll(); renderPage();
      }
    });
  }
  function cambiarEstadoReserva(id, estado) {
    const r = (state.data.reservas || []).find((x) => Number(x.id) === Number(id)); if (!r || !esAdmin() || r.estado !== 'Pendiente') return;
    const esRechazo = estado === 'Cancelada';
    confirmModal(esRechazo ? 'Rechazar reserva' : 'Confirmar reserva', `¿${esRechazo ? 'Rechazar' : 'Confirmar'} la reserva de ${r.area} del Depto. ${r.depto} (${fmtD(r.fecha)} ${fmtT(r.hora)}–${fmtT(r.hora_fin)})?`, async () => {
      const { error } = await sb.from('reservas').update({ estado }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Reserva', `${r.estado} → ${estado}: ${r.area} · Depto. ${r.depto}`); toast(esRechazo ? 'Reserva rechazada' : 'Reserva confirmada'); await loadAll(); renderPage();
    }, esRechazo ? 'Rechazar' : 'Confirmar', esRechazo);
  }
  function openCierreReservaModal(id) {
    const r = (state.data.reservas || []).find((x) => Number(x.id) === Number(id)); if (!r || !esStaff() || r.estado !== 'Confirmada') return;
    const existentes = (state.data.reserva_fotos || []).filter((f) => Number(f.reserva_id) === Number(id));
    openModal({
      title: 'Registrar cierre y entrega del área', size: 'lg', submitText: 'Guardar cierre',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(r.area)}</b> · Depto. ${esc(r.depto)}<div class="text-xs text-secundario mt-1">${esc(fmtD(r.fecha))} · ${esc(fmtT(r.hora))}–${esc(fmtT(r.hora_fin))}${r.solicita_limpieza ? ' · solicitó limpieza' : ''}</div></div>${sel('estado_entrega', 'Estado de entrega', ESTADOS_ENTREGA, r.estado_entrega || 'Limpio y conforme')}${ta('observaciones', 'Observaciones', { value: r.observaciones_entrega || '', placeholder: 'Detalles del estado en que quedó el área (opcional)' })}${fileInp('fotos', 'Fotos del área (mínimo 1 si no hay fotos previas)', { multiple: true, hint: existentes.length ? `Ya existen ${existentes.length} foto(s) registradas. Puedes agregar más.` : 'Adjunta fotos del estado final de la parrilla/azotea.' })}${existentes.length ? `<div class="grid grid-cols-3 gap-2">${existentes.map((f) => `<div class="rounded-xl overflow-hidden">${photoHtml(f.storage_path, 'w-full h-20 object-cover')}</div>`).join('')}</div>` : ''}`,
      onSubmit: async (fd) => {
        const files = Array.from(fd.getAll('fotos') || []).filter((f) => f && f.size);
        if (!files.length && !existentes.length) throw new Error('Agrega al menos una foto del estado del área.');
        const paths = [];
        for (const file of files) { const p = await uploadFile(file, `reservas/${id}`); if (p) paths.push(p); }
        for (const p of paths) { const { error } = await sb.from('reserva_fotos').insert({ reserva_id: Number(id), storage_path: p, ts: nowIso() }); if (error) throw error; }
        const { error } = await sb.from('reservas').update({ estado_entrega: formVal(fd, 'estado_entrega'), observaciones_entrega: formVal(fd, 'observaciones'), entrega_reportada_por_nombre: state.perfil.nombre, entrega_el: nowIso() }).eq('id', Number(id)); if (error) throw error;
        await logEvent('Reserva', `Reportó entrega de ${r.area} (Depto. ${r.depto}): ${formVal(fd, 'estado_entrega')} · ${paths.length} foto(s)`); toast('Cierre de reserva registrado'); await loadAll(); renderPage();
      }
    });
  }
  function waReserva(id) {
    const r = (state.data.reservas || []).find((x) => Number(x.id) === Number(id)); if (!r) return;
    const num = deptoContacto(r.depto); if (!num) return toast('No hay WhatsApp registrado para el Depto. ' + r.depto, 'error');
    const msg = `Hola, te saluda Conserjería de La Mar 2020. Tu reserva de ${r.area} para el Depto. ${r.depto} del ${fmtD(r.fecha)} (${fmtT(r.hora)}–${fmtT(r.hora_fin)}) está en estado: ${r.estado}.${r.estado_entrega ? ' Entrega: ' + r.estado_entrega + '.' : ''}`;
    window.open(waLink(num, msg), '_blank', 'noopener');
  }

  /* ============================ ANUNCIOS ============================ */
  function pageAnuncios() {
    const q = String(state.ui.anQ || '').toLowerCase(); const all = byIdDesc(state.data.anuncios);
    const list = all.filter((a) => !q || `${a.titulo} ${a.texto} ${a.autor_nombre || ''}`.toLowerCase().includes(q));
    return `<div class="space-y-4">
      ${esAdmin() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openAnuncioModal()">＋ Publicar anuncio</button>`]) : ''}
      ${all.length > 3 ? filterBar(searchInput('an-q', 'anQ', 'Buscar anuncio…')) : ''}
      ${list.length ? `<div class="space-y-3">${list.map((a) => `<article class="card p-4 sm:p-5"><div class="flex items-start gap-3"><span class="w-11 h-11 rounded-2xl bg-azulSuave grid place-items-center text-xl shrink-0">📣</span><div class="min-w-0 flex-1"><h3 class="font-extrabold text-principal text-base sm:text-lg leading-snug">${esc(a.titulo)}</h3><div class="text-[11px] text-secundario font-semibold mt-1">${esc(fmtDT(a.fecha))}${a.autor_nombre ? ` · ${esc(a.autor_nombre)}` : ''}</div></div></div><p class="text-sm text-principal/85 mt-3 whitespace-pre-wrap leading-relaxed">${esc(a.texto)}</p></article>`).join('')}</div>` : emptyState('📣', 'Aún no hay anuncios', esAdmin() ? 'Publica el primer comunicado para los residentes.' : 'Los comunicados de administración aparecerán aquí.')}
    </div>`;
  }
  function openAnuncioModal() {
    if (!esAdmin()) return;
    openModal({
      title: 'Publicar anuncio', size: 'lg', submitText: 'Publicar',
      html: `${inp('titulo', 'Título', { placeholder: 'Ej. Mantenimiento de cisterna' })}${ta('texto', 'Mensaje', { placeholder: 'Escribe el comunicado para los residentes…', attrs: 'rows="6"' })}`,
      onSubmit: async (fd) => {
        const titulo = formVal(fd, 'titulo'), texto = formVal(fd, 'texto');
        if (!titulo) throw new Error('Ingresa un título.'); if (!texto) throw new Error('Escribe el mensaje del anuncio.');
        const { error } = await sb.from('anuncios').insert({ titulo, texto, autor: uid(), autor_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Anuncio', `Publicó anuncio: ${titulo}`); toast('Anuncio publicado'); await loadAll(); renderPage();
      }
    });
  }

  /* ============================ MEDIDORES Y LAVANDERÍA ============================ */
  function pageMedidores() {
    const sub = state.ui.medSub || 'lecturas';
    const tabs = `<div class="flex gap-2 mb-4">${chips([['lecturas', '💧 Medidores'], ['lavanderia', '🪙 Monedas de lavandería']], sub, 'App.setMedSub')}</div>`;
    const pc = periodoCorte();
    const banner = `<div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold mb-4">📅 Periodo de corte vigente: <b>${esc(pc.label)}</b> · el corte mensual se realiza el día 12.</div>`;
    if (sub === 'lavanderia') return `<div class="space-y-4">${tabs}${banner}${lavanderiaSub()}</div>`;
    const all = medidoresVisibles();
    const periodos = [...new Set(all.map((m) => m.periodo).filter(Boolean))].sort().reverse();
    const pf = state.ui.medPeriodo || 'Todos', tf = state.ui.medTipo || 'Todos';
    const list = all.filter((m) => (pf === 'Todos' || m.periodo === pf) && (tf === 'Todos' || m.tipo === tf));
    const periodCtrl = `<select class="form-input !w-auto !py-1.5 !text-xs font-bold" onchange="App.setFilter('medPeriodo', this.value)"><option value="Todos" ${pf === 'Todos' ? 'selected' : ''}>Todos los periodos</option>${periodos.map((p) => `<option value="${esc(p)}" ${pf === p ? 'selected' : ''}>${esc(p)}</option>`).join('')}</select>`;
    return `<div class="space-y-4">${tabs}${banner}
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openMedidorModal()">＋ Registrar lectura</button>`]) : ''}
      <div class="card p-3 flex flex-col sm:flex-row sm:items-center gap-3">
        ${veTodo() ? `<div class="flex-1">${chips([['Todos', 'Todos'], ...TIPOS_MEDIDOR], tf, 'App.setMedTipo')}</div>` : `<div class="text-xs text-secundario font-semibold flex-1">Solo se muestran las lecturas de agua de tu departamento.</div>`}
        ${periodCtrl}
      </div>
      ${!veTodo() ? `<div class="rounded-2xl bg-white border border-borde px-4 py-3 text-xs text-secundario">Tu consumo se calcula con la lectura actual menos la anterior del mismo periodo. Los costos publicados por administración aparecen en la lectura.</div>` : ''}
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((m) => {
        const consumo = m.lectura_anterior == null ? null : Number(m.lectura_actual) - Number(m.lectura_anterior);
        return `<article class="card p-4 flex flex-col gap-3">
          <div class="flex items-start justify-between gap-2"><div><div class="flex items-center gap-2 flex-wrap">${pill(m.tipo, m.tipo === 'Agua departamento' ? 'blue' : m.tipo === 'Luz general' ? 'amber' : 'cyan')}${pill(m.publicado ? 'Publicado' : 'Borrador')}</div><div class="text-base font-black text-principal mt-1.5">${m.depto ? 'Depto. ' + esc(m.depto) : 'Servicio general'}</div><div class="text-xs text-secundario font-semibold">Periodo ${esc(m.periodo)}</div></div><div class="text-right"><div class="text-[10px] uppercase tracking-wider font-extrabold text-secundario">Consumo</div><div class="text-xl font-black text-primarioOscuro">${consumo == null ? '—' : esc(consumo.toFixed(2))}</div></div></div>
          <div class="grid grid-cols-3 gap-2 text-center">
            <div class="rounded-xl bg-slate-50 p-2"><div class="text-[10px] font-bold text-secundario uppercase">Anterior</div><div class="text-sm font-extrabold text-principal">${m.lectura_anterior == null ? '—' : esc(Number(m.lectura_anterior))}</div></div>
            <div class="rounded-xl bg-slate-50 p-2"><div class="text-[10px] font-bold text-secundario uppercase">Actual</div><div class="text-sm font-extrabold text-principal">${esc(Number(m.lectura_actual))}</div></div>
            <div class="rounded-xl bg-azulSuave/60 p-2"><div class="text-[10px] font-bold text-secundario uppercase">Costo</div><div class="text-sm font-extrabold text-primarioOscuro">${m.costo != null ? money(m.costo) : '—'}</div></div>
          </div>
          ${m.notas ? `<div class="text-xs text-secundario leading-relaxed">${esc(m.notas)}</div>` : ''}
          ${m.foto_storage_path ? `<div class="rounded-2xl overflow-hidden">${photoHtml(m.foto_storage_path, 'w-full h-36 object-cover', 'Foto del medidor')}</div>` : ''}
          <div class="text-[11px] text-secundario">Registró: ${esc(m.registrado_por_nombre || '—')} · ${esc(fmtDT(m.fecha))}</div>
          <div class="flex flex-wrap gap-2 mt-auto pt-1">
            ${esConserje() ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.openMedidorModal(${Number(m.id)})">✏️ Editar lectura</button>` : ''}
            ${esAdmin() ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.openPublicarMedidorModal(${Number(m.id)})">${m.publicado ? 'Actualizar costo' : 'Publicar costo'}</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('💧', 'No hay lecturas para mostrar', esConserje() ? 'Registra la primera lectura del periodo.' : 'Aún no hay lecturas registradas para este filtro.')}
    </div>`;
  }
  function setMedSub(v) { state.ui.medSub = v; renderPage(); }
  function setMedTipo(v) { state.ui.medTipo = v; renderPage(); }
  function toggleMedidorDepto(form) {
    const tipo = form.elements.tipo?.value, dep = form.elements.depto; if (!dep) return;
    const req = tipo === 'Agua departamento'; dep.disabled = !req; if (!req) dep.value = ''; dep.classList.toggle('opacity-50', !req);
  }
  function openMedidorModal(id) {
    if (!esConserje()) return;
    const m = id ? (state.data.medidores || []).find((x) => Number(x.id) === Number(id)) : null;
    openModal({
      title: m ? 'Editar lectura de medidor' : 'Registrar lectura de medidor', size: 'lg', submitText: m ? 'Guardar cambios' : 'Registrar lectura',
      html: `<div class="grid grid-cols-2 gap-3">${inp('periodo', 'Periodo (AAAA-MM)', { type: 'month', value: m?.periodo || currentMonth() })}${sel('tipo', 'Tipo de medidor', TIPOS_MEDIDOR, m?.tipo || 'Agua departamento', { attrs: 'onchange="App.toggleMedidorDepto(this.form)"' })}</div>${sel('depto', 'Departamento', deptoOptions(true), m?.depto || '', { hint: 'Solo aplica para “Agua departamento”.' })}<div class="grid grid-cols-2 gap-3">${inp('lectura_anterior', 'Lectura anterior', { type: 'number', value: m?.lectura_anterior ?? '', placeholder: 'Opcional', attrs: 'step="0.01" inputmode="decimal"' })}${inp('lectura_actual', 'Lectura actual', { type: 'number', value: m?.lectura_actual ?? '', placeholder: 'Obligatoria', attrs: 'step="0.01" inputmode="decimal"' })}</div>${ta('notas', 'Notas', { value: m?.notas || '', placeholder: 'Observaciones de la lectura (opcional)' })}${fileInp('foto', m ? 'Nueva foto del medidor (opcional)' : 'Foto del medidor (opcional)', { hint: 'Se guarda en el bucket privado del edificio.' })}`,
      onMount: (form) => { toggleMedidorDepto(form); if (m?.depto) form.elements.depto.value = m.depto; toggleMedidorDepto(form); },
      onSubmit: async (fd, form) => {
        const periodo = formVal(fd, 'periodo'), tipo = formVal(fd, 'tipo');
        if (!/^\d{4}-\d{2}$/.test(periodo)) throw new Error('Selecciona un periodo válido (AAAA-MM).');
        const depto = tipo === 'Agua departamento' ? formVal(fd, 'depto') : null;
        if (tipo === 'Agua departamento' && !depto) throw new Error('Selecciona el departamento de la lectura.');
        const anterior = formNum(fd, 'lectura_anterior'), actual = formNum(fd, 'lectura_actual');
        if (actual == null) throw new Error('Ingresa la lectura actual.');
        const foto = fd.get('foto'); const path = foto && foto.size ? await uploadFile(foto, 'medidores') : null;
        if (m) {
          const patch = { periodo, tipo, depto, lectura_anterior: anterior, lectura_actual: actual, notas: formVal(fd, 'notas') }; if (path) patch.foto_storage_path = path;
          const { error } = await sb.from('medidores').update(patch).eq('id', Number(m.id)); if (error) throw error;
          await logEvent('Medidor', `Actualizó lectura ${tipo} ${depto || 'general'} · ${periodo}: ${actual}`);
        } else {
          const { error } = await sb.from('medidores').insert({ periodo, tipo, depto, lectura_anterior: anterior, lectura_actual: actual, foto_storage_path: path, notas: formVal(fd, 'notas'), publicado: false, registrado_por: uid(), registrado_por_nombre: state.perfil.nombre }); if (error) throw error;
          await logEvent('Medidor', `Registró lectura ${tipo} ${depto || 'general'} · ${periodo}: ${actual}`);
        }
        toast(m ? 'Lectura actualizada' : 'Lectura registrada'); await loadAll(); renderPage();
      }
    });
  }
  function openPublicarMedidorModal(id) {
    const m = (state.data.medidores || []).find((x) => Number(x.id) === Number(id)); if (!m || !esAdmin()) return;
    openModal({
      title: 'Publicar costo del medidor', size: 'lg', submitText: 'Publicar',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(m.tipo)}</b> · ${m.depto ? 'Depto. ' + esc(m.depto) : 'Servicio general'} · ${esc(m.periodo)}<div class="text-xs text-secundario mt-1">Lectura: ${m.lectura_anterior == null ? '—' : esc(Number(m.lectura_anterior))} → ${esc(Number(m.lectura_actual))}${m.lectura_anterior != null ? ` · Consumo ${(Number(m.lectura_actual) - Number(m.lectura_anterior)).toFixed(2)}` : ''}</div></div>${inp('costo', 'Costo a publicar (S/)', { type: 'number', value: m.costo ?? '', placeholder: 'Ej. 45.50', attrs: 'step="0.01" inputmode="decimal"' })}${ta('notas', 'Notas', { value: m.notas || '', placeholder: 'Observaciones para el residente' })}${m.depto ? chk('generar_cargo', 'Generar cargo en gastos/cuotas del departamento', m.estado_cargo !== false) : '<p class="text-[11px] text-secundario">Las lecturas generales no generan cargo automático a un departamento.</p>'}<p class="text-[11px] text-secundario">Al publicar, la lectura y el costo quedarán visibles para el propietario del departamento.</p>`,
      onMount: (form) => { const c = form.elements.generar_cargo; if (c) c.checked = !!(m.depto && m.costo == null); },
      onSubmit: async (fd, form) => {
        const costoNum = formNum(fd, 'costo'); const costoFinal = costoNum != null && costoNum > 0 ? costoNum : null; const notas = formVal(fd, 'notas');
        const { error } = await sb.from('medidores').update({ costo: costoFinal, notas, publicado: true }).eq('id', Number(id)); if (error) throw error;
        if (m.depto && costoFinal != null && formBool(form, 'generar_cargo')) {
          const { error: eg } = await sb.from('gastos').insert({ concepto: `${m.tipo} ${m.periodo}`, categoria: m.tipo === 'Luz general' ? 'Consumo de luz' : 'Consumo de agua', monto: costoFinal, depto: m.depto, estado: 'Pendiente', creado_por: uid(), creado_por_nombre: state.perfil.nombre }); if (eg) throw eg;
        }
        await logEvent('Medidor', `Publicó ${m.tipo} ${m.depto || 'general'} ${m.periodo}${costoFinal != null ? ' · ' + money(costoFinal) : ''}`); toast('Medidor publicado'); await loadAll(); renderPage();
      }
    });
  }
  function lavanderiaSub() {
    const monedas = monedasVisibles();
    const groups = {};
    monedas.forEach((m) => { if (!groups[m.depto]) groups[m.depto] = { depto: m.depto, pend: 0, pendCount: 0, total: 0 }; const g = groups[m.depto]; g.total += Number(m.cantidad || 0); if (!m.liquidado) { g.pend += Number(m.cantidad || 0); g.pendCount++; } });
    const glist = Object.values(groups).filter((g) => g.pend > 0 || !esResidente()).sort((a, b) => String(a.depto).localeCompare(String(b.depto), 'es', { numeric: true }));
    return `<div class="space-y-4">
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openMonedasModal()">＋ Registrar monedas</button>`]) : ''}
      <p class="text-xs text-secundario px-1">Conserjería registra las monedas entregadas por departamento. Administración liquida el lote pendiente y genera la cuota en gastos.</p>
      ${glist.length ? `<div class="grid sm:grid-cols-2 gap-3">${glist.map((g) => `<div class="card p-4 flex items-center justify-between gap-3"><div><div class="text-xs font-bold text-secundario uppercase tracking-wide">Depto. ${esc(g.depto)}</div><div class="text-2xl font-black text-principal mt-0.5">${g.pend} <span class="text-xs font-bold text-secundario">moneda(s) pendiente(s)</span></div><div class="text-[11px] text-secundario mt-0.5">${g.pendCount} registro(s) sin liquidar · histórico ${g.total}</div></div>${esAdmin() && g.pend > 0 ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs shrink-0" onclick="App.openLiquidarModal('${esc(g.depto)}')">Liquidar</button>` : ''}</div>`).join('')}</div>` : emptyState('🪙', 'Sin monedas pendientes', esConserje() ? 'Registra las monedas de lavandería que entregue un residente.' : 'No hay monedas de lavandería pendientes de liquidar.')}
      ${monedas.length ? `<div><h3 class="text-sm font-extrabold text-principal mb-2 mt-5">Historial de monedas (${monedas.length})</h3><div class="space-y-2">${monedas.slice(0, 60).map((m) => `<div class="card p-3.5 flex items-start justify-between gap-3"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap"><span class="font-extrabold text-principal text-sm">Depto. ${esc(m.depto)}</span>${pill(`${m.cantidad} moneda(s)`, 'blue')}${pill(m.liquidado ? 'Liquidado' : 'Pendiente')}</div><div class="text-[11px] text-secundario mt-1">${esc(fmtDT(m.fecha))} · Registró: ${esc(m.registrado_por_nombre || '—')}${m.notas ? ' · ' + esc(m.notas) : ''}</div>${m.liquidado ? `<div class="text-[11px] text-exito font-semibold mt-1">Liquidado ${esc(fmtDT(m.liquidado_el))}${m.precio_unitario != null ? ' · ' + money(m.precio_unitario) + ' por moneda' : ''}${m.liquidado_por ? ' · ' + esc(m.liquidado_por) : ''}</div>` : ''}</div>${m.gasto_id ? `<span class="text-[10px] font-bold text-secundario shrink-0">Gasto #${esc(m.gasto_id)}</span>` : ''}</div>`).join('')}</div></div>` : ''}
    </div>`;
  }
  function openMonedasModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Registrar monedas de lavandería', size: 'md', submitText: 'Registrar',
      html: `${sel('depto', 'Departamento', deptoOptions(), '')}${inp('cantidad', 'Cantidad de monedas', { type: 'number', placeholder: 'Ej. 4', attrs: 'min="1" step="1" inputmode="numeric"' })}${ta('notas', 'Notas', { placeholder: 'Opcional (ej. lavado y secado)' })}`,
      onSubmit: async (fd) => {
        const depto = formVal(fd, 'depto'), cantidad = Math.trunc(Number(formNum(fd, 'cantidad') || 0));
        if (!depto) throw new Error('Selecciona un departamento.'); if (cantidad <= 0) throw new Error('Ingresa una cantidad mayor a cero.');
        const { error } = await sb.from('monedas_lavanderia').insert({ depto, cantidad, notas: formVal(fd, 'notas'), registrado_por: uid(), registrado_por_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Lavandería', `Registró ${cantidad} moneda(s) para Depto. ${depto}`); toast('Monedas registradas'); await loadAll(); renderPage();
      }
    });
  }
  function openLiquidarModal(depto) {
    if (!esAdmin()) return;
    const pend = (state.data.monedas_lavanderia || []).filter((m) => m.depto === depto && !m.liquidado); const total = pend.reduce((a, m) => a + Number(m.cantidad || 0), 0);
    if (!total) return toast('No hay monedas pendientes para este departamento.');
    openModal({
      title: 'Liquidar monedas · Depto. ' + depto, size: 'sm', submitText: 'Liquidar y generar cuota',
      html: `<div class="rounded-2xl bg-azulSuave/70 p-3.5 text-sm text-primarioOscuro font-semibold">Depto. ${esc(depto)} · ${total} moneda(s) pendiente(s) en ${pend.length} registro(s).</div>${inp('precio', 'Precio por moneda (S/)', { type: 'number', placeholder: 'Ej. 1.50', attrs: 'step="0.01" inputmode="decimal"' })}<p class="text-[11px] text-secundario">Se creará automáticamente una cuota en gastos por el total (${total} × precio) y se marcará el lote como liquidado.</p>`,
      onSubmit: async (fd) => {
        const precio = Number(formNum(fd, 'precio') || 0); if (precio <= 0) throw new Error('Ingresa un precio mayor a cero.');
        const { data, error } = await sb.rpc('liquidar_monedas_lavanderia', { p_depto: depto, p_precio: precio }); if (error) throw error;
        await logEvent('Lavandería', `Liquidó ${total} moneda(s) del Depto. ${depto} · ${money(total * precio)} (cuota generada)`); toast(`Liquidado: ${money(total * precio)}`); await loadAll(); renderPage();
      }
    });
  }

  /* ============================ GASTOS Y CUOTAS ============================ */
  function pageGastos() {
    const all = gastosVisibles(); const f = state.ui.gastoFilter || 'Todos';
    const list = all.filter((g) => f === 'Todos' || g.estado === f);
    const pend = all.filter((g) => g.estado === 'Pendiente'), pag = all.filter((g) => g.estado === 'Pagado');
    return `<div class="space-y-4">
      ${esAdmin() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openGastoModal()">＋ Registrar gasto o cuota</button>`]) : ''}
      <div class="grid grid-cols-2 gap-3">
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Pendiente</div><div class="text-2xl font-black text-pendiente mt-1">${money(pend.reduce((a, g) => a + Number(g.monto || 0), 0))}</div><div class="text-[11px] text-secundario">${pend.length} concepto(s)</div></div>
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Pagado</div><div class="text-2xl font-black text-exito mt-1">${money(pag.reduce((a, g) => a + Number(g.monto || 0), 0))}</div><div class="text-[11px] text-secundario">${pag.length} concepto(s)</div></div>
      </div>
      ${filterBar(chips(['Todos', 'Pendiente', 'Pagado'], f, 'App.setGastoFilter'))}
      <p class="text-xs text-secundario px-1">${esAdmin() ? 'Los gastos con departamento se asignan a ese depto; sin departamento son gastos comunes.' : `Solo se muestran las cuotas y consumos del Depto. ${esc(myDepto() || '—')}.`}</p>
      ${list.length ? `<div class="space-y-2.5">${list.map((g) => `<article class="card p-4 flex flex-col sm:flex-row sm:items-center gap-3"><div class="flex-1 min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(g.estado)}${pill(g.categoria, 'blue')}${g.depto ? deptoBadge(g.depto) : pill('Gasto común', 'slate')}</div><div class="font-extrabold text-principal text-sm sm:text-base mt-1.5">${esc(g.concepto)}</div></div><div class="flex items-center justify-between sm:justify-end gap-3 shrink-0"><div class="text-xl font-black text-principal">${money(g.monto)}</div>${esAdmin() && g.estado === 'Pendiente' ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.marcarGastoPagado(${Number(g.id)})">Marcar pagado</button>` : ''}</div></article>`).join('')}</div>` : emptyState('💵', 'No hay gastos para mostrar', esAdmin() ? 'Registra una cuota, multa o consumo para comenzar.' : 'No tienes cuotas registradas en este filtro.')}
    </div>`;
  }
  function setGastoFilter(v) { state.ui.gastoFilter = v; renderPage(); }
  function openGastoModal() {
    if (!esAdmin()) return;
    openModal({
      title: 'Registrar gasto o cuota', size: 'lg', submitText: 'Registrar gasto',
      html: `${inp('concepto', 'Concepto', { placeholder: 'Ej. Cuota mensual diciembre' })}${sel('categoria', 'Categoría', CAT_GASTO, 'Cuota mensual')}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('monto', 'Monto (S/)', { type: 'number', placeholder: '0.00', attrs: 'step="0.01" inputmode="decimal"' })}${sel('depto', 'Departamento', [['', 'Gasto común (sin departamento)'], ...deptoOptions()], '')}</div><p class="text-[11px] text-secundario">El gasto se crea como <b>Pendiente</b>; luego puedes marcarlo como pagado.</p>`,
      onSubmit: async (fd) => {
        const concepto = formVal(fd, 'concepto'), categoria = formVal(fd, 'categoria'), monto = Number(formNum(fd, 'monto') || 0), depto = formVal(fd, 'depto') || null;
        if (!concepto) throw new Error('Ingresa el concepto.'); if (monto <= 0) throw new Error('El monto debe ser mayor a cero.');
        const { error } = await sb.from('gastos').insert({ concepto, categoria, monto, depto, estado: 'Pendiente', creado_por: uid(), creado_por_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Gasto', `Registró gasto: ${concepto} · ${money(monto)} · ${depto ? 'Depto. ' + depto : 'gasto común'}`); toast('Gasto registrado'); await loadAll(); renderPage();
      }
    });
  }
  function marcarGastoPagado(id) {
    const g = (state.data.gastos || []).find((x) => Number(x.id) === Number(id)); if (!g || !esAdmin()) return;
    confirmModal('Marcar gasto como pagado', `¿Confirmas que se pagó “${g.concepto}” por ${money(g.monto)}${g.depto ? ` (Depto. ${g.depto})` : ' (gasto común)'}?`, async () => {
      const { error } = await sb.from('gastos').update({ estado: 'Pagado' }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Gasto', `Marcó como pagado: ${g.concepto} · ${money(g.monto)}`); toast('Gasto marcado como pagado'); await loadAll(); renderPage();
    }, 'Marcar pagado', false);
  }

  /* ============================ COMPRAS Y REEMBOLSOS ============================ */
  function compraTipoLabel(t) { return t === 'Compra directa' ? 'Compra directa' : 'Reembolso conserje'; }
  function pageCompras() {
    const all = comprasVisibles(); const f = state.ui.compFilter || 'Todos', q = String(state.ui.compQ || '').toLowerCase();
    const list = all.filter((c) => (f === 'Todos' || c.estado === f) && (!q || `${c.concepto} ${c.registrado_por_nombre || ''} ${c.voucher || ''} ${c.numero_operacion || ''}`.toLowerCase().includes(q)));
    const porPagar = all.filter((c) => c.estado === 'Por pagar'), pagado = all.filter((c) => c.estado === 'Pagado');
    return `<div class="space-y-4">
      ${esAdmin() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openCompraModal()">＋ Registrar compra directa</button>`]) : esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openCompraModal()">＋ Registrar reembolso</button>`]) : ''}
      <div class="grid grid-cols-2 gap-3">
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Por pagar</div><div class="text-2xl font-black text-pendiente mt-1">${money(porPagar.reduce((a, c) => a + Number(c.monto || 0), 0))}</div><div class="text-[11px] text-secundario">${porPagar.length} compra(s)</div></div>
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Pagado</div><div class="text-2xl font-black text-exito mt-1">${money(pagado.reduce((a, c) => a + Number(c.monto || 0), 0))}</div><div class="text-[11px] text-secundario">${pagado.length} compra(s)</div></div>
      </div>
      ${filterBar(`<div class="flex-1">${chips(['Todos', 'Por pagar', 'Pagado'], f, 'App.setCompFilter')}</div>${searchInput('comp-q', 'compQ', 'Buscar concepto, voucher…')}`)}
      <p class="text-xs text-secundario px-1">${esAdmin() ? 'Registra compras directas pagadas y revisa los reembolsos de conserjería para registrar el voucher y marcar como pagado.' : 'Registra tus compras de reembolso (quedan Por pagar) y vincúlalas al inventario si corresponde.'}</p>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((c) => `<article class="card p-4 flex flex-col gap-3">
        <div class="flex items-start justify-between gap-2"><div><div class="flex items-center gap-2 flex-wrap">${pill(c.estado)}${pill(compraTipoLabel(c.tipo), c.tipo === 'Compra directa' ? 'violet' : 'blue')}</div><div class="text-base font-black text-principal mt-1.5">${esc(c.concepto)}</div><div class="text-[11px] text-secundario mt-0.5">${esc(fmtDT(c.fecha))} · Registró: ${esc(c.registrado_por_nombre || '—')}</div></div><div class="text-xl font-black text-principal shrink-0">${money(c.monto)}</div></div>
        ${(c.foto_producto_path || c.foto_boleta_path) ? `<div class="grid grid-cols-2 gap-2">${c.foto_producto_path ? `<div><div class="text-[10px] font-bold text-secundario mb-1">Producto</div><div class="rounded-xl overflow-hidden">${photoHtml(c.foto_producto_path, 'w-full h-28 object-cover')}</div></div>` : ''}${c.foto_boleta_path ? `<div><div class="text-[10px] font-bold text-secundario mb-1">Boleta</div><div class="rounded-xl overflow-hidden">${photoHtml(c.foto_boleta_path, 'w-full h-28 object-cover')}</div></div>` : ''}</div>` : ''}
        <div class="rounded-2xl bg-slate-50 p-3 text-xs text-secundario space-y-1 leading-relaxed">
          ${c.voucher ? `<div>Voucher: <b class="text-principal">${esc(c.voucher)}</b></div>` : ''}
          ${c.numero_operacion ? `<div>N° operación: <b class="text-principal">${esc(c.numero_operacion)}</b></div>` : ''}
          ${c.pagado_por_nombre ? `<div>Pagado por: <b class="text-principal">${esc(c.pagado_por_nombre)}</b> · ${esc(fmtDT(c.fecha_pago))}</div>` : ''}
          ${!c.voucher && !c.numero_operacion && !c.pagado_por_nombre ? '<div>Sin datos de pago registrados.</div>' : ''}
        </div>
        <div class="flex flex-wrap gap-2 mt-auto pt-1">${(esAdmin() || esConserje()) ? `<button type="button" class="${esAdmin() && c.estado === 'Por pagar' ? 'btn-primary' : 'btn-soft'} !py-2 !px-3.5 !text-xs" onclick="App.openPagoCompraModal(${Number(c.id)})">${esAdmin() && c.estado === 'Por pagar' ? '💳 Registrar pago' : '✏️ Datos de pago'}</button>` : ''}</div>
      </article>`).join('')}</div>` : emptyState('🛒', 'No hay compras o reembolsos', esConserje() ? 'Registra una compra de reembolso con su boleta.' : 'Registra la primera compra directa o espera reembolsos de conserjería.')}
    </div>`;
  }
  function setCompFilter(v) { state.ui.compFilter = v; renderPage(); }
  function openCompraModal() {
    if (!esAdmin() && !esConserje()) return;
    const admin = esAdmin();
    const inventario = state.data.inventario || [];
    const vinculoOpts = [['none', 'No vincular al inventario'], ...inventario.map((i) => [`item:${i.id}`, `Sumar a: ${i.nombre} (stock ${i.cantidad})`]), ['nuevo', 'Crear nuevo ítem en inventario']];
    openModal({
      title: admin ? 'Registrar compra directa' : 'Registrar reembolso de compra', size: 'lg', submitText: admin ? 'Registrar compra' : 'Registrar reembolso',
      html: `<div class="rounded-2xl bg-azulSuave/70 px-3.5 py-2.5 text-xs font-semibold text-primarioOscuro">${admin ? 'La compra directa se registra como <b>Pagado</b>.' : 'El reembolso se registra como <b>Por pagar</b> hasta que administración lo liquide.'}</div>${inp('concepto', 'Concepto', { placeholder: 'Ej. Insumos de limpieza, foco LED…' })}${inp('monto', 'Monto (S/)', { type: 'number', placeholder: '0.00', attrs: 'step="0.01" inputmode="decimal"' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${fileInp('foto_producto', 'Foto del producto (opcional)')}${fileInp('foto_boleta', 'Foto de la boleta (opcional)')}</div>${!admin ? `${sel('vinculo', 'Vínculo con inventario', vinculoOpts, 'none', { attrs: 'onchange="App.toggleCompraVinculo(this.form)"' })}<div id="compra-vinculo-nuevo" class="grid grid-cols-1 sm:grid-cols-2 gap-3 hidden">${sel('categoria_nuevo', 'Categoría del nuevo ítem', CAT_INV, CAT_INV[0])}${inp('cantidad_vinculo', 'Cantidad que ingresa', { type: 'number', value: '1', attrs: 'min="1" step="1" inputmode="numeric"' })}</div><div id="compra-vinculo-item" class="hidden">${inp('cantidad_vinculo_item', 'Cantidad a sumar al ítem existente', { type: 'number', value: '1', attrs: 'min="1" step="1" inputmode="numeric"' })}</div>` : ''}`,
      onMount: (form) => { if (!admin) toggleCompraVinculo(form); },
      onSubmit: async (fd, form) => {
        const concepto = formVal(fd, 'concepto'), monto = Number(formNum(fd, 'monto') || 0);
        if (!concepto) throw new Error('Ingresa el concepto.'); if (monto <= 0) throw new Error('El monto debe ser mayor a cero.');
        const fp = fd.get('foto_producto'), fb = fd.get('foto_boleta');
        const productoPath = fp && fp.size ? await uploadFile(fp, 'compras/producto') : null;
        const boletaPath = fb && fb.size ? await uploadFile(fb, 'compras/boleta') : null;
        const tipo = admin ? 'Compra directa' : 'Reembolso conserje'; const estado = admin ? 'Pagado' : 'Por pagar';
        const { error } = await sb.from('compras').insert({ tipo, concepto, monto, foto_producto_path: productoPath, foto_boleta_path: boletaPath, estado, registrado_por: uid(), registrado_por_nombre: state.perfil.nombre }); if (error) throw error;
        if (!admin) {
          const vinculo = formVal(fd, 'vinculo') || 'none';
          if (vinculo.startsWith('item:')) {
            const itemId = Number(vinculo.split(':')[1]); const actual = inventario.find((i) => Number(i.id) === itemId);
            const cant = Math.trunc(Number(formNum(fd, 'cantidad_vinculo_item') || (form.elements.cantidad_vinculo?.value) || 0));
            if (actual && cant > 0) { const { error: ei } = await sb.from('inventario').update({ cantidad: Number(actual.cantidad || 0) + cant, estado_reposicion: 'Disponible' }).eq('id', itemId); if (ei) throw ei; await logEvent('Inventario', `Ingreso por reembolso: ${actual.nombre} +${cant}`); }
          } else if (vinculo === 'nuevo') {
            const cant = Math.trunc(Number(formNum(fd, 'cantidad_vinculo') || 0));
            if (cant > 0) { const { error: ei } = await sb.from('inventario').insert({ nombre: concepto, categoria: formVal(fd, 'categoria_nuevo') || CAT_INV[0], cantidad: cant, estado_fisico: 'Bueno', estado_reposicion: 'Disponible', foto_storage_path: productoPath, notas: 'Ingresado desde compra de reembolso.' }); if (ei) throw ei; await logEvent('Inventario', `Ingreso por reembolso: ${concepto} +${cant}`); }
          }
        }
        await logEvent('Compra', `Registró ${tipo}: ${concepto} · ${money(monto)}`); toast(admin ? 'Compra registrada' : 'Reembolso registrado'); await loadAll(); renderPage();
      }
    });
  }
  function toggleCompraVinculo(form) {
    const v = form.elements.vinculo?.value || 'none';
    const nuevo = document.getElementById('compra-vinculo-nuevo'), item = document.getElementById('compra-vinculo-item');
    if (nuevo) nuevo.classList.toggle('hidden', v !== 'nuevo');
    if (item) item.classList.toggle('hidden', !v.startsWith('item:'));
  }
  function openPagoCompraModal(id) {
    const c = (state.data.compras || []).find((x) => Number(x.id) === Number(id)); if (!c) return;
    const puede = esAdmin() || (esConserje() && c.tipo === 'Reembolso conserje'); if (!puede) return;
    const mostrarPagar = esAdmin() && c.estado === 'Por pagar';
    openModal({
      title: mostrarPagar ? 'Registrar pago de compra' : 'Datos de pago', size: 'md', submitText: mostrarPagar ? 'Guardar pago' : 'Guardar datos',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(c.concepto)}</b> · ${money(c.monto)}<div class="text-xs text-secundario mt-1">${esc(compraTipoLabel(c.tipo))} · ${esc(c.estado)} · Registró: ${esc(c.registrado_por_nombre || '—')}</div></div>${inp('voucher', 'Número de voucher', { value: c.voucher || '', placeholder: 'Ej. 123456' })}${inp('numero_operacion', 'Número de operación', { value: c.numero_operacion || '', placeholder: 'Ej. 00987654' })}${mostrarPagar ? chk('pagado', 'Marcar como Pagado', true) : ''}`,
      onSubmit: async (fd, form) => {
        const patch = { voucher: formVal(fd, 'voucher'), numero_operacion: formVal(fd, 'numero_operacion') };
        let pagado = false;
        if (mostrarPagar && formBool(form, 'pagado')) { pagado = true; Object.assign(patch, { estado: 'Pagado', pagado_por_nombre: state.perfil.nombre, fecha_pago: nowIso() }); }
        const { error } = await sb.from('compras').update(patch).eq('id', Number(id)); if (error) throw error;
        await logEvent('Compra', `Actualizó ${c.tipo} #${id}${pagado ? ' → Pagado' : ' (datos de pago)'}`); toast(pagado ? 'Pago registrado' : 'Datos de pago guardados'); await loadAll(); renderPage();
      }
    });
  }

  /* ============================ INCIDENCIAS ============================ */
  function pageIncidencias() {
    const all = incidenciasVisibles(); const f = state.ui.incFilter || 'Todas', q = String(state.ui.incQ || '').toLowerCase();
    const list = all.filter((i) => (f === 'Todas' || i.estado === f) && (!q || `${i.titulo} ${i.depto} ${i.depto_reportante || ''} ${i.reportado_por_nombre || ''}`.toLowerCase().includes(q)));
    const counts = { Todas: all.length, Pendiente: all.filter((i) => i.estado === 'Pendiente').length, 'En revisión': all.filter((i) => i.estado === 'En revisión').length, Resuelto: all.filter((i) => i.estado === 'Resuelto').length };
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openIncidenciaModal()">＋ Reportar incidencia</button>`])}
      ${filterBar(`<div class="flex-1">${chips([['Todas', `Todas (${counts.Todas})`], ['Pendiente', `Pendientes (${counts.Pendiente})`], ['En revisión', `En revisión (${counts['En revisión']})`], ['Resuelto', `Resueltas (${counts.Resuelto})`]], f, 'App.setIncFilter')}</div>${searchInput('inc-q', 'incQ', 'Buscar incidencia…')}`)}
      <p class="text-xs text-secundario px-1">${esAdmin() ? 'Como administrador ves todas las incidencias del edificio y puedes cambiar su estado.' : 'Ves únicamente las incidencias reportadas por ti o por tu departamento.'}${esConserje() ? '' : ' Las fotos no se eliminan.'}</p>
      ${list.length ? `<div class="space-y-3.5">${list.map((i) => {
        const fotos = (state.data.incidencia_fotos || []).filter((f2) => Number(f2.incidencia_id) === Number(i.id)).sort((a, b) => String(b.ts || '').localeCompare(String(a.ts || '')));
        const canAdd = esAdmin() || i.reportado_por === uid() || (myDepto() && i.depto_reportante === myDepto());
        const lugar = i.depto || 'Común';
        return `<article class="card p-4 sm:p-5">
          <div class="flex items-start justify-between gap-3"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(i.estado)}<span class="pill bg-slate-100 text-slate-700">📍 ${esc(lugar)}</span>${i.depto_reportante ? `<span class="pill bg-azulSuave text-primarioOscuro">Reporta Depto. ${esc(i.depto_reportante)}</span>` : ''}</div><h3 class="font-extrabold text-principal text-base sm:text-lg mt-2 leading-snug">${esc(i.titulo)}</h3></div><div class="text-right text-[11px] text-secundario font-semibold shrink-0"><div>📅 ${esc(fmtD(i.fecha))}</div><div>🕒 ${esc(fmtT(i.hora_incidencia) || '—')}</div></div></div>
          <div class="text-xs text-secundario mt-2">Reportó: <b class="text-principal">${esc(i.reportado_por_nombre || '—')}</b> · ${esc(fmtDT(i.fecha))}</div>
          ${fotos.length ? `<div class="grid grid-cols-2 sm:grid-cols-3 gap-2 mt-3">${fotos.map((f2) => `<div class="rounded-xl overflow-hidden">${photoHtml(f2.storage_path, 'w-full h-28 object-cover')}</div>`).join('')}</div>` : ''}
          <div class="flex flex-wrap items-center gap-2 mt-4">
            ${esAdmin() ? `<label class="text-[11px] font-bold text-secundario">Estado:</label><select class="form-input !w-auto !py-1.5 !text-xs font-bold" onchange="App.cambiarEstadoIncidencia(${Number(i.id)}, this.value)">${['Pendiente', 'En revisión', 'Resuelto'].map((e) => `<option value="${e}" ${i.estado === e ? 'selected' : ''}>${e}</option>`).join('')}</select>` : ''}
            ${canAdd ? `<button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs" onclick="App.openFotoIncidenciaModal(${Number(i.id)})">📷 Agregar foto</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('⚠️', 'No hay incidencias', 'Reporta un problema del edificio con título, ubicación, hora y fotos opcionales.')}
    </div>`;
  }
  function setIncFilter(v) { state.ui.incFilter = v; renderPage(); }
  function openIncidenciaModal() {
    if (esConserje()) return;
    openModal({
      title: 'Reportar incidencia', size: 'lg', submitText: 'Reportar',
      html: `${inp('titulo', 'Título', { placeholder: 'Ej. Luminaria apagada en pasillo' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('ubicacion', 'Ubicación', { value: 'Común', placeholder: 'Ej. Común, pasillo piso 3, cochera…' })}${inp('hora', 'Hora de la incidencia', { type: 'time', value: nowHM() })}</div>${fileInp('fotos', 'Fotos (opcional, hasta varias)', { multiple: true, hint: 'Se guardan en el bucket privado y no se eliminan.' })}`,
      onSubmit: async (fd) => {
        const titulo = formVal(fd, 'titulo'), lugar = formVal(fd, 'ubicacion') || 'Común', hora = formVal(fd, 'hora');
        if (!titulo) throw new Error('Ingresa un título para la incidencia.'); if (!hora) throw new Error('Indica la hora de la incidencia.');
        const { data: created, error } = await sb.from('incidencias').insert({ titulo, depto: lugar, reportado_por: uid(), reportado_por_nombre: state.perfil.nombre, hora_incidencia: hora, depto_reportante: myDepto() || '' }).select('id').single();
        if (error) throw error;
        const files = Array.from(fd.getAll('fotos') || []).filter((f) => f && f.size);
        let subidas = 0, fallidas = 0;
        for (const file of files) {
          try { const p = await uploadFile(file, `incidencias/${created.id}`); if (!p) continue; const { error: ef } = await sb.from('incidencia_fotos').insert({ incidencia_id: created.id, storage_path: p, ts: nowIso(), subido_por: uid(), subido_por_nombre: state.perfil.nombre }); if (ef) throw ef; subidas++; } catch (e) { console.warn('foto incidencia', e); fallidas++; }
        }
        await logEvent('Incidencia', `Reportó incidencia: ${titulo} (${lugar}) a las ${hora}${subidas ? ` con ${subidas} foto(s)` : ''}${fallidas ? ` (${fallidas} foto(s) no se pudieron subir)` : ''}`);
        toast(fallidas ? `Incidencia reportada (${fallidas} foto(s) no se pudieron subir)` : 'Incidencia reportada', fallidas ? 'warn' : 'ok'); await loadAll(); renderPage();
      }
    });
  }
  function openFotoIncidenciaModal(id) {
    const i = (state.data.incidencias || []).find((x) => Number(x.id) === Number(id)); if (!i) return;
    openModal({
      title: 'Agregar fotos a la incidencia', size: 'sm', submitText: 'Subir fotos',
      html: `<div class="rounded-2xl bg-slate-50 p-3 text-sm"><b class="text-principal">${esc(i.titulo)}</b><div class="text-xs text-secundario mt-1">Las fotos existentes no se eliminan.</div></div>${fileInp('fotos', 'Selecciona una o más fotos', { multiple: true })}`,
      onSubmit: async (fd) => {
        const files = Array.from(fd.getAll('fotos') || []).filter((f) => f && f.size); if (!files.length) throw new Error('Selecciona al menos una foto.');
        let subidas = 0;
        for (const file of files) { const p = await uploadFile(file, `incidencias/${i.id}`); const { error } = await sb.from('incidencia_fotos').insert({ incidencia_id: Number(i.id), storage_path: p, ts: nowIso(), subido_por: uid(), subido_por_nombre: state.perfil.nombre }); if (error) throw error; subidas++; }
        await logEvent('Incidencia', `Agregó ${subidas} foto(s) a incidencia: ${i.titulo}`); toast('Foto(s) agregada(s)'); await loadAll(); renderPage();
      }
    });
  }
  async function cambiarEstadoIncidencia(id, estado) {
    if (!esAdmin()) return;
    const i = (state.data.incidencias || []).find((x) => Number(x.id) === Number(id)); if (!i) return;
    if (i.estado === estado) return;
    try {
      const { error } = await sb.from('incidencias').update({ estado }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Incidencia', `${i.estado} → ${estado}: ${i.titulo} · Depto. ${i.depto || i.depto_reportante || 'Común'}`);
      toast('Estado actualizado a ' + estado); await loadAll(); renderPage();
    } catch (e) { console.error(e); toast(e.message || 'No se pudo cambiar el estado', 'error'); }
  }

  /* ============================ DAÑOS Y REPARACIONES ============================ */
  function pageDanos() {
    const all = byIdDesc(state.data.reporte_danos_reparaciones); const f = state.ui.danoFilter || 'Todos';
    const list = all.filter((d) => f === 'Todos' || d.estado === f);
    return `<div class="space-y-4">
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openDanoModal()">＋ Reportar daño con foto</button>`]) : ''}
      ${filterBar(`<div class="flex-1">${chips([['Todos', `Todos (${all.length})`], ['Reportado', `Reportados (${all.filter((d) => d.estado === 'Reportado').length})`], ['Reparado', `Reparados (${all.filter((d) => d.estado === 'Reparado').length})`]], f, 'App.setDanoFilter')}</div>`)}
      <p class="text-xs text-secundario px-1">${esConserje() ? 'Reporta luminarias u objetos averiados con foto obligatoria. Administración marca la reparación.' : 'Revisa los daños reportados por conserjería y marca como reparados los que ya fueron atendidos.'}</p>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((d) => `<article class="card overflow-hidden flex flex-col">${d.foto_storage_path ? `<div class="w-full">${photoHtml(d.foto_storage_path, 'w-full h-44 object-cover', 'Foto del daño')}</div>` : ''}<div class="p-4 flex flex-col gap-2.5 flex-1"><div class="flex items-start justify-between gap-2"><div><div class="flex items-center gap-2 flex-wrap">${pill(d.estado)}</div><h3 class="font-extrabold text-principal text-base mt-1.5">${esc(d.objeto)}</h3><div class="text-xs text-secundario font-semibold">📍 ${esc(d.ubicacion)}</div></div></div>${d.descripcion ? `<p class="text-sm text-principal/85 leading-relaxed">${esc(d.descripcion)}</p>` : ''}<div class="text-[11px] text-secundario space-y-0.5"><div>Reportó: ${esc(d.reportado_por_nombre || '—')} · ${esc(fmtDT(d.fecha_reporte || d.creado))}</div>${d.estado === 'Reparado' ? `<div class="text-exito font-semibold">✓ Reparado por ${esc(d.reparado_por_nombre || '—')} · ${esc(fmtDT(d.fecha_reparacion))}</div>` : ''}</div>${esAdmin() && d.estado === 'Reportado' ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs self-start mt-1" onclick="App.marcarDanoReparado(${Number(d.id)})">✓ Marcar como reparado</button>` : ''}</div></article>`).join('')}</div>` : emptyState('💡', 'No hay daños registrados', esConserje() ? 'Reporta el primer objeto o luminaria averiada con su foto.' : 'Cuando conserjería reporte un daño aparecerá aquí.')}
    </div>`;
  }
  function setDanoFilter(v) { state.ui.danoFilter = v; renderPage(); }
  function openDanoModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Reportar daño o luminaria averiada', size: 'lg', submitText: 'Reportar daño',
      html: `${inp('objeto', 'Objeto o luminaria', { placeholder: 'Ej. Luminaria pasillo piso 2' })}${inp('ubicacion', 'Ubicación', { placeholder: 'Ej. Pasillo piso 2, cochera, lobby…' })}${ta('descripcion', 'Descripción', { placeholder: 'Detalle del daño (opcional)' })}${fileInp('foto', 'Foto del daño (obligatoria)', { hint: 'La foto es obligatoria para respaldar el reporte.' })}`,
      onSubmit: async (fd) => {
        const objeto = formVal(fd, 'objeto'), ubicacion = formVal(fd, 'ubicacion'), foto = fd.get('foto');
        if (!objeto) throw new Error('Ingresa el objeto o luminaria.'); if (!ubicacion) throw new Error('Ingresa la ubicación.'); if (!foto || !foto.size) throw new Error('La foto del daño es obligatoria.');
        const path = await uploadFile(foto, 'danos');
        const { error } = await sb.from('reporte_danos_reparaciones').insert({ objeto, ubicacion, descripcion: formVal(fd, 'descripcion'), foto_storage_path: path, estado: 'Reportado', reportado_por: uid(), reportado_por_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Daños', `Reportó daño: ${objeto} (${ubicacion}) con foto`); toast('Daño reportado'); await loadAll(); renderPage();
      }
    });
  }
  function marcarDanoReparado(id) {
    const d = (state.data.reporte_danos_reparaciones || []).find((x) => Number(x.id) === Number(id)); if (!d || !esAdmin()) return;
    confirmModal('Marcar daño como reparado', `¿Confirmas que “${d.objeto}” (${d.ubicacion}) ya fue reparado?`, async () => {
      const { error } = await sb.from('reporte_danos_reparaciones').update({ estado: 'Reparado', fecha_reparacion: nowIso(), reparado_por: uid(), reparado_por_nombre: state.perfil.nombre }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Daños', `Marcó como REPARADO: ${d.objeto} (${d.ubicacion})`); toast('Daño marcado como reparado'); await loadAll(); renderPage();
    }, 'Marcar reparado', false);
  }

  /* ============================ MANTENIMIENTOS TÉCNICOS ============================ */
  const MANT_LABEL = Object.fromEntries(MANT_TECNICOS.map((m) => [m[1], m[2]]));
  const MANT_CAT = Object.fromEntries(MANT_TECNICOS.map((m) => [m[1], m[0]]));
  function mantLabel(s) { return MANT_LABEL[s] || s; }
  function pageMantTecnicos() {
    const hist = (state.data.mantenimientos_detalle || []).slice().sort((a, b) => String(b.fecha || '').localeCompare(String(a.fecha || '')) || Number(b.id) - Number(a.id));
    const mes = currentMonth(); const ext = alertaExtintor();
    const totalMes = hist.filter((h) => String(h.fecha || '').startsWith(mes)).length;
    const cats = [...new Set(MANT_TECNICOS.map((m) => m[0]))];
    const counts = {}; hist.forEach((h) => { counts[h.servicio] = (counts[h.servicio] || 0) + 1; });
    const countsMes = {}; hist.filter((h) => String(h.fecha || '').startsWith(mes)).forEach((h) => { countsMes[h.servicio] = (countsMes[h.servicio] || 0) + 1; });
    return `<div class="space-y-4">
      ${esAdmin() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.exportMantTecnicosCSV()">⬇ Exportar CSV</button>`]) : ''}
      ${ext ? `<div class="rounded-2xl ${ext.dias < 0 ? 'bg-errorFondo border-error/20' : 'bg-pendienteFondo border-amber-300/40'} border p-4 flex items-start gap-3"><span class="text-2xl">🧯</span><div><div class="font-extrabold ${ext.dias < 0 ? 'text-error' : 'text-pendiente'}">⚠ Alerta de extintores</div><div class="text-sm font-bold text-principal mt-0.5">Próxima recarga: ${esc(fmtD(ext.proxima_recarga))} · ${esc(ext.detalle || 'Extintor')}</div><div class="text-xs text-secundario mt-0.5">${ext.dias < 0 ? `La recarga está vencida hace ${Math.abs(ext.dias)} día(s).` : 'La recarga vence dentro de los próximos 30 días.'}</div></div></div>` : ''}
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold">🛠️ ${esConserje() ? 'Registra visitas técnicas por servicio. El contador mensual queda disponible para el reporte a administración.' : 'Reporte de visitas técnicas y contador mensual por servicio enviado por conserjería. Solo lectura.'}</div>
      <div class="flex items-center justify-between px-1"><h2 class="text-sm font-extrabold text-principal">Catálogo de servicios · visitas de ${esc(mes)}</h2><span class="pill bg-slate-900 text-white">${totalMes} este mes</span></div>
      ${cats.map((cat) => { const items = MANT_TECNICOS.filter((m) => m[0] === cat); return `<section class="card p-4"><h3 class="text-xs font-extrabold uppercase tracking-wide text-secundario mb-2.5">${esc(cat)}</h3><div class="grid md:grid-cols-2 gap-2.5">${items.map(([, servicio, label]) => { const cm = countsMes[servicio] || 0, ct = counts[servicio] || 0; const body = `<div class="flex items-start justify-between gap-2"><div class="min-w-0"><div class="text-[13px] font-bold text-principal leading-snug">${esc(label)}</div><div class="text-[11px] text-secundario mt-1">Visitas este mes: <b class="${cm ? 'text-primario' : ''}">${cm}</b> · Total: ${ct}</div></div><span class="text-[10px] font-bold text-secundario shrink-0">${esConserje() ? 'Registrar →' : 'Solo lectura'}</span></div>`; return esConserje() ? `<button type="button" class="rounded-2xl border border-borde bg-slate-50/60 p-3 text-left hover:bg-azulSuave/70 transition" onclick="App.openMantTecnicoModal('${esc(servicio)}')">${body}</button>` : `<div class="rounded-2xl border border-borde bg-slate-50/60 p-3">${body}</div>`; }).join('')}</div></section>`; }).join('')}
      <section><div class="flex items-center justify-between px-1 mb-2"><h2 class="text-sm font-extrabold text-principal">Historial de visitas técnicas (${hist.length})</h2>${hist.length ? `<span class="text-[11px] text-secundario font-semibold">${totalMes} este mes</span>` : ''}</div>
      ${hist.length ? `<div class="space-y-2.5">${hist.map((h) => `<div class="card p-4"><div class="flex items-start justify-between gap-3"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(MANT_CAT[h.servicio] || h.categoria || 'Servicio', 'blue')}${h.servicio === 'EXTINTORES_RECARGA' && h.proxima_recarga ? pill('Próx. recarga ' + fmtD(h.proxima_recarga), daysUntil(h.proxima_recarga) <= 30 ? 'amber' : 'slate') : ''}</div><div class="font-bold text-principal text-sm mt-1.5">${esc(mantLabel(h.servicio))}</div>${h.detalle ? `<div class="text-xs text-secundario mt-1 leading-relaxed whitespace-pre-wrap">${esc(h.detalle)}</div>` : ''}<div class="text-[11px] text-secundario mt-1.5">📅 ${esc(fmtD(h.fecha))} · Registró: ${esc(h.registrado_por_nombre || '—')}${h.creado ? ' · ' + esc(fmtDT(h.creado)) : ''}</div></div></div></div>`).join('')}</div>` : `<div class="card p-6 text-center text-sm text-secundario">Aún no hay visitas técnicas registradas.</div>`}</section>
    </div>`;
  }
  function openMantTecnicoModal(servicio) {
    if (!esConserje()) return;
    const meta = MANT_TECNICOS.find((m) => m[1] === servicio); if (!meta) return;
    const [cat, , label] = meta; let extra = '';
    if (servicio === 'CAMARAS_VIGILANCIA') {
      extra = `<div class="rounded-2xl bg-slate-50 p-3.5"><div class="text-xs font-extrabold text-secundario uppercase tracking-wide mb-2.5">Estado por cámara y DVR</div><div class="grid grid-cols-1 sm:grid-cols-2 gap-2.5">${CAMARAS.map((c, idx) => `<label class="flex items-center justify-between gap-2 bg-white rounded-xl border border-borde px-3 py-2"><span class="text-xs font-bold text-principal">${esc(c)}</span><select class="form-input !w-auto !py-1 !text-xs" name="cam_${idx}">${ESTADOS_CAMARA.map((e) => `<option value="${esc(e)}" ${e === 'OK' ? 'selected' : ''}>${esc(e)}</option>`).join('')}</select></label>`).join('')}</div></div>`;
    } else if (servicio === 'EXTINTORES_RECARGA') {
      extra = `${ta('detalle', 'Detalle de extintores (obligatorio)', { placeholder: 'Tipo de extintor (PQS ABC, CO2, Agua, Espuma, Clase K), cantidad y observaciones…' })}${inp('proxima_recarga', 'Próxima recarga (obligatoria)', { type: 'date' })}`;
    } else {
      extra = `${ta('detalle', 'Detalle de la visita', { placeholder: 'Trabajo realizado, observaciones, repuestos… (opcional)' })}`;
    }
    openModal({
      title: 'Registrar visita técnica', size: servicio === 'CAMARAS_VIGILANCIA' ? 'xl' : 'lg', submitText: 'Registrar visita',
      html: `<div class="rounded-2xl bg-azulSuave/70 p-3.5"><div class="text-[10px] font-extrabold uppercase tracking-wide text-primarioOscuro">${esc(cat)}</div><div class="text-sm font-extrabold text-principal mt-0.5">${esc(label)}</div></div>${inp('fecha', 'Fecha de la visita', { type: 'date', value: todayISO() })}${extra}`,
      onSubmit: async (fd, form) => {
        const fecha = formVal(fd, 'fecha') || todayISO(); let detalle = formVal(fd, 'detalle'); let proxima = null;
        if (servicio === 'EXTINTORES_RECARGA') { if (!detalle) throw new Error('Ingresa el detalle de los extintores.'); proxima = formVal(fd, 'proxima_recarga'); if (!proxima) throw new Error('Indica la próxima fecha de recarga.'); }
        if (servicio === 'CAMARAS_VIGILANCIA') { detalle = CAMARAS.map((c, idx) => `${c}: ${form.elements['cam_' + idx]?.value || 'No aplica'}`).join(' · '); }
        const { error } = await sb.from('mantenimientos_detalle').insert({ categoria: cat, servicio, detalle, fecha, proxima_recarga: proxima, registrado_por: uid(), registrado_por_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Mantenimientos', `Registró visita técnica: ${servicio} (${fecha})`); toast('Visita técnica registrada'); await loadAll(); renderPage();
      }
    });
  }
  function exportMantTecnicosCSV() {
    const hist = (state.data.mantenimientos_detalle || []).slice().sort((a, b) => Number(b.id) - Number(a.id));
    if (!hist.length) return toast('No hay visitas técnicas para exportar.', 'warn');
    downloadCSV('mantenimientos_tecnicos_la_mar_2020.csv', ['ID', 'Categoría', 'Servicio', 'Detalle', 'Fecha', 'Próxima recarga', 'Registrado por'], hist.map((h) => [h.id, h.categoria || MANT_CAT[h.servicio] || '', mantLabel(h.servicio), h.detalle || '', fmtD(h.fecha), h.proxima_recarga ? fmtD(h.proxima_recarga) : '', h.registrado_por_nombre || '']));
  }

  /* ============================ DIRECTORIO Y SERVICIOS ============================ */
  const RUBRO_LABEL = Object.fromEntries(RUBROS.map(([k, l]) => [k, l]));
  function pageDirectorio() {
    const sub = state.ui.dirSub || 'directorio';
    const tabs = `<div class="flex gap-2 mb-4">${chips([['directorio', '🏪 Directorio'], ['solicitudes', `🛠️ Solicitudes (${solicitudesServicioVisibles().length})`]], sub, 'App.setDirSub')}</div>`;
    if (sub === 'solicitudes') return `<div class="space-y-4">${tabs}${solicitudesSub()}</div>`;
    const all = (state.data.directorio || []).slice().sort((a, b) => String(a.nombre || '').localeCompare(String(b.nombre || ''), 'es'));
    const tf = state.ui.dirTipo || 'Todos', q = String(state.ui.dirQ || '').toLowerCase();
    const list = all.filter((d) => (tf === 'Todos' || d.tipo === tf) && (!q || `${d.nombre} ${d.categoria} ${d.rubro || ''} ${d.direccion || ''} ${d.notas || ''}`.toLowerCase().includes(q)));
    return `<div class="space-y-4">${tabs}
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openDirectorioModal()">＋ Agregar contacto</button>`]) : ''}
      ${filterBar(`<div class="flex-1">${chips([['Todos', 'Todos'], ['Local / delivery', 'Locales / delivery'], ['Servicio del hogar', 'Servicios del hogar']], tf, 'App.setDirTipo')}</div>${searchInput('dir-q', 'dirQ', 'Buscar contacto, rubro, dirección…')}`)}
      <p class="text-xs text-secundario px-1">${esConserje() ? 'Gestiona locales, delivery y servicios del hogar. Los locales con coordenadas aparecen en el Plano comercial.' : 'Directorio de locales, delivery y servicios del hogar de Punta Hermosa. Puedes solicitar servicios del hogar directamente.'}</p>
      ${list.length ? `<div class="grid sm:grid-cols-2 xl:grid-cols-3 gap-3.5">${list.map((d) => {
        const numWa = d.whatsapp || d.telefono; const esServicio = d.tipo === 'Servicio del hogar';
        return `<article class="card p-4 flex flex-col gap-2.5 ${d.activo === false ? 'opacity-60' : ''}">
          ${d.foto_url ? `<div class="w-full h-36 rounded-2xl overflow-hidden">${photoHtml(d.foto_url, 'w-full h-full object-cover', d.nombre)}</div>` : ''}
          <div class="flex items-start justify-between gap-2"><div class="flex items-start gap-2.5 min-w-0"><span class="w-10 h-10 rounded-2xl bg-azulSuave grid place-items-center text-lg shrink-0">${esServicio ? '🛠️' : '🏪'}</span><div class="min-w-0"><h3 class="font-extrabold text-principal text-sm leading-snug">${esc(d.nombre)}</h3><div class="flex items-center gap-1.5 flex-wrap mt-1">${pill(d.tipo, esServicio ? 'violet' : 'blue')}<span class="pill bg-slate-100 text-slate-600">${esc(d.categoria || '—')}</span>${d.activo === false ? pill('Inactivo', 'red') : ''}</div></div></div></div>
          ${d.rubro && RUBRO_LABEL[d.rubro] ? `<div class="text-[11px] font-bold text-primarioOscuro">📍 ${esc(RUBRO_LABEL[d.rubro])}</div>` : ''}
          <div class="text-xs text-secundario space-y-1 leading-relaxed">
            ${d.telefono ? `<div>📞 <a class="font-bold text-principal" href="tel:${esc(d.telefono)}">${esc(d.telefono)}</a></div>` : ''}
            ${d.whatsapp ? `<div>💬 WhatsApp: <b class="text-principal">${esc(d.whatsapp)}</b></div>` : ''}
            ${d.direccion ? `<div>📍 ${esc(d.direccion)}</div>` : ''}
            ${d.notas ? `<div class="italic">${esc(d.notas)}</div>` : ''}
          </div>
          <div class="flex flex-wrap gap-2 mt-auto pt-1">
            ${d.telefono ? `<a class="btn-ghost !py-2 !px-3 !text-xs" href="tel:${esc(d.telefono)}">📞 Llamar</a>` : ''}
            ${numWa ? `<a class="btn-wa !py-2 !px-3 !text-xs" target="_blank" rel="noopener" href="${esc(waLink(numWa, `Hola, te contacto desde La Mar 2020.`))}">💬 WhatsApp</a>` : ''}
            ${!esConserje() && esServicio ? `<button type="button" class="btn-soft !py-2 !px-3 !text-xs" onclick="App.openSolicitudServicioModal(${Number(d.id)})">Solicitar servicio</button>` : ''}
            ${esConserje() ? `<button type="button" class="btn-ghost !py-2 !px-3 !text-xs" onclick="App.openDirectorioModal(${Number(d.id)})">✏️ Editar</button><button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarDirectorio(${Number(d.id)})">Eliminar</button>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('🏪', 'Sin contactos en el directorio', esConserje() ? 'Agrega el primer local, delivery o servicio del hogar.' : 'Aún no hay contactos registrados en esta categoría.')}
    </div>`;
  }
  function setDirSub(v) { state.ui.dirSub = v; renderPage(); }
  function setDirTipo(v) { state.ui.dirTipo = v; renderPage(); }
  function openDirectorioModal(id) {
    if (!esConserje()) return;
    const d = id ? (state.data.directorio || []).find((x) => Number(x.id) === Number(id)) : null;
    const catActual = d?.categoria || CAT_LOCAL[0];
    const catOpts = `<optgroup label="Local / delivery">${CAT_LOCAL.map((c) => `<option value="${esc(c)}" ${catActual === c ? 'selected' : ''}>${esc(c)}</option>`).join('')}</optgroup><optgroup label="Servicio del hogar">${CAT_SERVICIO.map((c) => `<option value="${esc(c)}" ${catActual === c ? 'selected' : ''}>${esc(c)}</option>`).join('')}</optgroup>`;
    openModal({
      title: d ? 'Editar contacto del directorio' : 'Agregar contacto al directorio', size: 'lg', submitText: d ? 'Guardar cambios' : 'Agregar contacto',
      html: `${inp('nombre', 'Nombre', { value: d?.nombre || '', placeholder: 'Ej. Restaurante El Muelle' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${sel('tipo', 'Tipo', [['Local / delivery', 'Local / delivery'], ['Servicio del hogar', 'Servicio del hogar']], d?.tipo || 'Local / delivery')}<label class="block"><span class="form-label">Categoría</span><select class="form-input" name="categoria">${catOpts}</select></label></div>${sel('rubro', 'Rubro (para filtros del plano comercial)', [['', 'Sin rubro'], ...RUBROS.map(([k, l]) => [k, l])], d?.rubro || '')}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('telefono', 'Teléfono', { value: d?.telefono || '', placeholder: '999 999 999' })}${inp('whatsapp', 'WhatsApp', { value: d?.whatsapp || '', placeholder: '999 999 999' })}</div>${inp('direccion', 'Dirección', { value: d?.direccion || '', placeholder: 'Av. / calle y referencia' })}${ta('notas', 'Notas', { value: d?.notas || '', placeholder: 'Horario, especialidad, delivery…' })}${inp('coords_google', 'Pegar coordenadas de Google Maps', { placeholder: '-12.333512, -76.824589 o enlace con @lat,lng', attrs: 'autocomplete="off"', hint: 'Pega aquí las coordenadas o el enlace de Google Maps y se completarán Latitud y Longitud automáticamente.' })}${mapPickerHtml()}<div class="grid grid-cols-2 gap-3">${inp('latitud', 'Latitud (opcional)', { type: 'text', value: d?.latitud ?? '', placeholder: '-12.3335', attrs: 'inputmode="decimal" autocomplete="off"' })}${inp('longitud', 'Longitud (opcional)', { type: 'text', value: d?.longitud ?? '', placeholder: '-76.8245', attrs: 'inputmode="decimal" autocomplete="off"' })}</div>${fld('Foto del local (opcional)', `<input class="form-input" type="file" name="foto" accept="image/*">`, d?.foto_url ? 'Ya tiene una foto guardada; elige otra para reemplazarla.' : 'Puedes tomarla con la cámara o elegir una imagen de la galería.')}${d?.foto_url ? `<div class="w-full h-36 rounded-2xl overflow-hidden">${photoHtml(d.foto_url, 'w-full h-full object-cover', d.nombre)}</div>` : ''}<p class="text-[11px] text-secundario">💡 También puedes tocar el mapa en <b>Plano comercial</b> para crear un local con coordenadas.</p>${chk('activo', 'Contacto activo', d ? d.activo !== false : true)}`,
      onMount: (form) => { wireCoordsGoogle(form); wireMapPicker(form); },
      onSubmit: async (fd, form) => {
        const nombre = formVal(fd, 'nombre'), categoria = formVal(fd, 'categoria'), tipo = formVal(fd, 'tipo');
        if (!nombre) throw new Error('Ingresa el nombre del contacto.'); if (!categoria) throw new Error('Selecciona una categoría.');
        const lat = formCoord(fd, 'latitud'), lng = formCoord(fd, 'longitud');
        if ((lat == null) !== (lng == null)) throw new Error('Ingresa latitud y longitud juntas, o deja ambas vacías.');
        if (lat != null && (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180)) throw new Error('Las coordenadas no son válidas.');
        let fotoUrl = d?.foto_url || null;
        const fotoFile = fd.get('foto');
        if (fotoFile && fotoFile.size) { toast('Optimizando y subiendo foto…', 'warn'); fotoUrl = await subirFotoDirectorio(fotoFile); }
        const data = { nombre, categoria, telefono: formVal(fd, 'telefono'), whatsapp: formVal(fd, 'whatsapp'), direccion: formVal(fd, 'direccion'), notas: formVal(fd, 'notas'), tipo, activo: formBool(form, 'activo'), rubro: formVal(fd, 'rubro'), latitud: lat, longitud: lng, foto_url: fotoUrl };
        const q = d ? sb.from('directorio').update(data).eq('id', Number(d.id)) : sb.from('directorio').insert(data); const { error } = await q; if (error) throw error;
        await logEvent('Directorio', `Guardó contacto: ${nombre} (${tipo})`); toast(d ? 'Contacto actualizado' : 'Contacto agregado'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarDirectorio(id) {
    const d = (state.data.directorio || []).find((x) => Number(x.id) === Number(id)); if (!d || !esConserje()) return;
    confirmModal('Eliminar contacto', `¿Eliminar “${d.nombre}” del directorio? Esta acción no se puede deshacer.`, async () => {
      const { error } = await sb.from('directorio').delete().eq('id', Number(id)); if (error) throw error;
      await logEvent('Directorio', `Eliminó contacto: ${d.nombre}`); toast('Contacto eliminado'); await loadAll(); renderPage();
    }, 'Eliminar');
  }
  function solicitudesSub() {
    const all = solicitudesServicioVisibles(); const f = state.ui.solFilter || 'Todas';
    const estados = ['Pendiente de contacto', 'En coordinación', 'Programado', 'Finalizado']; const list = all.filter((s) => f === 'Todas' || s.estado === f);
    return `<div class="space-y-4">
      ${!esConserje() ? `<div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold">Para solicitar un servicio, ve a la pestaña <b>Directorio</b>, busca un contacto de tipo “Servicio del hogar” y pulsa <b>Solicitar servicio</b>.</div>` : `<div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold">Como conserjería ves todas las solicitudes de servicio de los residentes y puedes actualizar su estado.</div>`}
      ${filterBar(chips([['Todas', `Todas (${all.length})`], ...estados.map((e) => [e, e])], f, 'App.setSolFilter'))}
      ${list.length ? `<div class="space-y-3">${list.map((s) => `<article class="card p-4"><div class="flex items-start justify-between gap-3"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap">${pill(s.estado)}${deptoBadge(s.depto)}</div><h3 class="font-extrabold text-principal text-sm sm:text-base mt-1.5">${esc(s.servicio_nombre)}</h3><p class="text-xs text-principal/80 mt-1 leading-relaxed whitespace-pre-wrap">${esc(s.detalle || '')}</p><div class="text-[11px] text-secundario mt-1.5">📅 ${esc(fmtDT(s.fecha))}${s.actualizado ? ` · Actualizado ${esc(fmtDT(s.actualizado))}` : ''}</div></div>${esConserje() ? `<select class="form-input !w-auto !py-1.5 !text-xs font-bold shrink-0" onchange="App.cambiarEstadoSolicitud(${Number(s.id)}, this.value)">${estados.map((e) => `<option value="${e}" ${s.estado === e ? 'selected' : ''}>${e}</option>`).join('')}</select>` : ''}</div></article>`).join('')}</div>` : emptyState('🛠️', 'No hay solicitudes de servicio', esConserje() ? 'Cuando un residente solicite un servicio del hogar aparecerá aquí.' : 'Solicita un servicio desde la pestaña Directorio.')}
    </div>`;
  }
  function setSolFilter(v) { state.ui.solFilter = v; renderPage(); }
  function openSolicitudServicioModal(servicioId) {
    if (esConserje()) return;
    const s = (state.data.directorio || []).find((x) => Number(x.id) === Number(servicioId)); if (!s) return;
    const deptoField = esAdmin() ? sel('depto', 'Departamento solicitante', deptoOptions(), '', { hint: 'Como administrador debes indicar el departamento.' }) : `<div class="rounded-xl bg-azulSuave px-3.5 py-2.5 text-sm font-bold text-primarioOscuro">Depto. ${esc(myDepto() || '—')}</div>`;
    openModal({
      title: 'Solicitar servicio', size: 'md', submitText: 'Enviar solicitud',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(s.nombre)}</b><div class="text-xs text-secundario mt-0.5">${esc(s.categoria || '')}${s.telefono ? ' · ' + esc(s.telefono) : ''}</div></div>${deptoField}${ta('detalle', 'Detalle del servicio requerido', { placeholder: 'Describe qué necesitas, dirección y horario preferido…' })}<p class="text-[11px] text-secundario">Conserjería revisará la solicitud y coordinará la atención.</p>`,
      onSubmit: async (fd) => {
        const detalle = formVal(fd, 'detalle'); const depto = esAdmin() ? formVal(fd, 'depto') : myDepto();
        if (!depto) throw new Error('No tienes un departamento asignado.'); if (!detalle) throw new Error('Describe el servicio que necesitas.');
        const { error } = await sb.from('solicitudes_servicio').insert({ servicio_id: Number(servicioId), servicio_nombre: s.nombre, depto, detalle, estado: 'Pendiente de contacto' }); if (error) throw error;
        await logEvent('Servicio', `Solicitó ${s.nombre} para Depto. ${depto}`); toast('Solicitud de servicio enviada'); state.ui.dirSub = 'solicitudes'; state.ui.solFilter = 'Todas'; await loadAll(); renderPage();
      }
    });
  }
  async function cambiarEstadoSolicitud(id, estado) {
    if (!esConserje()) return;
    const s = (state.data.solicitudes_servicio || []).find((x) => Number(x.id) === Number(id)); if (!s || s.estado === estado) return;
    try {
      const { error } = await sb.from('solicitudes_servicio').update({ estado, actualizado: nowIso() }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Servicio', `Solicitud #${id} (${s.servicio_nombre}) → ${estado}`); toast('Estado de solicitud actualizado'); await loadAll(); renderPage();
    } catch (e) { console.error(e); toast(e.message || 'No se pudo actualizar la solicitud', 'error'); renderPage(); }
  }

  /* ============================ TELÉFONOS DE EMERGENCIA ============================ */
  function pageEmergencias() {
    const all = (state.data.telefonos_emergencia || []).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0) || Number(a.id) - Number(b.id));
    const cats = [...new Set([...CAT_EMERGENCIA, ...all.map((t) => t.categoria || 'Emergencia')])];
    const iconCat = { Emergencia: '🚑', Servicios: '🛠️', Edificio: '🏢' };
    return `<div class="space-y-4">
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openEmergenciaModal()">＋ Agregar teléfono</button>`]) : ''}
      <div class="rounded-2xl bg-errorFondo border border-error/15 p-4 text-xs text-error font-semibold leading-relaxed">🚨 Ante una emergencia grave llama primero a los números de abajo. Si ocurre dentro del edificio, avisa también a conserjería.</div>
      ${all.length ? cats.map((cat) => { const items = all.filter((t) => (t.categoria || 'Emergencia') === cat); if (!items.length) return ''; return `<section><h2 class="text-sm font-extrabold text-principal mb-2 px-1 flex items-center gap-2">${iconCat[cat] || '📞'} ${esc(cat)}</h2><div class="grid sm:grid-cols-2 gap-3">${items.map((t) => `<article class="card p-4 flex flex-col gap-2.5"><div class="flex items-start justify-between gap-2"><div><div class="font-extrabold text-principal text-sm">${esc(t.nombre)}</div><a href="tel:${esc(t.telefono)}" class="text-lg font-black text-primarioOscuro tracking-wide">${esc(t.telefono)}</a></div>${pill(t.categoria || 'Emergencia', cat === 'Emergencia' ? 'red' : cat === 'Servicios' ? 'amber' : 'blue')}</div>${t.notas ? `<div class="text-xs text-secundario leading-relaxed">${esc(t.notas)}</div>` : ''}<div class="flex flex-wrap gap-2 mt-auto"><a class="btn-ghost !py-2 !px-3 !text-xs" href="tel:${esc(t.telefono)}">📞 Llamar</a><a class="btn-wa !py-2 !px-3 !text-xs" target="_blank" rel="noopener" href="${esc(waLink(t.telefono, 'Hola, te contacto desde La Mar 2020.'))}">💬 WhatsApp</a>${esConserje() ? `<button type="button" class="btn-ghost !py-2 !px-3 !text-xs" onclick="App.openEmergenciaModal(${Number(t.id)})">✏️ Editar</button><button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarEmergencia(${Number(t.id)})">Eliminar</button>` : ''}</div></article>`).join('')}</div></section>`; }).join('') : emptyState('🚨', 'Sin teléfonos de emergencia', esConserje() ? 'Agrega los contactos de emergencia, servicios y del edificio.' : 'Aún no hay teléfonos registrados.')}
    </div>`;
  }
  function openEmergenciaModal(id) {
    if (!esConserje()) return;
    const t = id ? (state.data.telefonos_emergencia || []).find((x) => Number(x.id) === Number(id)) : null;
    openModal({
      title: t ? 'Editar teléfono de emergencia' : 'Agregar teléfono de emergencia', size: 'md', submitText: t ? 'Guardar cambios' : 'Agregar teléfono',
      html: `${inp('nombre', 'Nombre', { value: t?.nombre || '', placeholder: 'Ej. Central de Emergencias' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('telefono', 'Teléfono', { value: t?.telefono || '', placeholder: '105 / 999 999 999' })}${sel('categoria', 'Categoría', CAT_EMERGENCIA, t?.categoria || 'Emergencia')}</div>${ta('notas', 'Notas', { value: t?.notas || '', placeholder: 'Horario, cobertura, indicaciones…' })}${inp('orden', 'Orden de visualización', { type: 'number', value: t?.orden ?? 0, placeholder: '0 = al final', attrs: 'min="0" step="1"' })}`,
      onSubmit: async (fd) => {
        const nombre = formVal(fd, 'nombre'), telefono = formVal(fd, 'telefono');
        if (!nombre) throw new Error('Ingresa el nombre.'); if (!telefono) throw new Error('Ingresa el teléfono.');
        let orden = Math.trunc(Number(formNum(fd, 'orden') || 0)); if (orden <= 0) orden = ((state.data.telefonos_emergencia || []).reduce((m, x) => Math.max(m, Number(x.orden || 0)), 0)) + 1;
        const data = { nombre, telefono, categoria: formVal(fd, 'categoria') || 'Emergencia', notas: formVal(fd, 'notas'), orden };
        const { error } = t ? await sb.from('telefonos_emergencia').update(data).eq('id', Number(t.id)) : await sb.from('telefonos_emergencia').insert(data); if (error) throw error;
        await logEvent('Emergencias', `Guardó teléfono: ${nombre}`); toast(t ? 'Teléfono actualizado' : 'Teléfono agregado'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarEmergencia(id) {
    const t = (state.data.telefonos_emergencia || []).find((x) => Number(x.id) === Number(id)); if (!t || !esConserje()) return;
    confirmModal('Eliminar teléfono', `¿Eliminar “${t.nombre}” de los teléfonos de emergencia?`, async () => {
      const { error } = await sb.from('telefonos_emergencia').delete().eq('id', Number(id)); if (error) throw error;
      await logEvent('Emergencias', `Eliminó teléfono: ${t.nombre}`); toast('Teléfono eliminado'); await loadAll(); renderPage();
    }, 'Eliminar');
  }

  /* ============================ REGLAMENTO ============================ */
  function pageReglamento() {
    const all = (state.data.reglamento_convivencia || []).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0) || Number(a.id) - Number(b.id));
    const secciones = [...new Set(all.map((r) => r.seccion || 'General'))];
    return `<div class="space-y-4">
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openReglamentoModal()">＋ Agregar artículo</button>`]) : ''}
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold leading-relaxed">📘 Normas de convivencia de La Mar 2020. ${esConserje() ? 'Como conserjería puedes mantener actualizado el reglamento.' : 'Lee con atención las normas para una buena convivencia entre residentes.'}</div>
      ${all.length ? secciones.map((sec) => {
        const items = all.filter((r) => (r.seccion || 'General') === sec);
        return `<section class="card overflow-hidden"><div class="px-4 sm:px-5 py-3.5 bg-slate-50 border-b border-borde flex items-center justify-between gap-2"><h2 class="font-extrabold text-principal text-sm sm:text-base">${esc(sec)}</h2><span class="pill bg-white text-secundario border border-borde">${items.length} artículo(s)</span></div><div class="divide-y divide-borde">${items.map((r) => `<article class="p-4 sm:p-5"><div class="flex items-start justify-between gap-3"><div class="min-w-0"><h3 class="font-extrabold text-principal text-sm sm:text-base leading-snug">${esc(r.titulo)}</h3><div class="text-[11px] text-secundario mt-0.5">${r.actualizado ? 'Actualizado ' + esc(fmtD(r.actualizado)) : ''} · Orden ${esc(String(r.orden ?? 0))}</div></div>${esConserje() ? `<div class="flex gap-1.5 shrink-0"><button type="button" class="w-8 h-8 rounded-lg bg-slate-100 text-secundario" onclick="App.openReglamentoModal(${Number(r.id)})" title="Editar">✏️</button><button type="button" class="w-8 h-8 rounded-lg bg-errorFondo text-error" onclick="App.eliminarReglamento(${Number(r.id)})" title="Eliminar">🗑️</button></div>` : ''}</div><p class="text-sm text-principal/85 mt-2.5 whitespace-pre-wrap leading-relaxed">${esc(r.contenido)}</p></article>`).join('')}</div></section>`;
      }).join('') : emptyState('📘', 'Sin reglamento registrado', esConserje() ? 'Agrega los artículos y normas de convivencia del edificio.' : 'Aún no se ha publicado el reglamento.')}
    </div>`;
  }
  function openReglamentoModal(id) {
    if (!esConserje()) return;
    const r = id ? (state.data.reglamento_convivencia || []).find((x) => Number(x.id) === Number(id)) : null;
    const secciones = [...new Set(['General', 'Convivencia', 'Áreas comunes', 'Seguridad', ...(state.data.reglamento_convivencia || []).map((x) => x.seccion).filter(Boolean)])];
    openModal({
      title: r ? 'Editar artículo del reglamento' : 'Agregar artículo al reglamento', size: 'lg', submitText: r ? 'Guardar cambios' : 'Agregar artículo',
      html: `${fld('Sección', `<input class="form-input" name="seccion" list="dl-reg-sec" value="${esc(r?.seccion || 'General')}" placeholder="Ej. Convivencia" autocomplete="off"><datalist id="dl-reg-sec">${secciones.map((s) => `<option value="${esc(s)}"></option>`).join('')}</datalist>`)}${inp('titulo', 'Título del artículo', { value: r?.titulo || '', placeholder: 'Ej. Horario de áreas comunes' })}${ta('contenido', 'Contenido', { value: r?.contenido || '', placeholder: 'Texto del artículo…', attrs: 'rows="7"' })}${inp('orden', 'Orden', { type: 'number', value: r?.orden ?? (((state.data.reglamento_convivencia || []).reduce((m, x) => Math.max(m, Number(x.orden || 0)), 0)) + 1), attrs: 'min="0" step="1"' })}`,
      onSubmit: async (fd) => {
        const titulo = formVal(fd, 'titulo'), contenido = formVal(fd, 'contenido');
        if (!titulo) throw new Error('Ingresa el título del artículo.'); if (!contenido) throw new Error('Ingresa el contenido del artículo.');
        const data = { seccion: formVal(fd, 'seccion') || 'General', titulo, contenido, orden: Math.trunc(Number(formNum(fd, 'orden') || 0)), actualizado: todayISO() };
        const { error } = r ? await sb.from('reglamento_convivencia').update(data).eq('id', Number(r.id)) : await sb.from('reglamento_convivencia').insert(data);
        if (error) throw error;
        await logEvent('Reglamento', `${r ? 'Actualizó' : 'Agregó'} artículo: ${titulo}`); toast(r ? 'Artículo actualizado' : 'Artículo agregado'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarReglamento(id) {
    const r = (state.data.reglamento_convivencia || []).find((x) => Number(x.id) === Number(id)); if (!r || !esConserje()) return;
    confirmModal('Eliminar artículo', `¿Eliminar “${r.titulo}” del reglamento de convivencia?`, async () => {
      const { error } = await sb.from('reglamento_convivencia').delete().eq('id', Number(id)); if (error) throw error;
      await logEvent('Reglamento', `Eliminó artículo: ${r.titulo}`); toast('Artículo eliminado'); await loadAll(); renderPage();
    }, 'Eliminar');
  }

  /* ============================ PADRÓN Y RESIDENTES ============================ */
  function pagePadron() {
    const sub = state.ui.padronSub || 'deptos';
    const tabsData = [['deptos', '🏢 Departamentos'], ['integrantes', '👨‍👩‍👧 Integrantes'], ['inquilinos', '👤 Inquilinos']];
    if (esStaff()) tabsData.push(['usuarios', '🔐 Usuarios']);
    const tabs = `<div class="flex gap-2 overflow-x-auto no-scrollbar mb-4">${chips(tabsData, sub, 'App.setPadronSub')}</div>`;
    if (sub === 'integrantes') return `<div class="space-y-4">${tabs}${padronIntegrantes()}</div>`;
    if (sub === 'inquilinos') return `<div class="space-y-4">${tabs}${padronInquilinos()}</div>`;
    if (sub === 'usuarios') return `<div class="space-y-4">${tabs}${padronUsuarios()}</div>`;
    return `<div class="space-y-4">${tabs}${padronDeptos()}</div>`;
  }
  function setPadronSub(v) { state.ui.padronSub = v; renderPage(); }
  function padronDeptos() {
    const q = String(state.ui.padronQ || '').toLowerCase();
    const all = (state.data.departamentos || []).slice().sort((a, b) => String(a.numero || '').localeCompare(String(b.numero || ''), 'es', { numeric: true }));
    const list = all.filter((d) => !q || [d.numero, d.propietario, d.correo, d.telefono, d.whatsapp, d.numeros_estacionamiento].join(' ').toLowerCase().includes(q));
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openDeptoModal()">＋ Nuevo / editar departamento</button>`])}
      ${filterBar(searchInput('pad-q', 'padronQ', 'Buscar por número, propietario, teléfono…'))}
      <p class="text-xs text-secundario px-1">${all.length} departamento(s) en el padrón. El WhatsApp registrado se usa para notificaciones de paquetes y visitas.</p>
      ${list.length ? `<div class="grid sm:grid-cols-2 xl:grid-cols-3 gap-3.5">${list.map((d) => {
        const ints = integrantesActivosDe(d.numero); const inq = inquilinoVigenteDe(d.numero);
        return `<article class="card p-4 flex flex-col gap-2.5">
          <div class="flex items-start justify-between gap-2"><div><div class="flex items-center gap-2 flex-wrap"><span class="text-xl font-black text-principal">Depto. ${esc(d.numero)}</span>${d.ocupado ? pill('Ocupado', 'green') : pill('Desocupado', 'slate')}</div><div class="text-sm font-bold text-principal mt-1">${esc(d.propietario || '—')}</div></div><button type="button" class="w-9 h-9 rounded-xl bg-azulSuave text-primarioOscuro grid place-items-center shrink-0" onclick="App.openDeptoModal('${esc(d.numero)}')" title="Editar departamento">✏️</button></div>
          <div class="text-xs text-secundario space-y-1 leading-relaxed">
            ${d.correo ? `<div>✉️ <span class="break-all">${esc(d.correo)}</span></div>` : ''}
            ${d.telefono ? `<div>📞 ${esc(d.telefono)}</div>` : ''}
            ${d.whatsapp ? `<div>💬 WhatsApp ${esc(d.whatsapp)}</div>` : ''}
            ${Number(d.estacionamientos || 0) > 0 ? `<div>🚗 ${d.estacionamientos} estacionamiento(s)${d.numeros_estacionamiento ? ' · N° ' + esc(d.numeros_estacionamiento) : ''}</div>` : ''}
            ${d.mascotas ? `<div>🐾 ${esc(d.mascotas)}</div>` : ''}
            ${d.contacto_emergencia ? `<div>🚨 Emergencia: ${esc(d.contacto_emergencia)}</div>` : ''}
            ${d.info_adicional ? `<div>ℹ️ ${esc(d.info_adicional)}</div>` : ''}
            ${d.recomendaciones_conserjeria ? `<div>📝 Conserjería: ${esc(d.recomendaciones_conserjeria)}</div>` : ''}
          </div>
          <div class="flex flex-wrap gap-1.5 mt-auto pt-1">${pill(`${ints.length} integrante(s)`, 'blue')}${inq ? pill('Inquilino: ' + inq.nombre.split(/\s+/)[0], 'violet') : ''}</div>
        </article>`;
      }).join('')}</div>` : emptyState('🏢', 'Sin departamentos', 'Registra los departamentos del edificio para comenzar el padrón.')}
    </div>`;
  }
  function openDeptoModal(numeroPreset) {
    if (!esStaff()) return;
    const d = numeroPreset ? deptoRow(numeroPreset) : null;
    openModal({
      title: d ? `Editar Depto. ${d.numero}` : 'Nuevo departamento en el padrón', size: 'xl', submitText: d ? 'Guardar cambios' : 'Guardar departamento',
      html: `<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('numero', 'Número de departamento', { value: d?.numero || '', placeholder: 'Ej. 101', attrs: d ? 'readonly' : '' })}${inp('propietario', 'Propietario', { value: d?.propietario && d.propietario !== '—' ? d.propietario : '', placeholder: 'Nombres y apellidos' })}</div>${chk('ocupado', 'Departamento ocupado', d ? !!d.ocupado : true)}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('correo', 'Correo electrónico', { type: 'email', value: d?.correo || '', placeholder: 'propietario@ejemplo.com' })}${inp('telefono', 'Teléfono', { value: d?.telefono || '', placeholder: '999 999 999' })}</div><div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('whatsapp', 'WhatsApp', { value: d?.whatsapp || '', placeholder: '999 999 999' })}${inp('contacto_emergencia', 'Contacto de emergencia', { value: d?.contacto_emergencia || '', placeholder: 'Nombre y teléfono' })}</div><div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('estacionamientos', 'Cantidad de estacionamientos', { type: 'number', value: d?.estacionamientos ?? 0, attrs: 'min="0" step="1"' })}${inp('numeros_estacionamiento', 'Números de estacionamiento', { value: d?.numeros_estacionamiento || '', placeholder: 'Ej. 12, 13' })}</div>${ta('mascotas', 'Mascotas', { value: d?.mascotas || '', placeholder: 'Ej. 1 perro mediano (Labrador)' })}${ta('info_adicional', 'Información adicional', { value: d?.info_adicional || '', placeholder: 'Datos útiles del departamento o residentes' })}${ta('recomendaciones_conserjeria', 'Recomendaciones para conserjería', { value: d?.recomendaciones_conserjeria || '', placeholder: 'Indicaciones especiales (entregas, accesos, etc.)' })}`,
      onSubmit: async (fd, form) => {
        const numero = d ? d.numero : formVal(fd, 'numero');
        if (!numero) throw new Error('Ingresa el número de departamento.');
        const data = {
          numero,
          propietario: formVal(fd, 'propietario') || '—',
          ocupado: formBool(form, 'ocupado'),
          correo: formVal(fd, 'correo').toLowerCase(), telefono: formVal(fd, 'telefono'), whatsapp: formVal(fd, 'whatsapp'),
          estacionamientos: Math.trunc(Number(formNum(fd, 'estacionamientos') || 0)),
          numeros_estacionamiento: formVal(fd, 'numeros_estacionamiento'), mascotas: formVal(fd, 'mascotas'),
          contacto_emergencia: formVal(fd, 'contacto_emergencia'), info_adicional: formVal(fd, 'info_adicional'),
          recomendaciones_conserjeria: formVal(fd, 'recomendaciones_conserjeria')
        };
        const { error } = await sb.from('departamentos').upsert(data, { onConflict: 'numero' }); if (error) throw error;
        await logEvent('Padrón', `${d ? 'Actualizó' : 'Registró'} Depto. ${numero}${data.propietario !== '—' ? ' · ' + data.propietario : ''}`); toast('Departamento guardado'); await loadAll(); renderPage();
      }
    });
  }
  function padronIntegrantes() {
    const q = String(state.ui.padronQ || '').toLowerCase();
    const all = (state.data.integrantes || []).slice().sort((a, b) => String(a.depto || '').localeCompare(String(b.depto || ''), 'es', { numeric: true }) || Number(a.id) - Number(b.id));
    const list = all.filter((i) => !q || [i.depto, i.nombre, i.rol_parentesco, i.correo, i.telefono].join(' ').toLowerCase().includes(q));
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openIntegranteModal()">＋ Agregar integrante</button>`])}
      ${filterBar(searchInput('pad-q2', 'padronQ', 'Buscar integrante, depto, rol…'))}
      <p class="text-xs text-secundario px-1">Los integrantes registrados se usan como destinatarios de paquetes y autorizados de visitas.</p>
      ${list.length ? `<div class="grid sm:grid-cols-2 xl:grid-cols-3 gap-3.5">${list.map((i) => `<article class="card p-4 flex flex-col gap-2.5 ${i.activo ? '' : 'opacity-60'}">
        <div class="flex items-start justify-between gap-2"><div class="flex items-center gap-2.5 min-w-0">${i.foto_storage_path ? `<img data-path="${esc(i.foto_storage_path)}" class="w-11 h-11 rounded-2xl object-cover bg-azulSuave shrink-0" alt="Foto">` : `<span class="w-11 h-11 rounded-2xl bg-azulSuave grid place-items-center text-lg shrink-0">👤</span>`}<div class="min-w-0"><div class="font-extrabold text-principal text-sm leading-snug">${esc(i.nombre)}</div><div class="flex items-center gap-1.5 flex-wrap mt-1">${deptoBadge(i.depto)}${pill(i.rol_parentesco || 'Propietario', 'blue')}${i.activo ? '' : pill('Inactivo', 'red')}</div></div></div></div>
        <div class="text-xs text-secundario space-y-1 leading-relaxed">${i.correo ? `<div>✉️ <span class="break-all">${esc(i.correo)}</span></div>` : ''}${i.telefono ? `<div>📞 ${esc(i.telefono)}</div>` : ''}${i.whatsapp ? `<div>💬 WhatsApp ${esc(i.whatsapp)}</div>` : ''}</div>
        <div class="flex gap-2 mt-auto pt-1"><button type="button" class="btn-soft !py-2 !px-3 !text-xs" onclick="App.openIntegranteModal(${Number(i.id)})">✏️ Editar</button><button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarIntegrante(${Number(i.id)})">Eliminar</button></div>
      </article>`).join('')}</div>` : emptyState('👨‍👩‍👧', 'Sin integrantes registrados', 'Agrega los integrantes de cada departamento.')}
    </div>`;
  }
  function openIntegranteModal(id) {
    if (!esStaff()) return;
    const i = id ? (state.data.integrantes || []).find((x) => Number(x.id) === Number(id)) : null;
    openModal({
      title: i ? 'Editar integrante' : 'Agregar integrante', size: 'lg', submitText: i ? 'Guardar cambios' : 'Agregar integrante',
      html: `${sel('depto', 'Departamento', deptoOptions(), i?.depto || '')}${inp('nombre', 'Nombre completo', { value: i?.nombre || '', placeholder: 'Nombres y apellidos' })}${sel('rol_parentesco', 'Rol / parentesco', ROLES_INTEGRANTE, i?.rol_parentesco || 'Propietario')}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('correo', 'Correo', { type: 'email', value: i?.correo || '', placeholder: 'correo@ejemplo.com' })}${inp('telefono', 'Teléfono', { value: i?.telefono || '', placeholder: '999 999 999' })}</div>${inp('whatsapp', 'WhatsApp', { value: i?.whatsapp || '', placeholder: '999 999 999' })}${fileInp('foto', i?.foto_storage_path ? 'Nueva foto (opcional)' : 'Foto (opcional)', { hint: i?.foto_storage_path ? 'Si no eliges archivo se mantiene la foto actual.' : '' })}${chk('activo', 'Integrante activo', i ? !!i.activo : true)}`,
      onMount: (form) => { const dep = form.elements.depto; if (dep) { const dl = document.createElement('datalist'); dl.id = 'dl-int-depto'; dl.innerHTML = (state.data.departamentos || []).map((d) => `<option value="${esc(d.numero)}"></option>`).join(''); form.appendChild(dl); dep.setAttribute('list', 'dl-int-depto'); } },
      onSubmit: async (fd, form) => {
        const depto = formVal(fd, 'depto'), nombre = formVal(fd, 'nombre');
        if (!depto) throw new Error('Selecciona o escribe un departamento.'); if (!nombre) throw new Error('Ingresa el nombre del integrante.');
        const file = fd.get('foto'); let path = i?.foto_storage_path || null;
        if (file && file.size) path = await uploadFile(file, `integrantes/${depto}`);
        const data = { depto, nombre, rol_parentesco: formVal(fd, 'rol_parentesco') || 'Propietario', correo: formVal(fd, 'correo').toLowerCase(), telefono: formVal(fd, 'telefono'), whatsapp: formVal(fd, 'whatsapp'), foto_storage_path: path, activo: formBool(form, 'activo') };
        const { error } = i ? await sb.from('integrantes').update(data).eq('id', Number(i.id)) : await sb.from('integrantes').insert(data); if (error) throw error;
        await logEvent('Padrón', `${i ? 'Actualizó' : 'Agregó'} integrante ${nombre} (Depto. ${depto})`); toast(i ? 'Integrante actualizado' : 'Integrante agregado'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarIntegrante(id) {
    const i = (state.data.integrantes || []).find((x) => Number(x.id) === Number(id)); if (!i || !esStaff()) return;
    confirmModal('Eliminar integrante', `¿Eliminar a ${i.nombre} (Depto. ${i.depto}) del padrón?`, async () => {
      const { error } = await sb.from('integrantes').delete().eq('id', Number(id)); if (error) throw error;
      await logEvent('Padrón', `Eliminó integrante ${i.nombre} (Depto. ${i.depto})`); toast('Integrante eliminado'); await loadAll(); renderPage();
    }, 'Eliminar');
  }
  function padronInquilinos() {
    const q = String(state.ui.padronQ || '').toLowerCase();
    const all = byIdDesc(state.data.inquilinos);
    const list = all.filter((i) => !q || [i.depto, i.nombre, i.email, i.telefono].join(' ').toLowerCase().includes(q));
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openInquilinoModal()">＋ Crear inquilino temporal</button>`])}
      ${filterBar(searchInput('pad-q3', 'padronQ', 'Buscar inquilino, depto, correo…'))}
      <p class="text-xs text-secundario px-1">Cada inquilino recibe acceso temporal con su correo hasta la fecha de fin indicada. Al vencer, su sesión se bloquea automáticamente.</p>
      ${list.length ? `<div class="space-y-2.5">${list.map((i) => { const st = estadoInquilino(i); return `<article class="card p-4 flex flex-col sm:flex-row sm:items-center gap-3 ${i.activo ? '' : 'opacity-70'}"><div class="flex-1 min-w-0"><div class="flex items-center gap-2 flex-wrap">${deptoBadge(i.depto)}<span class="font-extrabold text-principal text-sm">${esc(i.nombre)}</span>${pill(st)}</div><div class="text-xs text-secundario mt-1 break-all">${esc(i.email)}${i.telefono ? ' · ' + esc(i.telefono) : ''}${i.whatsapp ? ' · WhatsApp ' + esc(i.whatsapp) : ''}</div><div class="text-[11px] text-secundario mt-0.5">📅 ${fmtD(i.fecha_inicio)} → ${fmtD(i.fecha_fin)}${i.recomendaciones ? ' · ' + esc(i.recomendaciones) : ''}</div></div>${i.activo ? `<button type="button" class="btn-danger !py-2 !px-3 !text-xs self-start sm:self-center shrink-0" onclick="App.desactivarInquilino(${Number(i.id)})">Desactivar</button>` : ''}</article>`; }).join('')}</div>` : emptyState('👤', 'Sin inquilinos registrados', 'Crea un inquilino temporal para un departamento.')}
    </div>`;
  }
  function padronUsuarios() {
    if (!esStaff()) return emptyState('🔐', 'Acceso restringido');
    const q = String(state.ui.padronQ || '').toLowerCase();
    const all = (state.data.perfiles || []).slice().sort((a, b) => String(a.nombre || '').localeCompare(String(b.nombre || ''), 'es'));
    const list = all.filter((p) => !q || [p.nombre, p.email, p.rol, p.depto].join(' ').toLowerCase().includes(q));
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openUsuarioManualModal()">＋ Crear usuario manual</button>`])}
      ${filterBar(searchInput('pad-q4', 'padronQ', 'Buscar usuario, correo, rol…'))}
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold">🔐 ${esAdmin() ? 'Como administrador puedes crear cuentas de acceso manualmente (administrador, conserjería, propietario o inquilino).' : 'Como conserjería puedes crear cuentas de acceso manualmente para conserjería, propietario o inquilino (no administradores).'}</div>
      ${list.length ? dataTableWrap(['Nombre', 'Correo', 'Rol', 'Depto.'], list.map((p) => `<tr><td class="px-4 py-3 font-bold text-principal">${esc(p.nombre || '—')}</td><td class="px-4 py-3 text-secundario break-all">${esc(p.email || '—')}</td><td class="px-4 py-3">${pill(p.rol || '—', p.rol === 'Administrador' ? 'violet' : p.rol === 'Conserjería' ? 'blue' : 'slate')}</td><td class="px-4 py-3 text-secundario">${esc(p.depto || '—')}</td></tr>`)) : emptyState('🔐', 'Sin usuarios registrados')}
    </div>`;
  }
  function openUsuarioManualModal() {
    if (!esStaff()) return;
    const roles = esAdmin() ? ['Administrador', 'Conserjería', 'Propietario', 'Inquilino'] : ['Conserjería', 'Propietario', 'Inquilino'];
    openModal({
      title: 'Crear usuario manual', size: 'lg', submitText: 'Crear usuario',
      html: `${inp('nombre', 'Nombre completo')}${inp('email', 'Correo electrónico', { type: 'email', placeholder: 'usuario@ejemplo.com' })}${inp('password', 'Contraseña', { type: 'password', placeholder: 'Mínimo 6 caracteres', attrs: 'autocomplete="new-password"' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${sel('rol', 'Rol', roles, 'Propietario')}${sel('depto', 'Departamento', [['', 'Sin departamento (solo staff)'], ...deptoOptions()], '', { attrs: 'id="usuario-depto"' })}</div><p class="text-[11px] text-secundario">El departamento es obligatorio para propietario e inquilino. El usuario podrá iniciar sesión de inmediato con el correo y contraseña indicados.</p>`,
      onMount: (form) => {
        const selRol = form.elements.rol, selDep = form.elements.depto, hint = form.querySelector('#usuario-depto')?.closest('label');
        const sync = () => { const needs = ['Propietario', 'Inquilino'].includes(selRol?.value); if (selDep) selDep.required = needs; if (hint) hint.querySelector('.form-label').textContent = needs ? 'Departamento (obligatorio)' : 'Departamento (opcional)'; };
        selRol?.addEventListener('change', sync); sync();
      },
      onSubmit: async (fd) => {
        const nombre = formVal(fd, 'nombre'), email = formVal(fd, 'email').toLowerCase(), pass = String(fd.get('password') || ''), rol = formVal(fd, 'rol'), depto = formVal(fd, 'depto');
        if (!nombre) throw new Error('Ingresa el nombre completo.'); if (!email.includes('@')) throw new Error('Ingresa un correo válido.'); if (pass.length < 6) throw new Error('La contraseña debe tener al menos 6 caracteres.');
        if (!esAdmin() && rol === 'Administrador') throw new Error('Solo un administrador puede crear administradores.');
        if (['Propietario', 'Inquilino'].includes(rol) && !depto) throw new Error('Selecciona un departamento válido.');
        const args = { p_nombre: nombre, p_email: email, p_password: pass, p_rol: rol }; if (depto) args.p_depto = depto;
        const { error } = await sb.rpc('crear_usuario_manual', args); if (error) throw error;
        await logEvent('Usuario', `Creó cuenta manual (${rol}) para ${email}${depto ? ' · Depto. ' + depto : ''}`); toast('Usuario creado correctamente'); await loadAll(); renderPage();
      }
    });
  }

  /* ============================ BITÁCORA ============================ */
  function pageBitacora() {
    if (!esAdmin()) return emptyState('🧾', 'Acceso restringido');
    const all = byIdDesc(state.data.eventos);
    const tipos = [...new Set(all.map((e) => e.tipo).filter(Boolean))].sort((a, b) => String(a).localeCompare(String(b), 'es'));
    const tf = state.ui.bitTipo || 'Todos', q = String(state.ui.bitQ || '').toLowerCase();
    const list = all.filter((e) => (tf === 'Todos' || e.tipo === tf) && (!q || `${e.actor_nombre || ''} ${e.rol || ''} ${e.tipo || ''} ${e.detalle || ''}`.toLowerCase().includes(q)));
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.exportBitacoraCSV()">⬇ Exportar CSV</button>`])}
      ${filterBar(`<div class="flex-1"><select class="form-input !w-auto !py-1.5 !text-xs font-bold" onchange="App.setFilter('bitTipo', this.value)"><option value="Todos" ${tf === 'Todos' ? 'selected' : ''}>Todos los tipos</option>${tipos.map((t) => `<option value="${esc(t)}" ${tf === t ? 'selected' : ''}>${esc(t)}</option>`).join('')}</select></div>${searchInput('bit-q', 'bitQ', 'Buscar actor, detalle, tipo…')}`)}
      <p class="text-xs text-secundario px-1">${all.length} evento(s) registrados. ${list.length} coinciden con el filtro actual. La bitácora guarda accesos, operaciones y cambios relevantes del edificio.</p>
      ${list.length ? `<div class="space-y-2.5">${list.slice(0, 250).map((e) => `<article class="card p-3.5 sm:p-4 flex items-start gap-3"><span class="w-9 h-9 rounded-xl bg-azulSuave grid place-items-center text-base shrink-0">${/acceso/i.test(e.tipo || '') ? '🚪' : /paquete/i.test(e.tipo || '') ? '📦' : /gasto|compra|lavander/i.test(e.tipo || '') ? '💵' : /checklist/i.test(e.tipo || '') ? '✅' : '📋'}</span><div class="min-w-0 flex-1"><div class="flex items-center gap-2 flex-wrap"><span class="font-extrabold text-principal text-sm">${esc(e.actor_nombre || 'Sistema')}</span>${pill(e.rol || '—', 'slate')}${pill(e.tipo || 'Evento', 'blue')}</div><p class="text-xs sm:text-sm text-principal/85 mt-1 leading-relaxed break-words">${esc(e.detalle || '')}</p><div class="text-[11px] text-secundario mt-1">🕒 ${esc(fmtDT(e.fecha))}</div></div></article>`).join('')}</div>${list.length > 250 ? `<p class="text-center text-[11px] text-secundario">Mostrando los 250 eventos más recientes de ${list.length}. Usa los filtros o exporta el CSV para ver todos.</p>` : ''}` : emptyState('🧾', 'Sin eventos para mostrar', 'La actividad del edificio aparecerá aquí a medida que se use la app.')}
    </div>`;
  }
  function exportBitacoraCSV() {
    const all = byIdDesc(state.data.eventos);
    const tf = state.ui.bitTipo || 'Todos', q = String(state.ui.bitQ || '').toLowerCase();
    const list = all.filter((e) => (tf === 'Todos' || e.tipo === tf) && (!q || `${e.actor_nombre || ''} ${e.rol || ''} ${e.tipo || ''} ${e.detalle || ''}`.toLowerCase().includes(q)));
    if (!list.length) return toast('No hay eventos para exportar.', 'warn');
    downloadCSV('bitacora_la_mar_2020.csv', ['ID', 'Fecha', 'Actor', 'Rol', 'Tipo', 'Detalle'], list.map((e) => [e.id, e.fecha ? fmtDT(e.fecha) : '', e.actor_nombre || '', e.rol || '', e.tipo || '', e.detalle || '']));
  }

  /* ============================ PLANO COMERCIAL ============================ */
  const RUBRO_ICON = Object.fromEntries(RUBROS.map(([k, , i]) => [k, i]));
  const RUBRO_MAP = Object.fromEntries(RUBROS.map(([k, l]) => [k, l]));
  function planoTodosLocales() {
    return (state.data.directorio || []).filter((d) => d.activo !== false && d.latitud != null && d.longitud != null && Number.isFinite(Number(d.latitud)) && Number.isFinite(Number(d.longitud)));
  }
  function planoFiltrados() {
    const rubro = state.ui.planoRubro || 'TODOS';
    return planoTodosLocales().filter((d) => rubro === 'TODOS' || (d.rubro || '') === rubro)
      .map((d) => {
        const dist = state.planoUser ? haversine(state.planoUser.lat, state.planoUser.lng, Number(d.latitud), Number(d.longitud)) : null;
        return { ...d, _dist: dist };
      })
      .sort((a, b) => (a._dist != null && b._dist != null ? a._dist - b._dist : String(a.nombre || '').localeCompare(String(b.nombre || ''), 'es')));
  }
  function pagePlano() {
    const rubro = state.ui.planoRubro || 'TODOS'; const list = planoFiltrados(); const total = planoTodosLocales().length;
    const filters = `<div class="flex gap-2 overflow-x-auto no-scrollbar pb-1">${chips([['TODOS', `Todos (${total})`], ...RUBROS.map(([k, l, ic]) => [k, `${ic} ${l}`])], rubro, 'App.setPlanoRubro')}</div>`;
    const userTxt = state.planoUser ? `Tu ubicación: ${state.planoUser.lat.toFixed(5)}, ${state.planoUser.lng.toFixed(5)}` : 'Activa tu ubicación para ver distancias desde donde estás.';
    return `<div class="space-y-4">
      <div class="card p-3 space-y-3">${filters}<div class="flex flex-wrap items-center gap-2"><button type="button" class="btn-primary !py-2.5 !px-4 !text-xs" onclick="App.planoGPS()">📍 Usar mi ubicación</button><button type="button" class="btn-ghost !py-2.5 !px-4 !text-xs" onclick="App.planoCentrar()">🏢 Centrar en el edificio</button>${esConserje() ? `<button type="button" class="btn-soft !py-2.5 !px-4 !text-xs" onclick="App.planoElegirPunto()">＋ Agregar local tocando el mapa</button><button type="button" class="btn-ghost !py-2.5 !px-4 !text-xs" onclick="App.openLocalMapaModal()">Agregar con coordenadas</button>` : ''}</div><div id="plano-gps-info" class="text-[11px] text-secundario font-semibold">${esc(userTxt)}</div></div>
      <div class="card overflow-hidden relative">
        <div id="plano-map" class="w-full h-[400px] sm:h-[480px] bg-slate-100 z-0"></div>
        <button type="button" id="plano-layer-btn" class="absolute top-3 right-3 z-[600] bg-white/95 backdrop-blur border border-borde rounded-full px-3 py-2 text-xs font-extrabold text-principal shadow-lg">${textoBotonCapa(!!state.ui.planoSatelite)}</button>
        ${esConserje() ? `<div id="plano-pick-banner" class="hidden absolute top-14 left-1/2 -translate-x-1/2 z-[500] bg-slate-900 text-white text-xs font-bold px-4 py-2 rounded-full shadow-lg text-center max-w-[90%]">Toca el mapa para fijar la ubicación del local</div>` : ''}
      </div>
      <div class="flex items-center justify-between px-1"><h2 class="text-sm font-extrabold text-principal">Locales y servicios con ubicación (${list.length})</h2>${state.planoUser ? `<span class="pill bg-azulSuave text-primarioOscuro">Ordenados por distancia</span>` : ''}</div>
      ${list.length ? `<div class="grid md:grid-cols-2 gap-3.5">${list.map((d) => {
        const numWa = d.whatsapp || d.telefono; const dir = `https://www.google.com/maps/dir/?api=1&destination=${Number(d.latitud)},${Number(d.longitud)}`;
        return `<article class="card p-4 flex flex-col gap-2.5">
          ${d.foto_url ? `<div class="w-full h-36 rounded-2xl overflow-hidden">${photoHtml(d.foto_url, 'w-full h-full object-cover', d.nombre)}</div>` : ''}
          <div class="flex items-start justify-between gap-2"><div class="flex items-start gap-2.5 min-w-0"><span class="w-10 h-10 rounded-2xl bg-azulSuave grid place-items-center text-lg shrink-0">${RUBRO_ICON[d.rubro] || '📍'}</span><div class="min-w-0"><h3 class="font-extrabold text-principal text-sm leading-snug">${esc(d.nombre)}</h3><div class="flex items-center gap-1.5 flex-wrap mt-1">${d.rubro ? `<span class="pill bg-azulSuave text-primarioOscuro">${esc(RUBRO_MAP[d.rubro] || d.rubro)}</span>` : ''}${d.categoria ? `<span class="pill bg-slate-100 text-slate-600">${esc(d.categoria)}</span>` : ''}</div></div></div>${d._dist != null ? `<span class="pill bg-exitoFondo text-exito shrink-0">${fmtDist(d._dist)}</span>` : ''}</div>
          <div class="text-xs text-secundario space-y-1 leading-relaxed">${d.direccion ? `<div>📍 ${esc(d.direccion)}</div>` : ''}${d.telefono ? `<div>📞 ${esc(d.telefono)}</div>` : ''}${d.notas ? `<div class="italic">${esc(d.notas)}</div>` : ''}</div>
          <div class="flex flex-wrap gap-2 mt-auto pt-1"><a class="btn-soft !py-2 !px-3 !text-xs" target="_blank" rel="noopener" href="${dir}">🧭 Cómo llegar</a>${numWa ? `<a class="btn-wa !py-2 !px-3 !text-xs" target="_blank" rel="noopener" href="${esc(waLink(numWa, 'Hola, te contacto desde La Mar 2020.'))}">💬 WhatsApp</a>` : ''}${esConserje() ? `<button type="button" class="btn-ghost !py-2 !px-3 !text-xs" onclick="App.openDirectorioModal(${Number(d.id)})">✏️ Editar</button>` : ''}</div>
        </article>`;
      }).join('')}</div>` : emptyState('🗺️', 'Sin locales ubicados en el mapa', esConserje() ? 'Toca “Agregar local tocando el mapa” para ubicar los locales de Punta Hermosa.' : 'Aún no hay locales con coordenadas para este rubro.')}
    </div>`;
  }
  function setPlanoRubro(v) { state.ui.planoRubro = v; renderPage(); }
  function initPlanoMap() {
    if (state.tab !== 'plano' || !window.L) return;
    destroyMap();
    const el = document.getElementById('plano-map'); if (!el) return;
    const map = L.map(el, { zoomControl: true, scrollWheelZoom: true, maxZoom: 20 }).setView([EDIFICIO.lat, EDIFICIO.lng], 16);
    const capas = crearCapasMapa(map);
    let satelite = !!state.ui.planoSatelite;
    if (satelite) capas.setSatelite(true);
    state.map = map;
    const layerBtn = document.getElementById('plano-layer-btn');
    if (layerBtn) {
      layerBtn.addEventListener('click', () => {
        satelite = !satelite;
        state.ui.planoSatelite = satelite;
        capas.setSatelite(satelite);
        layerBtn.textContent = textoBotonCapa(satelite);
      });
    }
    const bIcon = L.divIcon({ className: '', html: '<div style="width:38px;height:38px;border-radius:14px;background:#0f766e;color:#fff;display:grid;place-items:center;font-size:20px;box-shadow:0 8px 20px rgba(15,118,110,.4);border:2px solid #fff">🏢</div>', iconSize: [38, 38], iconAnchor: [19, 19] });
    L.marker([EDIFICIO.lat, EDIFICIO.lng], { icon: bIcon, zIndexOffset: 500 }).addTo(map).bindPopup(`<b>${esc(EDIFICIO.nombre)}</b><br>${esc(EDIFICIO.direccion)}<br><a target="_blank" rel="noopener" href="https://www.google.com/maps/dir/?api=1&destination=${EDIFICIO.lat},${EDIFICIO.lng}">Cómo llegar</a>`);
    const list = planoFiltrados();
    list.forEach((d) => {
      const ic = RUBRO_ICON[d.rubro] || '📍';
      const icon = L.divIcon({ className: '', html: `<div style="width:34px;height:34px;border-radius:12px;background:#fff;display:grid;place-items:center;font-size:18px;box-shadow:0 4px 12px rgba(15,23,42,.25);border:2px solid #0f766e">${ic}</div>`, iconSize: [34, 34], iconAnchor: [17, 17] });
      const wa = d.whatsapp || d.telefono; const dir = `https://www.google.com/maps/dir/?api=1&destination=${Number(d.latitud)},${Number(d.longitud)}`;
      const popup = `<div style="min-width:170px"><b>${esc(d.nombre)}</b>${d.rubro ? `<br><span style="font-size:11px;color:#64748b">${esc(RUBRO_MAP[d.rubro] || d.rubro)}</span>` : ''}${d.direccion ? `<br><span style="font-size:11px">${esc(d.direccion)}</span>` : ''}${d._dist != null ? `<br><span style="font-size:11px;color:#047857;font-weight:700">A ${fmtDist(d._dist)} de ti</span>` : ''}<div style="display:flex;gap:6px;margin-top:8px;flex-wrap:wrap"><a target="_blank" rel="noopener" href="${dir}" style="font-size:11px;font-weight:700;color:#0f766e">🧭 Cómo llegar</a>${wa ? `<a target="_blank" rel="noopener" href="${esc(waLink(wa, 'Hola, te contacto desde La Mar 2020.'))}" style="font-size:11px;font-weight:700;color:#047857">💬 WhatsApp</a>` : ''}${esConserje() ? `<button type="button" onclick="App.openDirectorioModal(${Number(d.id)})" style="font-size:11px;font-weight:700;color:#334155">✏️ Editar</button>` : ''}</div></div>`;
      L.marker([Number(d.latitud), Number(d.longitud)], { icon }).addTo(map).bindPopup(popup);
    });
    if (state.planoUser) {
      L.circleMarker([state.planoUser.lat, state.planoUser.lng], { radius: 8, color: '#fff', weight: 3, fillColor: '#2563eb', fillOpacity: 1 }).addTo(map).bindPopup('Tu ubicación');
    }
    map.on('click', (e) => {
      if (!state.pickMode) return;
      state.pickMode = false; state.pickedPoint = { lat: Number(e.latlng.lat.toFixed(6)), lng: Number(e.latlng.lng.toFixed(6)) };
      const banner = document.getElementById('plano-pick-banner'); if (banner) banner.classList.add('hidden');
      openLocalMapaModal(null, state.pickedPoint);
    });
    setTimeout(() => { try { map.invalidateSize(); } catch (e) {} }, 60);
  }
  function planoCentrar() {
    if (!state.map) return;
    state.map.setView([EDIFICIO.lat, EDIFICIO.lng], 16, { animate: true });
    const info = document.getElementById('plano-gps-info'); if (info && !state.planoUser) info.textContent = 'Mapa centrado en el edificio.';
  }
  function planoElegirPunto() {
    if (!esConserje()) return;
    state.pickMode = true; state.pickedPoint = null;
    const banner = document.getElementById('plano-pick-banner'); if (banner) banner.classList.remove('hidden');
    toast('Toca el mapa para fijar la ubicación del local', 'warn');
  }
  function planoGPS() {
    if (!navigator.geolocation) return toast('Tu navegador no permite geolocalización.', 'error');
    const info = document.getElementById('plano-gps-info'); if (info) info.textContent = 'Obteniendo tu ubicación…';
    navigator.geolocation.getCurrentPosition((pos) => {
      state.planoUser = { lat: pos.coords.latitude, lng: pos.coords.longitude };
      toast('Ubicación obtenida');
      renderPage();
    }, (err) => {
      const msg = err && err.code === 1 ? 'Permiso de ubicación denegado. Actívalo en los ajustes del navegador para ver distancias.' : 'No se pudo obtener tu ubicación. Acércate a una ventana o inténtalo de nuevo.';
      if (info) info.textContent = msg;
      toast(msg, 'error');
    }, { enableHighAccuracy: true, timeout: 12000, maximumAge: 60000 });
  }
  function openLocalMapaModal(id, point) {
    if (!esConserje()) return;
    const d = id ? (state.data.directorio || []).find((x) => Number(x.id) === Number(id)) : null;
    const lat = point ? point.lat : (d?.latitud ?? ''); const lng = point ? point.lng : (d?.longitud ?? '');
    openModal({
      title: d ? 'Editar local en el mapa' : 'Agregar local en el mapa', size: 'lg', submitText: d ? 'Guardar cambios' : 'Agregar local',
      html: `${inp('nombre', 'Nombre del local', { value: d?.nombre || '', placeholder: 'Ej. Cevichería Punta Hermosa' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${sel('rubro', 'Rubro', [['', 'Sin rubro'], ...RUBROS.map(([k, l]) => [k, l])], d?.rubro || '')}${sel('categoria', 'Categoría',CAT_LOCAL, d?.categoria || CAT_LOCAL[0])}</div><div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('telefono', 'Teléfono', { value: d?.telefono || '', placeholder: '999 999 999' })}${inp('whatsapp', 'WhatsApp', { value: d?.whatsapp || '', placeholder: '999 999 999' })}</div>${inp('direccion', 'Dirección', { value: d?.direccion || '', placeholder: 'Av. / calle y referencia' })}${inp('coords_google', 'Pegar coordenadas de Google Maps', { placeholder: '-12.333512, -76.824589 o enlace con @lat,lng', attrs: 'autocomplete="off"', hint: 'Pega aquí las coordenadas o el enlace de Google Maps y se completarán Latitud y Longitud automáticamente.' })}${mapPickerHtml()}<div class="grid grid-cols-2 gap-3">${inp('latitud', 'Latitud', { type: 'text', value: lat, placeholder: '-12.3335', attrs: 'inputmode="decimal" autocomplete="off"' })}${inp('longitud', 'Longitud', { type: 'text', value: lng, placeholder: '-76.8245', attrs: 'inputmode="decimal" autocomplete="off"' })}</div>${ta('notas', 'Notas', { value: d?.notas || '', placeholder: 'Horario, especialidad…' })}<p class="text-[11px] text-secundario">El local se crea como contacto de tipo <b>Local / delivery</b> y aparecerá en el mapa según su rubro.</p>`,
      onMount: (form) => { wireCoordsGoogle(form); wireMapPicker(form); },
      onSubmit: async (fd) => {
        const nombre = formVal(fd, 'nombre'); const la = formCoord(fd, 'latitud'), ln = formCoord(fd, 'longitud');
        if (!nombre) throw new Error('Ingresa el nombre del local.'); if (la == null || ln == null) throw new Error('Ingresa latitud y longitud (o usa “Agregar local tocando el mapa”).');
        if (!Number.isFinite(la) || !Number.isFinite(ln) || la < -90 || la > 90 || ln < -180 || ln > 180) throw new Error('Las coordenadas no son válidas.');
        const data = { nombre, categoria: formVal(fd, 'categoria') || CAT_LOCAL[0], telefono: formVal(fd, 'telefono'), whatsapp: formVal(fd, 'whatsapp'), direccion: formVal(fd, 'direccion'), notas: formVal(fd, 'notas'), tipo: 'Local / delivery', activo: true, rubro: formVal(fd, 'rubro'), latitud: la, longitud: ln };
        const { error } = d ? await sb.from('directorio').update(data).eq('id', Number(d.id)) : await sb.from('directorio').insert(data); if (error) throw error;
        await logEvent('Directorio', `${d ? 'Actualizó' : 'Agregó'} local en el plano: ${nombre}`); toast('Local guardado en el plano'); await loadAll(); renderPage();
      }
    });
  }

  /* ============================ INVENTARIO ============================ */
  function invItems() { return (state.data.inventario || []).slice().sort((a, b) => String(a.categoria || '').localeCompare(String(b.categoria || ''), 'es') || String(a.nombre || '').localeCompare(String(b.nombre || ''), 'es')); }
  function normTxt(v) { return String(v || '').trim().toLowerCase().replace(/\s+/g, ' '); }
  function solicitudPendienteDeItem(item) {
    return solicitudesReposicionVisibles().find((s) => s.estado === 'Pendiente' && ((s.item_id != null && Number(s.item_id) === Number(item.id)) || normTxt(s.nombre_producto) === normTxt(item.nombre)));
  }
  function mensajeListaPorPedir() {
    const list = invItems().filter((i) => i.estado_reposicion === 'Por pedir');
    if (!list.length) return '';
    let msg = '*Reposición de inventario · La Mar 2020*\nProductos por pedir:\n';
    list.forEach((i) => { msg += `• ${i.nombre} (${i.categoria}) · stock actual: ${Number(i.cantidad || 0)}${i.notas ? ' · ' + String(i.notas).trim() : ''}\n`; });
    msg += `Solicitado por: ${state.perfil?.nombre || 'Conserjería'}`;
    return msg;
  }
  function pageInventario() {
    if (!esConserje()) return emptyState('🧰', 'Módulo privado de conserjería', 'Solo conserjería puede gestionar el inventario del edificio.');
    const all = invItems(); const f = state.ui.invFilter || 'Todos', q = String(state.ui.invQ || '').toLowerCase();
    const list = all.filter((i) => (f === 'Todos' || i.categoria === f || i.estado_reposicion === f) && (!q || `${i.nombre} ${i.categoria} ${i.notas || ''}`.toLowerCase().includes(q)));
    const porPedir = all.filter((i) => i.estado_reposicion === 'Por pedir');
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openInventarioModal()">＋ Agregar ítem</button>`, porPedir.length ? `<button type="button" class="btn-wa" onclick="App.waListaPorPedir()">💬 Enviar lista “Por pedir” (${porPedir.length})</button>` : ''])}
      <div class="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <div class="card p-3.5"><div class="text-[10px] font-extrabold uppercase tracking-wide text-secundario">Ítems</div><div class="text-2xl font-black text-principal mt-1">${all.length}</div></div>
        <div class="card p-3.5"><div class="text-[10px] font-extrabold uppercase tracking-wide text-secundario">Disponibles</div><div class="text-2xl font-black text-exito mt-1">${all.filter((i) => i.estado_reposicion === 'Disponible').length}</div></div>
        <div class="card p-3.5"><div class="text-[10px] font-extrabold uppercase tracking-wide text-secundario">Se está terminando</div><div class="text-2xl font-black text-primarioOscuro mt-1">${all.filter((i) => i.estado_reposicion === 'Se está terminando').length}</div></div>
        <div class="card p-3.5"><div class="text-[10px] font-extrabold uppercase tracking-wide text-secundario">Por pedir</div><div class="text-2xl font-black text-pendiente mt-1">${porPedir.length}</div></div>
      </div>
      ${filterBar(`<div class="flex-1">${chips([['Todos', 'Todos'], ...CAT_INV, ['Por pedir', '⚠️ Por pedir']], f, 'App.setInvFilter')}</div>${searchInput('inv-q', 'invQ', 'Buscar ítem, nota…')}`)}
      <p class="text-xs text-secundario px-1">Inventario privado de conserjería. Los ítems marcados <b>Por pedir</b> pueden solicitarse a administración para reposición.</p>
      ${list.length ? `<div class="grid sm:grid-cols-2 xl:grid-cols-3 gap-3.5">${list.map((i) => {
        const pend = solicitudPendienteDeItem(i); const puedeSolicitar = i.estado_reposicion === 'Por pedir' && !pend;
        return `<article class="card overflow-hidden flex flex-col">
          ${i.foto_storage_path ? `<div class="w-full">${photoHtml(i.foto_storage_path, 'w-full h-36 object-cover', i.nombre)}</div>` : ''}
          <div class="p-4 flex flex-col gap-2.5 flex-1">
            <div class="flex items-start justify-between gap-2"><div class="min-w-0"><h3 class="font-extrabold text-principal text-sm leading-snug">${esc(i.nombre)}</h3><div class="text-[11px] text-secundario font-semibold mt-0.5">${esc(i.categoria)}</div></div><span class="pill bg-slate-900 text-white shrink-0">${Number(i.cantidad || 0)} u.</span></div>
            <div class="flex items-center gap-1.5 flex-wrap">${pill(i.estado_reposicion === 'Disponible' ? 'Disponible' : i.estado_reposicion === 'Por pedir' ? 'Por pedir' : 'Se está terminando')}${pill('Estado: ' + (i.estado_fisico || 'Bueno'))}${pend ? pill('Reposición pendiente', 'violet') : ''}</div>
            ${i.notas ? `<p class="text-xs text-secundario leading-relaxed">${esc(i.notas)}</p>` : ''}
            <div class="flex flex-wrap gap-2 mt-auto pt-1">
              ${puedeSolicitar ? `<button type="button" class="btn-primary !py-2 !px-3 !text-xs" onclick="App.openSolicitarReposicionModal(${Number(i.id)})">📥 Solicitar reposición</button>` : ''}
              <button type="button" class="btn-soft !py-2 !px-3 !text-xs" onclick="App.openInventarioModal(${Number(i.id)})">✏️ Editar</button>
              <button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarInventario(${Number(i.id)})">Eliminar</button>
            </div>
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('🧰', 'Sin ítems en inventario', 'Agrega herramientas, insumos de limpieza o repuestos para llevar el control.')}
    </div>`;
  }
  function setInvFilter(v) { state.ui.invFilter = v; renderPage(); }
  function openInventarioModal(id) {
    if (!esConserje()) return;
    const i = id ? (state.data.inventario || []).find((x) => Number(x.id) === Number(id)) : null;
    openModal({
      title: i ? 'Editar ítem de inventario' : 'Agregar ítem al inventario', size: 'lg', submitText: i ? 'Guardar cambios' : 'Agregar ítem',
      html: `${inp('nombre', 'Nombre del ítem', { value: i?.nombre || '', placeholder: 'Ej. Escoba, foco LED 9W, llave francesa' })}${sel('categoria', 'Categoría', CAT_INV, i?.categoria || CAT_INV[0])}<div class="grid grid-cols-1 sm:grid-cols-3 gap-3">${inp('cantidad', 'Cantidad', { type: 'number', value: i?.cantidad ?? 1, attrs: 'min="0" step="1" inputmode="numeric"' })}${sel('estado_fisico', 'Estado físico', EST_FISICO, i?.estado_fisico || 'Bueno')}${sel('estado_reposicion', 'Estado de reposición', EST_REPOSICION, i?.estado_reposicion || 'Disponible')}</div>${ta('notas', 'Notas', { value: i?.notas || '', placeholder: 'Ubicación, observaciones…' })}${fileInp('foto', i?.foto_storage_path ? 'Nueva foto (opcional)' : 'Foto (opcional)', { hint: i?.foto_storage_path ? 'Si no eliges archivo se mantiene la foto actual.' : '' })}`,
      onSubmit: async (fd) => {
        const nombre = formVal(fd, 'nombre'); const cantidad = Math.trunc(Number(formNum(fd, 'cantidad') || 0));
        if (!nombre) throw new Error('Ingresa el nombre del ítem.'); if (cantidad < 0) throw new Error('La cantidad no puede ser negativa.');
        const file = fd.get('foto'); let path = i?.foto_storage_path || null; if (file && file.size) path = await uploadFile(file, 'inventario');
        const data = { nombre, categoria: formVal(fd, 'categoria') || CAT_INV[0], cantidad, estado_fisico: formVal(fd, 'estado_fisico') || 'Bueno', estado_reposicion: formVal(fd, 'estado_reposicion') || 'Disponible', foto_storage_path: path, notas: formVal(fd, 'notas') };
        const { error } = i ? await sb.from('inventario').update(data).eq('id', Number(i.id)) : await sb.from('inventario').insert(data); if (error) throw error;
        await logEvent('Inventario', `${i ? 'Actualizó' : 'Agregó'} ítem: ${nombre} (${cantidad} ${data.estado_reposicion})`); toast(i ? 'Ítem actualizado' : 'Ítem agregado'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarInventario(id) {
    const i = (state.data.inventario || []).find((x) => Number(x.id) === Number(id)); if (!i || !esConserje()) return;
    confirmModal('Eliminar ítem de inventario', `¿Eliminar “${i.nombre}” del inventario?`, async () => {
      const { error } = await sb.from('inventario').delete().eq('id', Number(id)); if (error) throw error;
      await logEvent('Inventario', `Eliminó ítem: ${i.nombre}`); toast('Ítem eliminado'); await loadAll(); renderPage();
    }, 'Eliminar');
  }
  function openSolicitarReposicionModal(itemId) {
    const i = (state.data.inventario || []).find((x) => Number(x.id) === Number(itemId)); if (!i || !esConserje()) return;
    if (i.estado_reposicion !== 'Por pedir') return toast('Solo se puede solicitar reposición de ítems marcados “Por pedir”.', 'error');
    if (solicitudPendienteDeItem(i)) return toast('Ya existe una solicitud pendiente para este ítem.', 'warn');
    openModal({
      title: 'Solicitar reposición a administración', size: 'sm', submitText: 'Enviar solicitud',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(i.nombre)}</b><div class="text-xs text-secundario mt-1">${esc(i.categoria)} · stock actual: ${Number(i.cantidad || 0)}</div></div>${inp('cantidad', 'Cantidad solicitada', { type: 'number', value: 1, attrs: 'min="1" step="1" inputmode="numeric"' })}<p class="text-[11px] text-secundario">La solicitud quedará <b>Pendiente</b> y administración la avanzará a Comprado y Entregado.</p>`,
      onSubmit: async (fd) => {
        const cantidad = Math.trunc(Number(formNum(fd, 'cantidad') || 0)); if (cantidad <= 0) throw new Error('Ingresa una cantidad mayor a cero.');
        const { error } = await sb.from('solicitudes_reposicion').insert({ item_id: Number(i.id), nombre_producto: i.nombre, categoria: i.categoria, foto_url: i.foto_storage_path || null, cantidad_solicitada: cantidad, solicitado_por: uid(), solicitado_por_nombre: state.perfil.nombre }); if (error) throw error;
        await logEvent('Inventario', `Solicitó reposición: ${i.nombre} × ${cantidad}`); toast('Solicitud de reposición enviada'); await loadAll(); renderPage();
      }
    });
  }
  function waListaPorPedir() {
    const msg = mensajeListaPorPedir(); if (!msg) return toast('No hay ítems marcados “Por pedir”.', 'warn');
    openModal({
      title: 'Lista de reposición · WhatsApp', size: 'lg', submitText: 'Abrir WhatsApp', cancelText: 'Cerrar',
      html: `<p class="text-xs text-secundario">Se abrirá WhatsApp con el mensaje listo para enviar al proveedor o administración.</p><textarea class="form-input font-mono text-xs" rows="12" readonly>${esc(msg)}</textarea>`,
      onSubmit: async () => { openWaLibre(msg); }
    });
  }

  /* ============================ REPOSICIÓN DE INVENTARIO ============================ */
  function pageReposicion() {
    if (!esAdmin() && !esConserje()) return emptyState('📦', 'Acceso restringido');
    const all = solicitudesReposicionVisibles(); const f = state.ui.repFilter || 'Pendiente';
    const list = all.filter((s) => f === 'Todos' || s.estado === f);
    const counts = { Todos: all.length, Pendiente: all.filter((s) => s.estado === 'Pendiente').length, Comprado: all.filter((s) => s.estado === 'Comprado').length, Entregado: all.filter((s) => s.estado === 'Entregado').length };
    return `<div class="space-y-4">
      ${esConserje() ? pageHeadActions([`<button type="button" class="btn-primary" onclick="App.go('inventario')">🧰 Ir al inventario</button>`]) : ''}
      ${filterBar(chips([['Todos', `Todas (${counts.Todos})`], ['Pendiente', `Pendientes (${counts.Pendiente})`], ['Comprado', `Compradas (${counts.Comprado})`], ['Entregado', `Entregadas (${counts.Entregado})`]], f, 'App.setRepFilter'))}
      <p class="text-xs text-secundario px-1">${esAdmin() ? 'Solicitudes de reposición enviadas por conserjería. Avanza cada solicitud de Pendiente → Comprado → Entregado.' : 'Tus solicitudes de reposición. Administración las revisa y actualiza su estado.'}</p>
      ${list.length ? `<div class="space-y-3">${list.map((s) => {
        const puedeComprado = esAdmin() && s.estado === 'Pendiente'; const puedeEntregado = esAdmin() && s.estado !== 'Entregado';
        return `<article class="card p-4 flex flex-col sm:flex-row gap-3.5">
          ${s.foto_url ? `<div class="w-full sm:w-24 h-36 sm:h-24 rounded-2xl overflow-hidden shrink-0">${photoHtml(s.foto_url, 'w-full h-full object-cover', s.nombre_producto)}</div>` : ''}
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2 flex-wrap">${pill(s.estado)}<span class="pill bg-slate-100 text-slate-600">${esc(s.categoria || '—')}</span><span class="pill bg-azulSuave text-primarioOscuro">× ${Number(s.cantidad_solicitada || 1)}</span></div>
            <h3 class="font-extrabold text-principal text-sm sm:text-base mt-1.5">${esc(s.nombre_producto)}</h3>
            <div class="text-[11px] text-secundario mt-1 leading-relaxed">📅 ${esc(fmtDT(s.fecha))} · Solicitó: ${esc(s.solicitado_por_nombre || 'Conserjería')}${s.actualizado ? ` · Actualizado ${esc(fmtDT(s.actualizado))}` : ''}</div>
            ${esAdmin() ? `<div class="flex flex-wrap gap-2 mt-3">${puedeComprado ? `<button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.cambiarEstadoReposicion(${Number(s.id)}, 'Comprado')">🛒 Marcar comprado</button>` : ''}${puedeEntregado ? `<button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.cambiarEstadoReposicion(${Number(s.id)}, 'Entregado')">✓ Marcar entregado</button>` : ''}</div>` : ''}
          </div>
        </article>`;
      }).join('')}</div>` : emptyState('📦', 'Sin solicitudes de reposición', esAdmin() ? 'Cuando conserjería solicite reposición de un ítem “Por pedir” aparecerá aquí.' : 'Para solicitar reposición, marca un ítem como “Por pedir” en el inventario y pulsa “Solicitar reposición”.')}
    </div>`;
  }
  function setRepFilter(v) { state.ui.repFilter = v; renderPage(); }
  async function cambiarEstadoReposicion(id, estado) {
    if (!esAdmin()) return;
    const s = (state.data.solicitudes_reposicion || []).find((x) => Number(x.id) === Number(id)); if (!s) return;
    try {
      const { error } = await sb.from('solicitudes_reposicion').update({ estado, actualizado: nowIso() }).eq('id', Number(id)); if (error) throw error;
      await logEvent('Inventario', `Solicitud de reposición #${id} (${s.nombre_producto}) → ${estado}`); toast(`Solicitud marcada como ${estado.toLowerCase()}`); await loadAll(); renderPage();
    } catch (e) { console.error(e); toast(e.message || 'No se pudo actualizar la solicitud', 'error'); }
  }

  /* ============================ CHECKLIST DIARIO ============================ */
  function pageChecklist() {
    if (!esConserje()) return emptyState('✅', 'Módulo de conserjería', 'Solo conserjería puede gestionar el checklist diario.');
    const fecha = state.ui.checklistFecha || todayISO(), turno = state.ui.checklistTurno || 'Mañana';
    const soloAbiertos = !!state.ui.checklistSoloAbiertos;
    const allRegs = (state.data.checklist_registros || []).slice().sort((a, b) => String(b.fecha || '').localeCompare(String(a.fecha || '')) || (TURNOS.indexOf(a.turno) - TURNOS.indexOf(b.turno)) || Number(b.id) - Number(a.id));
    const regs = soloAbiertos ? allRegs.filter((r) => r.estado !== 'Finalizado') : allRegs;
    const existente = allRegs.find((r) => r.fecha === fecha && r.turno === turno);
    const plantilla = (state.data.checklist_plantilla || []).filter((p) => p.activo !== false);
    return `<div class="space-y-4">
      <div class="card p-4 space-y-3">
        <div class="flex flex-col sm:flex-row sm:items-end gap-3">
          <label class="block sm:w-52"><span class="form-label">Fecha del checklist</span><input type="date" id="checklist-fecha" class="form-input" value="${esc(fecha)}" onchange="App.setChecklistFecha(this.value)"></label>
          <div class="flex-1"><span class="form-label">Turno</span>${chips(TURNOS, turno, 'App.setChecklistTurno')}</div>
          <button type="button" class="btn-primary ${existente ? 'opacity-60' : ''}" onclick="App.iniciarTurnoTurno()" ${existente ? 'disabled' : ''}>${existente ? '✓ Turno ya iniciado' : '▶ Iniciar turno'}</button>
        </div>
        <div class="flex flex-wrap gap-2 pt-1">
          <button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.openPlantillaModal()">＋ Agregar función a plantilla (${plantilla.length})</button>
          <button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs" onclick="App.exportChecklistCSV()">⬇ Exportar CSV semanal</button>
          <button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs" onclick="App.toggleChecklistAbiertos()">${soloAbiertos ? 'Ver todos los turnos' : 'Ver solo turnos abiertos'}</button>
        </div>
      </div>
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold leading-relaxed">✅ Al iniciar un turno se crean todas las tareas de la plantilla. Marca cada tarea al completarla; el checklist queda registrado para el reporte semanal.</div>
      ${regs.length ? `<div class="space-y-4">${regs.slice(0, 25).map((r) => {
        const items = (state.data.checklist_items || []).filter((it) => Number(it.registro_id) === Number(r.id)).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0) || Number(a.id) - Number(b.id));
        const hechos = items.filter((it) => it.hecho).length; const pct = items.length ? Math.round((hechos / items.length) * 100) : 0;
        const fin = r.estado === 'Finalizado';
        return `<article class="card overflow-hidden ${r.fecha === fecha && r.turno === turno ? 'ring-2 ring-primario/40' : ''}">
          <div class="p-4 sm:p-5 border-b border-borde flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div><div class="flex items-center gap-2 flex-wrap"><span class="text-base font-black text-principal">${esc(r.turno)}</span><span class="pill bg-slate-100 text-slate-700">📅 ${esc(fmtD(r.fecha))}</span>${pill(r.estado)}${r.fecha === fecha && r.turno === turno ? pill('Seleccionado', 'violet') : ''}</div><div class="text-xs text-secundario mt-1.5">Encargado: <b class="text-principal">${esc(r.encargado_nombre || '—')}</b> · ${hechos}/${items.length} tarea(s)${r.cerrado_el ? ` · Cerrado ${esc(fmtDT(r.cerrado_el))} por ${esc(r.cerrado_por_nombre || '—')}` : ''}</div></div>
            <div class="flex items-center gap-2 sm:w-56 shrink-0"><div class="flex-1 h-2.5 rounded-full bg-slate-100 overflow-hidden"><div class="h-full rounded-full ${pct === 100 ? 'bg-exito' : 'bg-primario'}" style="width:${pct}%"></div></div><span class="text-xs font-black text-principal w-10 text-right">${pct}%</span></div>
          </div>
          <div class="p-4 sm:p-5 space-y-3">
            ${items.length ? `<ul class="space-y-1.5">${items.map((it) => `<li class="flex items-start gap-2.5 rounded-2xl border border-borde px-3 py-2.5 ${it.hecho ? 'bg-exitoFondo/50' : 'bg-white'}">
              <button type="button" class="mt-0.5 w-6 h-6 rounded-lg border-2 ${it.hecho ? 'bg-exito border-exito text-white' : 'border-slate-300 text-transparent'} grid place-items-center text-xs font-black shrink-0 disabled:opacity-60" ${fin ? 'disabled' : ''} onclick="App.toggleChecklistItem(${Number(it.id)})" title="${fin ? 'Turno finalizado' : 'Marcar tarea'}">✓</button>
              <div class="flex-1 min-w-0"><div class="text-sm font-semibold ${it.hecho ? 'text-secundario line-through' : 'text-principal'} break-words">${esc(it.texto)}</div>${it.hora ? `<div class="text-[11px] text-exito font-bold mt-0.5">Hecho a las ${esc(fmtT(it.hora))}</div>` : ''}</div>
              ${fin ? '' : `<div class="flex gap-1 shrink-0"><button type="button" class="w-7 h-7 rounded-lg bg-slate-100 text-secundario text-xs" onclick="App.openItemChecklistModal(${Number(r.id)}, ${Number(it.id)})" title="Editar tarea">✏️</button><button type="button" class="w-7 h-7 rounded-lg bg-errorFondo text-error text-xs" onclick="App.eliminarItemChecklist(${Number(r.id)}, ${Number(it.id)})" title="Eliminar tarea">🗑️</button></div>`}
            </li>`).join('')}</ul>` : `<div class="rounded-2xl bg-slate-50 p-4 text-sm text-secundario text-center">Este turno no tiene tareas. Agrega una o revisa la plantilla.</div>`}
            ${r.nota ? `<div class="rounded-2xl bg-amber-50 border border-amber-200 px-3.5 py-2.5 text-xs text-pendiente leading-relaxed"><b>Nota:</b> ${esc(r.nota)}</div>` : ''}
            ${fin ? '' : `<div class="flex flex-wrap gap-2 pt-1">
              <button type="button" class="btn-soft !py-2 !px-3.5 !text-xs" onclick="App.openAgregarItemChecklistModal(${Number(r.id)})">＋ Agregar tarea</button>
              <button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs" onclick="App.openNotaChecklistModal(${Number(r.id)})">📝 ${r.nota ? 'Editar nota' : 'Agregar nota'}</button>
              <button type="button" class="btn-primary !py-2 !px-3.5 !text-xs" onclick="App.finalizarTurnoChecklist(${Number(r.id)})">✓ Finalizar turno</button>
            </div>`}
          </div>
        </article>`;
      }).join('')}</div>${regs.length > 25 ? `<p class="text-center text-[11px] text-secundario">Mostrando los 25 turnos más recientes de ${regs.length}.</p>` : ''}` : emptyState('✅', soloAbiertos ? 'No hay turnos abiertos' : 'Aún no hay checklists', 'Inicia un turno para crear el checklist con la plantilla actual.')}
    </div>`;
  }
  function setChecklistFecha(v) { state.ui.checklistFecha = v || todayISO(); renderPage(); }
  function setChecklistTurno(v) { state.ui.checklistTurno = v; renderPage(); }
  function toggleChecklistAbiertos() { state.ui.checklistSoloAbiertos = !state.ui.checklistSoloAbiertos; renderPage(); }
  async function iniciarTurnoTurno() {
    if (!esConserje()) return;
    const fecha = state.ui.checklistFecha || todayISO(), turno = state.ui.checklistTurno || 'Mañana';
    if ((state.data.checklist_registros || []).some((r) => r.fecha === fecha && r.turno === turno)) return toast('Ese turno ya fue iniciado.', 'warn');
    const plantilla = (state.data.checklist_plantilla || []).filter((p) => p.activo !== false).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0));
    try {
      const { data: created, error } = await sb.from('checklist_registros').insert({ fecha, turno, encargado: uid(), encargado_nombre: state.perfil.nombre }).select('id').single(); if (error) throw error;
      if (plantilla.length) {
        const rows = plantilla.map((p, idx) => ({ registro_id: created.id, texto: p.texto, orden: idx + 1 }));
        const { error: ei } = await sb.from('checklist_items').insert(rows); if (ei) throw ei;
      }
      await logEvent('Checklist', `Inició checklist ${turno} del ${fecha}`); toast(`Turno ${turno} iniciado`); await loadAll(); renderPage();
    } catch (e) { console.error(e); toast(e.message || 'No se pudo iniciar el turno', 'error'); }
  }
  async function toggleChecklistItem(itemId) {
    if (!esConserje()) return;
    const item = (state.data.checklist_items || []).find((x) => Number(x.id) === Number(itemId)); if (!item) return;
    const reg = (state.data.checklist_registros || []).find((r) => Number(r.id) === Number(item.registro_id)); if (!reg || reg.estado === 'Finalizado') return toast('El turno ya está finalizado.', 'warn');
    const nuevo = !item.hecho;
    try {
      const { error } = await sb.from('checklist_items').update({ hecho: nuevo, hora: nuevo ? nowDbTime() : null }).eq('id', Number(itemId)); if (error) throw error;
      const siblings = (state.data.checklist_items || []).filter((x) => Number(x.registro_id) === Number(reg.id));
      if (nuevo && siblings.length && siblings.every((x) => Number(x.id) === Number(itemId) ? true : x.hecho)) {
        await logEvent('Checklist', `Completó todas las tareas del turno ${reg.turno} (${reg.fecha})`);
      }
      await loadAll(); renderPage();
    } catch (e) { console.error(e); toast(e.message || 'No se pudo actualizar la tarea', 'error'); }
  }
  function openAgregarItemChecklistModal(registroId) {
    if (!esConserje()) return;
    openModal({
      title: 'Agregar tarea al turno', size: 'sm', submitText: 'Agregar tarea',
      html: `${inp('texto', 'Descripción de la tarea', { placeholder: 'Ej. Revisar presión de bombas' })}`,
      onSubmit: async (fd) => {
        const texto = formVal(fd, 'texto'); if (!texto) throw new Error('Ingresa la tarea.');
        const reg = (state.data.checklist_registros || []).find((r) => Number(r.id) === Number(registroId)); if (!reg || reg.estado === 'Finalizado') throw new Error('El turno ya está finalizado.');
        const maxOrden = (state.data.checklist_items || []).filter((x) => Number(x.registro_id) === Number(registroId)).reduce((m, x) => Math.max(m, Number(x.orden || 0)), 0);
        const { error } = await sb.from('checklist_items').insert({ registro_id: Number(registroId), texto, orden: maxOrden + 1 }); if (error) throw error;
        await logEvent('Checklist', `Agregó tarea al turno ${reg.turno}: ${texto}`); toast('Tarea agregada'); await loadAll(); renderPage();
      }
    });
  }
  function openItemChecklistModal(registroId, itemId) {
    if (!esConserje()) return;
    const item = (state.data.checklist_items || []).find((x) => Number(x.id) === Number(itemId)); if (!item) return;
    openModal({
      title: 'Editar tarea del turno', size: 'sm', submitText: 'Guardar cambio',
      html: `${inp('texto', 'Descripción de la tarea', { value: item.texto })}`,
      onSubmit: async (fd) => {
        const texto = formVal(fd, 'texto'); if (!texto) throw new Error('Ingresa la tarea.');
        const { error } = await sb.from('checklist_items').update({ texto }).eq('id', Number(itemId)); if (error) throw error;
        await logEvent('Checklist', `Editó tarea del checklist: "${item.texto}" → "${texto}"`); toast('Tarea actualizada'); await loadAll(); renderPage();
      }
    });
  }
  function eliminarItemChecklist(registroId, itemId) {
    if (!esConserje()) return;
    const item = (state.data.checklist_items || []).find((x) => Number(x.id) === Number(itemId)); if (!item) return;
    confirmModal('Eliminar tarea', `¿Eliminar “${item.texto}” de este turno?`, async () => {
      const { error } = await sb.from('checklist_items').delete().eq('id', Number(itemId)); if (error) throw error;
      await logEvent('Checklist', `Eliminó tarea del checklist: ${item.texto}`); toast('Tarea eliminada'); await loadAll(); renderPage();
    }, 'Eliminar');
  }
  function openNotaChecklistModal(registroId) {
    if (!esConserje()) return;
    const reg = (state.data.checklist_registros || []).find((r) => Number(r.id) === Number(registroId)); if (!reg) return;
    openModal({
      title: `Nota del turno ${reg.turno}`, size: 'md', submitText: 'Guardar nota',
      html: `${ta('nota', 'Nota / observaciones del turno', { value: reg.nota || '', placeholder: 'Novedades, pendientes o incidencias del turno…', attrs: 'rows="5"' })}`,
      onSubmit: async (fd) => {
        const nota = formVal(fd, 'nota');
        const { error } = await sb.from('checklist_registros').update({ nota }).eq('id', Number(registroId)); if (error) throw error;
        await logEvent('Checklist', `Actualizó nota del turno ${reg.turno} (${reg.fecha}): ${nota.slice(0, 80)}`); toast('Nota guardada'); await loadAll(); renderPage();
      }
    });
  }
  function finalizarTurnoChecklist(registroId) {
    if (!esConserje()) return;
    const reg = (state.data.checklist_registros || []).find((r) => Number(r.id) === Number(registroId)); if (!reg || reg.estado === 'Finalizado') return;
    const items = (state.data.checklist_items || []).filter((x) => Number(x.registro_id) === Number(registroId)); const hechos = items.filter((x) => x.hecho).length;
    confirmModal('Finalizar turno de checklist', `¿Finalizar el turno ${reg.turno} del ${reg.fecha}? Se completaron ${hechos} de ${items.length} tareas.`, async () => {
      const { error } = await sb.from('checklist_registros').update({ estado: 'Finalizado', cerrado_por: uid(), cerrado_por_nombre: state.perfil.nombre, cerrado_el: nowIso() }).eq('id', Number(registroId)); if (error) throw error;
      await logEvent('Checklist', `Finalizó turno ${reg.turno} del ${reg.fecha} (${hechos}/${items.length} tareas)`); toast('Turno finalizado'); await loadAll(); renderPage();
    }, 'Finalizar turno', false);
  }
  function openPlantillaModal() {
    if (!esConserje()) return;
    const plantilla = (state.data.checklist_plantilla || []).filter((p) => p.activo !== false).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0));
    openModal({
      title: 'Plantilla de funciones del checklist', size: 'lg', submitText: 'Agregar función',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 space-y-1.5 max-h-56 overflow-y-auto">${plantilla.length ? plantilla.map((p, idx) => `<div class="flex items-start gap-2 text-xs text-principal"><span class="font-black text-secundario w-5 shrink-0">${idx + 1}.</span><span>${esc(p.texto)}</span></div>`).join('') : '<div class="text-xs text-secundario">La plantilla está vacía.</div>'}</div><p class="text-[11px] text-secundario">Las funciones agregadas se incluirán en los próximos turnos que inicies.</p>${inp('texto', 'Nueva función para la plantilla', { placeholder: 'Ej. Revisar limpieza de ascensor' })}`,
      onSubmit: async (fd) => {
        const texto = formVal(fd, 'texto'); if (!texto) throw new Error('Ingresa la nueva función.');
        const maxOrden = (state.data.checklist_plantilla || []).reduce((m, p) => Math.max(m, Number(p.orden || 0)), 0);
        const { error } = await sb.from('checklist_plantilla').insert({ texto, orden: maxOrden + 1 }); if (error) throw error;
        await logEvent('Checklist', `Agregó función a la plantilla: ${texto}`); toast('Función agregada a la plantilla'); await loadAll(); renderPage();
      }
    });
  }
  function exportChecklistCSV() {
    const desde = datePlus(-6), hasta = todayISO();
    const regs = (state.data.checklist_registros || []).filter((r) => { const f = String(r.fecha || '').slice(0, 10); return f >= desde && f <= hasta; });
    if (!regs.length) return toast('No hay turnos de checklist en los últimos 7 días.', 'warn');
    const rows = [];
    regs.sort((a, b) => String(a.fecha || '').localeCompare(String(b.fecha || '')) || TURNOS.indexOf(a.turno) - TURNOS.indexOf(b.turno)).forEach((r) => {
      const items = (state.data.checklist_items || []).filter((it) => Number(it.registro_id) === Number(r.id)).slice().sort((a, b) => Number(a.orden || 0) - Number(b.orden || 0));
      if (items.length) items.forEach((it) => rows.push([r.fecha, r.turno, it.texto, it.hecho ? 'Sí' : 'No', it.hora ? fmtT(it.hora) : '', r.encargado_nombre || '', r.estado, r.nota || '']));
      else rows.push([r.fecha, r.turno, '(sin tareas)', '', '', r.encargado_nombre || '', r.estado, r.nota || '']);
    });
    downloadCSV(`checklist_semanal_${desde}_a_${hasta}.csv`, ['Fecha', 'Turno', 'Tarea', 'Hecho', 'Hora', 'Encargado', 'Estado del turno', 'Nota'], rows);
  }

  /* ============================ PRIVADOS DEL CONSERJE (localStorage) ============================ */
  const PRIV_KEY = 'conserje_privado';
  const privArray = (x) => (Array.isArray(x) ? x : []);
  function loadPrivate() {
    let raw = null;
    try { raw = JSON.parse(localStorage.getItem(PRIV_KEY) || 'null'); } catch (e) {}
    state.priv = {
      tareas: privArray(raw?.tareas), historial: privArray(raw?.historial), trabajos: privArray(raw?.trabajos),
      mantenimientos: privArray(raw?.mantenimientos), alarmas: privArray(raw?.alarmas)
    };
  }
  function savePrivate() { try { localStorage.setItem(PRIV_KEY, JSON.stringify(state.priv)); } catch (e) { toast('No se pudo guardar en este dispositivo', 'error'); } }
  function privNextId() { return Date.now() * 1000 + Math.floor(Math.random() * 1000); }
  function tareaElapsed(t) { return Math.max(0, Number(t.acumuladoSeg || 0) + (t.enCurso && t.inicioMs ? (Date.now() - Number(t.inicioMs)) / 1000 : 0)); }
  function updateTimerDom() {
    document.querySelectorAll('[data-timer-id]').forEach((el) => {
      const t = (state.priv?.tareas || []).find((x) => String(x.id) === String(el.dataset.timerId));
      if (t) el.textContent = fmtDur(tareaElapsed(t));
    });
  }
  function botonNotificaciones() { return 'Notification' in window ? Notification.permission : 'unsupported'; }
  async function pedirPermisoNotif() {
    if (!('Notification' in window)) return false;
    if (Notification.permission === 'granted') return true;
    if (Notification.permission === 'denied') return false;
    try { const p = await Notification.requestPermission(); return p === 'granted'; } catch (e) { return false; }
  }
  function avisarAlarma(a) {
    const body = a.descripcion || 'Recordatorio de conserjería';
    if ('Notification' in window && Notification.permission === 'granted') {
      try { new Notification(`⏰ ${a.titulo}`, { body, tag: 'alarma-' + a.id }); return; } catch (e) {}
    }
    toast(`⏰ ${a.titulo} · ${body}`, 'warn');
  }
  function checkAlarms() {
    if (!state.perfil || !esConserje()) return;
    const now = new Date();
    (state.priv.alarmas || []).forEach((a) => {
      if (!a.activa || state.firedAlarms.has(a.id)) return;
      const d = new Date(String(a.disparaEl || '').replace(' ', 'T'));
      if (!isNaN(d.getTime()) && d <= now) { state.firedAlarms.add(a.id); avisarAlarma(a); }
    });
  }
  function startAlarmWatcher() {
    stopAlarmWatcher();
    if (!esConserje()) return;
    checkAlarms();
    state.alarmTimer = setInterval(checkAlarms, 60000);
  }
  function stopAlarmWatcher() { if (state.alarmTimer) { clearInterval(state.alarmTimer); state.alarmTimer = null; } }
  function isoToLocalInput(iso) {
    const d = iso ? new Date(iso) : new Date(); if (isNaN(d.getTime())) return `${todayISO()}T${nowHM()}`;
    return `${localISO(d)}T${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
  }

  /* ---------- Rutinas (cronómetro privado) ---------- */
  function pageRutinas() {
    if (!esConserje()) return emptyState('⏱️', 'Módulo privado de conserjería', 'Tus rutinas y tiempos se guardan solo en este dispositivo.');
    const tareas = state.priv.tareas || []; const hist = (state.priv.historial || []).slice().sort((a, b) => String(b.fin || '').localeCompare(String(a.fin || '')) || Number(b.id) - Number(a.id));
    const activa = tareas.find((t) => t.enCurso);
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openRutinaModal()">＋ Nueva rutina</button>`, activa ? `<button type="button" class="btn-soft" onclick="App.pausarTarea(${activa.id})">⏸ Pausar rutina en curso</button>` : ''])}
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold leading-relaxed">⏱️ Registro privado de tus tareas y tiempos. Se guarda solo en este dispositivo y nunca se envía al edificio. Al iniciar otra rutina, la anterior se pausa y registra su tiempo.</div>
      ${tareas.length ? `<div class="grid sm:grid-cols-2 gap-3.5">${tareas.map((t) => `<article class="card p-4 flex flex-col gap-3 ${t.enCurso ? 'ring-2 ring-primario/40' : ''}">
        <div class="flex items-start justify-between gap-2"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap"><h3 class="font-extrabold text-principal text-sm leading-snug">${esc(t.nombre)}</h3>${t.enCurso ? pill('En curso', 'green') : pill('En pausa', 'slate')}</div><div class="text-[11px] text-secundario mt-1">Creada ${esc(fmtDT(t.creado))}</div></div><span class="text-2xl font-black text-primarioOscuro tabular-nums shrink-0" data-timer-id="${esc(String(t.id))}">${fmtDur(tareaElapsed(t))}</span></div>
        <div class="flex flex-wrap gap-2">${t.enCurso ? `<button type="button" class="btn-primary !py-2 !px-3 !text-xs" onclick="App.pausarTarea(${t.id})">⏸ Pausar</button>` : `<button type="button" class="btn-primary !py-2 !px-3 !text-xs" onclick="App.iniciarTarea(${t.id})">▶ Iniciar</button>`}<button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarTarea(${t.id})">Eliminar</button></div>
      </article>`).join('')}</div>` : emptyState('⏱️', 'Sin rutinas todavía', 'Crea tu primera rutina para medir tiempos de limpieza, rondas o tareas del día.')}
      <section>
        <div class="flex items-center justify-between gap-2 mb-2 px-1"><h2 class="text-sm font-extrabold text-principal">Historial de tiempos (${hist.length})</h2>${hist.length ? `<button type="button" class="text-xs font-extrabold text-error" onclick="App.limpiarHistorialRutinas()">Limpiar historial</button>` : ''}</div>
        ${hist.length ? `<div class="space-y-2">${hist.slice(0, 30).map((h) => `<div class="card p-3.5 flex items-center justify-between gap-3"><div class="min-w-0"><div class="font-bold text-principal text-sm truncate">${esc(h.tareaNombre)}</div><div class="text-[11px] text-secundario mt-0.5">📅 ${esc(fmtD(h.fecha))}${h.inicio || h.fin ? ` · ${esc(h.inicio || '—')} → ${esc(h.fin || '—')}` : ''}</div></div><span class="pill bg-azulSuave text-primarioOscuro shrink-0">${fmtDur(h.duracionSeg)}</span></div>`).join('')}</div>` : `<div class="card p-5 text-center text-sm text-secundario">Aún no hay tiempos registrados.</div>`}
      </section>
    </div>`;
  }
  function openRutinaModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Nueva rutina', size: 'sm', submitText: 'Crear rutina',
      html: `${inp('nombre', 'Nombre de la rutina', { placeholder: 'Ej. Limpieza de lobby' })}`,
      onSubmit: async (fd) => {
        const nombre = formVal(fd, 'nombre'); if (!nombre) throw new Error('Ingresa un nombre para la rutina.');
        if ((state.priv.tareas || []).some((t) => String(t.nombre || '').toLowerCase() === nombre.toLowerCase())) throw new Error('Ya existe una rutina con ese nombre.');
        state.priv.tareas.push({ id: privNextId(), nombre, acumuladoSeg: 0, enCurso: false, inicioMs: null, creado: nowIso() }); savePrivate(); toast('Rutina creada'); renderPage();
      }
    });
  }
  function cerrarSesionRutina(t, ahoraMs) {
    const inicio = Number(t.inicioMs) || ahoraMs; const duracion = Math.max(0, Math.floor((ahoraMs - inicio) / 1000));
    t.acumuladoSeg = Number(t.acumuladoSeg || 0) + duracion; t.enCurso = false; t.inicioMs = null;
    if (duracion > 0) {
      const dIni = new Date(inicio), dFin = new Date(ahoraMs);
      state.priv.historial.unshift({ id: privNextId(), tareaId: t.id, tareaNombre: t.nombre, fecha: localISO(dFin), duracionSeg: duracion, inicio: `${pad2(dIni.getHours())}:${pad2(dIni.getMinutes())}`, fin: `${pad2(dFin.getHours())}:${pad2(dFin.getMinutes())}` });
    }
  }
  function iniciarTarea(id) {
    if (!esConserje()) return;
    const t = (state.priv.tareas || []).find((x) => String(x.id) === String(id)); if (!t || t.enCurso) return;
    const ahora = Date.now();
    (state.priv.tareas || []).forEach((x) => { if (x.enCurso) cerrarSesionRutina(x, ahora); });
    t.enCurso = true; t.inicioMs = ahora; savePrivate(); renderPage();
  }
  function pausarTarea(id) {
    if (!esConserje()) return;
    const t = (state.priv.tareas || []).find((x) => String(x.id) === String(id)); if (!t || !t.enCurso) return;
    cerrarSesionRutina(t, Date.now()); savePrivate(); renderPage();
  }
  function eliminarTarea(id) {
    if (!esConserje()) return;
    const t = (state.priv.tareas || []).find((x) => String(x.id) === String(id)); if (!t) return;
    confirmModal('Eliminar rutina', `¿Eliminar la rutina “${t.nombre}”?${t.enCurso ? ' Se registrará el tiempo en curso en el historial.' : ''}`, async () => {
      if (t.enCurso) cerrarSesionRutina(t, Date.now());
      state.priv.tareas = (state.priv.tareas || []).filter((x) => String(x.id) !== String(id)); savePrivate(); toast('Rutina eliminada'); renderPage();
    }, 'Eliminar');
  }
  function limpiarHistorialRutinas() {
    if (!esConserje()) return;
    confirmModal('Limpiar historial', '¿Borrar todo el historial de tiempos de rutinas? Esta acción no se puede deshacer.', async () => {
      state.priv.historial = []; savePrivate(); toast('Historial limpiado'); renderPage();
    }, 'Limpiar');
  }

  /* ---------- Trabajos adicionales (privado) ---------- */
  function pageTrabajos() {
    if (!esConserje()) return emptyState('💼', 'Módulo privado de conserjería', 'Tus trabajos adicionales se guardan solo en este dispositivo.');
    const list = (state.priv.trabajos || []).slice().sort((a, b) => String(b.fecha || '').localeCompare(String(a.fecha || '')) || Number(b.id) - Number(a.id));
    const total = list.reduce((a, t) => a + Number(t.monto || 0), 0);
    const mes = currentMonth(); const totalMes = list.filter((t) => String(t.fecha || '').startsWith(mes)).reduce((a, t) => a + Number(t.monto || 0), 0);
    return `<div class="space-y-4">
      ${pageHeadActions([`<button type="button" class="btn-primary" onclick="App.openTrabajoModal()">＋ Registrar trabajo</button>`])}
      <div class="grid grid-cols-2 gap-3">
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Total registrado</div><div class="text-2xl font-black text-principal mt-1">${money(total)}</div><div class="text-[11px] text-secundario">${list.length} trabajo(s)</div></div>
        <div class="card p-4"><div class="text-[11px] font-extrabold text-secundario uppercase tracking-wide">Este mes (${esc(mes)})</div><div class="text-2xl font-black text-primarioOscuro mt-1">${money(totalMes)}</div><div class="text-[11px] text-secundario">Ingresos adicionales</div></div>
      </div>
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold leading-relaxed">💼 Este trabajo vive únicamente en este dispositivo. Administración y residentes no pueden verlo.</div>
      ${list.length ? `<div class="space-y-2.5">${list.map((t) => `<article class="card p-4 flex items-start justify-between gap-3"><div class="min-w-0"><div class="font-extrabold text-principal text-sm leading-snug">${esc(t.descripcion)}</div><div class="flex items-center gap-1.5 flex-wrap mt-1.5">${t.deptoCliente ? `<span class="pill bg-azulSuave text-primarioOscuro">Depto. / Cliente: ${esc(t.deptoCliente)}</span>` : ''}<span class="pill bg-slate-100 text-slate-600">📅 ${esc(fmtD(t.fecha))}</span></div>${t.notas ? `<p class="text-xs text-secundario mt-1.5 leading-relaxed">${esc(t.notas)}</p>` : ''}<div class="text-[11px] text-secundario mt-1">Registrado ${esc(fmtDT(t.creado))}</div></div><div class="text-right shrink-0"><div class="text-lg font-black text-primarioOscuro">${money(t.monto)}</div><button type="button" class="mt-2 text-[11px] font-extrabold text-error" onclick="App.eliminarTrabajo(${t.id})">Eliminar</button></div></article>`).join('')}</div>` : emptyState('💼', 'Sin trabajos adicionales', 'Registra los trabajos que hagas por fuera para llevar tu control personal en soles.')}
    </div>`;
  }
  function openTrabajoModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Registrar trabajo adicional', size: 'md', submitText: 'Guardar trabajo',
      html: `${inp('descripcion', 'Descripción del trabajo', { placeholder: 'Ej. Instalación de cortina' })}${inp('deptoCliente', 'Departamento / Cliente', { placeholder: 'Ej. 302 o nombre del cliente' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${inp('fecha', 'Fecha', { type: 'date', value: todayISO() })}${inp('monto', 'Monto (S/)', { type: 'number', value: '', placeholder: '0.00', attrs: 'step="0.01" min="0" inputmode="decimal"' })}</div>${ta('notas', 'Notas', { placeholder: 'Detalles, materiales, condiciones de pago…' })}`,
      onSubmit: async (fd) => {
        const descripcion = formVal(fd, 'descripcion'); const monto = Number(formNum(fd, 'monto') || 0);
        if (!descripcion) throw new Error('Ingresa la descripción del trabajo.'); if (monto < 0) throw new Error('El monto no puede ser negativo.');
        state.priv.trabajos.push({ id: privNextId(), descripcion, deptoCliente: formVal(fd, 'deptoCliente'), fecha: formVal(fd, 'fecha') || todayISO(), notas: formVal(fd, 'notas'), monto, creado: nowIso() });
        savePrivate(); toast('Trabajo registrado'); renderPage();
      }
    });
  }
  function eliminarTrabajo(id) {
    if (!esConserje()) return;
    const t = (state.priv.trabajos || []).find((x) => String(x.id) === String(id)); if (!t) return;
    confirmModal('Eliminar trabajo', `¿Eliminar “${t.descripcion}” (${money(t.monto)})?`, async () => {
      state.priv.trabajos = (state.priv.trabajos || []).filter((x) => String(x.id) !== String(id)); savePrivate(); toast('Trabajo eliminado'); renderPage();
    }, 'Eliminar');
  }

  /* ---------- Mantenimientos programados y alarmas (privado) ---------- */
  function pageMantenimientos() {
    if (!esConserje()) return emptyState('🔔', 'Módulo privado de conserjería', 'Tus mantenimientos y alarmas se guardan solo en este dispositivo.');
    const hoy = todayISO();
    const mants = (state.priv.mantenimientos || []).slice().sort((a, b) => String(a.proximoServicio || '').localeCompare(String(b.proximoServicio || '')));
    const alarmas = (state.priv.alarmas || []).slice().sort((a, b) => String(a.disparaEl || '').localeCompare(String(b.disparaEl || '')));
    const ahora = `${todayISO()} ${nowHM()}`; const permiso = botonNotificaciones();
    return `<div class="space-y-5">
      <div class="rounded-2xl bg-azulSuave/70 border border-azulDemoBorde/50 px-4 py-3 text-xs text-primarioOscuro font-semibold leading-relaxed">🔔 Cronograma de mantenimientos y alarmas rápidas privados de conserjería. Se guardan solo en este dispositivo${permiso === 'granted' ? ' y las alarmas muestran notificación local.' : '. Activa las notificaciones del navegador para recibir avisos locales.'}</div>
      <section>
        <div class="flex items-center justify-between gap-2 mb-3"><div><h2 class="text-base font-extrabold text-principal">🛠️ Mantenimientos programados</h2><p class="text-xs text-secundario">Piscina, bombas de agua y otros equipos</p></div><button type="button" class="btn-primary !py-2 !px-3.5 !text-xs shrink-0" onclick="App.openMantenimientoPrivadoModal()">＋ Agregar</button></div>
        ${mants.length ? `<div class="grid md:grid-cols-2 gap-3">${mants.map((m) => {
          const dias = daysUntil(m.proximoServicio); const vencido = dias != null && dias < 0; const proximo = dias != null && dias >= 0 && dias <= 7;
          return `<article class="card p-4 flex flex-col gap-2.5 ${vencido ? 'ring-2 ring-error/30' : proximo ? 'ring-2 ring-amber-300/50' : ''}">
            <div class="flex items-start justify-between gap-2"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap"><h3 class="font-extrabold text-principal text-sm">${esc(m.equipo)}</h3>${pill(m.tipo || 'Otro equipo', m.tipo === 'Piscina' ? 'blue' : m.tipo === 'Bombas de agua' ? 'cyan' : 'slate')}${vencido ? pill('Vencido', 'red') : proximo ? pill('Próximo', 'amber') : pill('Al día', 'green')}</div><div class="text-xs text-secundario mt-1">Cada ${esc(String(m.frecuenciaDias))} días · Último servicio: ${esc(fmtD(m.ultimoServicio))}</div></div><span class="pill bg-slate-900 text-white shrink-0">${esc(fmtD(m.proximoServicio))}</span></div>
            ${m.notas ? `<p class="text-xs text-secundario leading-relaxed">${esc(m.notas)}</p>` : ''}
            <div class="text-[11px] font-bold ${vencido ? 'text-error' : proximo ? 'text-pendiente' : 'text-exito'}">${dias == null ? '' : vencido ? `Atrasado ${Math.abs(dias)} día(s)` : dias === 0 ? 'Programado para hoy' : `Faltan ${dias} día(s)`}</div>
            <div class="flex flex-wrap gap-2 mt-auto pt-1"><button type="button" class="btn-soft !py-2 !px-3 !text-xs" onclick="App.openRegistrarServicioModal(${m.id})">✓ Registrar servicio</button><button type="button" class="btn-danger !py-2 !px-3 !text-xs" onclick="App.eliminarMantenimientoPrivado(${m.id})">Eliminar</button></div>
          </article>`;
        }).join('')}</div>` : `<div class="card p-6 text-center text-sm text-secundario">No hay mantenimientos programados. Agrega el primero para llevar el control de frecuencias.</div>`}
      </section>
      <section>
        <div class="flex items-center justify-between gap-2 mb-3"><div><h2 class="text-base font-extrabold text-principal">⏰ Alarmas rápidas</h2><p class="text-xs text-secundario">Recordatorios locales (llave de paso, cisterna, etc.)</p></div><button type="button" class="btn-primary !py-2 !px-3.5 !text-xs shrink-0" onclick="App.openAlarmaModal()">＋ Agregar</button></div>
        ${permiso === 'default' ? `<button type="button" class="btn-ghost !py-2 !px-3.5 !text-xs mb-3" onclick="App.activarNotificaciones()">🔔 Activar notificaciones del navegador</button>` : ''}
        ${alarmas.length ? `<div class="space-y-2.5">${alarmas.map((a) => { const disparada = String(a.disparaEl || '') <= ahora; const fired = state.firedAlarms.has(a.id) || disparada; return `<article class="card p-4 flex items-start justify-between gap-3 ${disparada ? 'bg-amber-50/60' : ''}"><div class="min-w-0"><div class="flex items-center gap-2 flex-wrap"><h3 class="font-extrabold text-principal text-sm">${esc(a.titulo)}</h3>${disparada ? pill('Disparada', 'amber') : pill('Programada', 'green')}</div><div class="text-xs font-bold text-primarioOscuro mt-1">⏰ ${esc(a.disparaEl)}</div>${a.descripcion ? `<p class="text-xs text-secundario mt-1 leading-relaxed">${esc(a.descripcion)}</p>` : ''}<div class="text-[11px] text-secundario mt-1">Creada ${esc(fmtDT(a.creada))}</div></div><button type="button" class="text-[11px] font-extrabold text-error shrink-0" onclick="App.eliminarAlarma(${a.id})">Eliminar</button></article>`; }).join('')}</div>` : `<div class="card p-6 text-center text-sm text-secundario">Sin alarmas rápidas. Agrega un recordatorio con fecha y hora.</div>`}
      </section>
    </div>`;
  }
  function openMantenimientoPrivadoModal() {
    if (!esConserje()) return;
    openModal({
      title: 'Programar mantenimiento preventivo', size: 'md', submitText: 'Guardar mantenimiento',
      html: `${inp('equipo', 'Equipo o zona', { placeholder: 'Ej. Bomba de agua principal' })}<div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${sel('tipo', 'Tipo', TIPOS_TRABAJO, 'Bombas de agua')}${inp('frecuenciaDias', 'Frecuencia (días)', { type: 'number', value: '30', attrs: 'min="1" step="1" inputmode="numeric"' })}</div>${inp('ultimoServicio', 'Último servicio', { type: 'date', value: todayISO(), hint: 'La próxima fecha se calcula sumando la frecuencia.' })}${ta('notas', 'Notas', { placeholder: 'Detalles del mantenimiento (opcional)' })}`,
      onMount: (form) => { form.elements.tipo?.addEventListener('change', (e) => { const f = form.elements.frecuenciaDias; if (!f) return; const t = e.target.value; if (t === 'Piscina') f.value = '30'; else if (t === 'Bombas de agua') f.value = '90'; else f.value = '180'; }); },
      onSubmit: async (fd) => {
        const equipo = formVal(fd, 'equipo'); const frecuencia = Math.trunc(Number(formNum(fd, 'frecuenciaDias') || 0)); const ultimo = formVal(fd, 'ultimoServicio') || todayISO();
        if (!equipo) throw new Error('Ingresa el equipo o zona.'); if (frecuencia <= 0) throw new Error('La frecuencia debe ser mayor a cero días.');
        state.priv.mantenimientos.push({ id: privNextId(), equipo, tipo: formVal(fd, 'tipo') || 'Otro equipo', frecuenciaDias: frecuencia, ultimoServicio: ultimo, proximoServicio: datePlus(frecuencia, ultimo), notas: formVal(fd, 'notas'), activo: true, creado: nowIso() });
        savePrivate(); toast('Mantenimiento programado'); renderPage();
      }
    });
  }
  function openRegistrarServicioModal(id) {
    if (!esConserje()) return;
    const m = (state.priv.mantenimientos || []).find((x) => String(x.id) === String(id)); if (!m) return;
    openModal({
      title: 'Registrar servicio realizado', size: 'sm', submitText: 'Registrar servicio',
      html: `<div class="rounded-2xl bg-slate-50 p-3.5 text-sm"><b class="text-principal">${esc(m.equipo)}</b><div class="text-xs text-secundario mt-1">Frecuencia: cada ${esc(String(m.frecuenciaDias))} días · Próximo actual: ${esc(fmtD(m.proximoServicio))}</div></div>${inp('fecha', 'Fecha del servicio', { type: 'date', value: todayISO() })}<p class="text-[11px] text-secundario">La próxima fecha se recalculará automáticamente: fecha + ${esc(String(m.frecuenciaDias))} días.</p>`,
      onSubmit: async (fd) => {
        const fecha = formVal(fd, 'fecha') || todayISO();
        m.ultimoServicio = fecha; m.proximoServicio = datePlus(Number(m.frecuenciaDias), fecha); m.activo = true; savePrivate(); toast(`Servicio registrado · Próximo: ${m.proximoServicio}`); renderPage();
      }
    });
  }
  function eliminarMantenimientoPrivado(id) {
    if (!esConserje()) return;
    const m = (state.priv.mantenimientos || []).find((x) => String(x.id) === String(id)); if (!m) return;
    confirmModal('Eliminar mantenimiento', `¿Eliminar el mantenimiento programado de “${m.equipo}”?`, async () => {
      state.priv.mantenimientos = (state.priv.mantenimientos || []).filter((x) => String(x.id) !== String(id)); savePrivate(); toast('Mantenimiento eliminado'); renderPage();
    }, 'Eliminar');
  }
  function openAlarmaModal() {
    if (!esConserje()) return;
    const permiso = botonNotificaciones();
    openModal({
      title: 'Nueva alarma rápida', size: 'md', submitText: 'Programar alarma',
      html: `${inp('titulo', 'Título', { placeholder: 'Ej. Cerrar llave de paso' })}${ta('descripcion', 'Descripción', { placeholder: 'Detalle del recordatorio (opcional)' })}${inp('disparaEl', 'Fecha y hora', { type: 'datetime-local', value: isoToLocalInput(new Date(Date.now() + 10 * 60000).toISOString()) })}${permiso === 'denied' ? '<p class="text-[11px] text-pendiente font-semibold">Las notificaciones están bloqueadas en el navegador; la alarma se mostrará como aviso dentro de la app.</p>' : '<p class="text-[11px] text-secundario">La alarma se revisa al abrir la app y cada minuto. Si el navegador lo permite, muestra una notificación local.</p>'}`,
      onSubmit: async (fd) => {
        const titulo = formVal(fd, 'titulo'), whenRaw = formVal(fd, 'disparaEl');
        if (!titulo) throw new Error('Ingresa un título para la alarma.'); if (!whenRaw) throw new Error('Indica la fecha y hora de la alarma.');
        const d = new Date(whenRaw); if (isNaN(d.getTime())) throw new Error('La fecha y hora no son válidas.');
        const disparaEl = `${localISO(d)} ${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
        if (permiso === 'default') await pedirPermisoNotif();
        state.priv.alarmas.push({ id: privNextId(), titulo, descripcion: formVal(fd, 'descripcion'), disparaEl, creada: nowIso(), activa: true }); savePrivate();
        toast('Alarma programada para ' + disparaEl); renderPage(); setTimeout(checkAlarms, 50);
      }
    });
  }
  function eliminarAlarma(id) {
    if (!esConserje()) return;
    const a = (state.priv.alarmas || []).find((x) => String(x.id) === String(id)); if (!a) return;
    confirmModal('Eliminar alarma', `¿Eliminar la alarma “${a.titulo}” (${a.disparaEl})?`, async () => {
      state.priv.alarmas = (state.priv.alarmas || []).filter((x) => String(x.id) !== String(id)); state.firedAlarms.delete(a.id); savePrivate(); toast('Alarma eliminada'); renderPage();
    }, 'Eliminar');
  }
  async function activarNotificaciones() {
    const ok = await pedirPermisoNotif();
    toast(ok ? 'Notificaciones activadas' : 'No se pudo activar las notificaciones en este navegador', ok ? 'ok' : 'warn'); renderPage();
  }

  /* ============================ ACCIONES GLOBALES / BOOT ============================ */
  function go(tab) {
    if (!state.perfil) return;
    navigate(tab || 'panel');
  }
  function loginView(view) {
    renderLogin(view === 'activar' ? 'activar' : view === 'recuperar' ? 'recuperar' : 'login');
  }

  window.App = {
    go, loginView,
    askLogout, refreshData,
    // Mi Perfil
    guardarPerfil, subirFotoPerfil, openPasswordModal,
    // Paquetes
    setPaqFilter, openPaqueteModal, paqDeptoChange, entregarPaquete, confirmarPaquete, autorizarRecojo, waPaquete,
    // Visitas
    setVisFilter, copyText, openRegistrarVisitaModal, openPreregVisitaModal, validarIngreso, marcarSalidaVisita, waVisita,
    // Reservas
    setResFilter, openReservaModal, cambiarEstadoReserva, openCierreReservaModal, waReserva,
    // Anuncios
    openAnuncioModal,
    // Medidores / lavandería
    setMedSub, setMedTipo, setFilter, toggleMedidorDepto, openMedidorModal, openPublicarMedidorModal, openMonedasModal, openLiquidarModal,
    // Gastos / compras
    setGastoFilter, openGastoModal, marcarGastoPagado, setCompFilter, openCompraModal, toggleCompraVinculo, openPagoCompraModal,
    // Incidencias / daños / mantenimientos técnicos
    setIncFilter, openIncidenciaModal, openFotoIncidenciaModal, cambiarEstadoIncidencia,
    setDanoFilter, openDanoModal, marcarDanoReparado,
    openMantTecnicoModal, exportMantTecnicosCSV,
    // Directorio / servicios / emergencias / reglamento
    setDirSub, setDirTipo, openDirectorioModal, eliminarDirectorio, setSolFilter, openSolicitudServicioModal, cambiarEstadoSolicitud,
    openEmergenciaModal, eliminarEmergencia, openReglamentoModal, eliminarReglamento,
    // Padrón / bitácora
    setPadronSub, openDeptoModal, openIntegranteModal, eliminarIntegrante, openInquilinoModal, desactivarInquilino, openUsuarioManualModal,
    exportBitacoraCSV,
    // Plano
    setPlanoRubro, planoGPS, planoCentrar, planoElegirPunto, openLocalMapaModal,
    // Inventario / reposición
    setInvFilter, openInventarioModal, eliminarInventario, openSolicitarReposicionModal, waListaPorPedir,
    setRepFilter, cambiarEstadoReposicion,
    // Checklist
    setChecklistFecha, setChecklistTurno, toggleChecklistAbiertos, iniciarTurnoTurno, toggleChecklistItem, openAgregarItemChecklistModal,
    openItemChecklistModal, eliminarItemChecklist, openNotaChecklistModal, finalizarTurnoChecklist, openPlantillaModal, exportChecklistCSV,
    // Privados del conserje
    openRutinaModal, iniciarTarea, pausarTarea, eliminarTarea, limpiarHistorialRutinas,
    openTrabajoModal, eliminarTrabajo,
    openMantenimientoPrivadoModal, openRegistrarServicioModal, eliminarMantenimientoPrivado,
    openAlarmaModal, eliminarAlarma, activarNotificaciones,
    // Fotos
    viewPhoto, closePhoto
  };

  bootAuth();
})();
