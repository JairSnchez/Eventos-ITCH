// Frontend del sistema. Todas las peticiones pasan por el API Gateway (mismo origen).
const vista = document.getElementById('vista');
let sesion = JSON.parse(sessionStorage.getItem('sesion') || 'null');

// Crea elementos sin usar innerHTML, para que ningún dato se interprete como HTML
function el(etiqueta, props = {}, ...hijos) {
  const nodo = Object.assign(document.createElement(etiqueta), props);
  nodo.append(...hijos.filter(h => h !== null && h !== false));
  return nodo;
}

function avisar(texto, esError) {
  const aviso = document.getElementById('aviso');
  aviso.textContent = texto;
  aviso.className = esError ? 'error' : '';
  aviso.hidden = !texto;
}

async function api(ruta, { metodo = 'GET', cuerpo, archivo } = {}) {
  const cabeceras = {};
  if (sesion) cabeceras.Authorization = 'Bearer ' + sesion.token;
  if (cuerpo) cabeceras['Content-Type'] = 'application/json';
  const r = await fetch(ruta, { method: metodo, headers: cabeceras, body: cuerpo && JSON.stringify(cuerpo) });
  if (r.ok && archivo) return r.blob();
  const texto = await r.text();
  const datos = texto ? JSON.parse(texto) : null;
  if (!r.ok) {
    if (r.status === 401 && sesion) salir();
    throw new Error(r.status + ' · ' + (datos?.mensaje || 'No se pudo completar la operación'));
  }
  return datos;
}

async function intentar(accion, exito) {
  try {
    avisar('');
    await accion();
    if (exito) avisar(exito);
  } catch (e) {
    avisar(e.message, true);
  }
}

const boton = (texto, accion, clase) => el('button', { type: 'button', textContent: texto, className: clase || '', onclick: accion });
const rol = () => sesion?.usuario.rol;
const gestiona = evento => rol() === 'ADMIN' || (rol() === 'ORGANIZADOR' && evento.idOrganizador === sesion.usuario.id);

function campo(etiqueta, nombre, tipo = 'text', valor = '') {
  return el('label', {}, etiqueta, el('input', { name: nombre, type: tipo, value: valor, required: true }));
}

function lista(etiqueta, nombre, opciones) {
  return el('label', {}, etiqueta, el('select', { name: nombre },
    ...opciones.map(([valor, texto]) => el('option', { value: valor, textContent: texto }))));
}

function formulario(titulo, campos, textoBoton, enviar) {
  const f = el('form', {}, el('h3', { textContent: titulo }), ...campos, el('button', { textContent: textoBoton }));
  f.onsubmit = ev => {
    ev.preventDefault();
    enviar(Object.fromEntries(new FormData(f)));
  };
  return f;
}

function menu() {
  const nav = document.getElementById('menu');
  nav.replaceChildren(boton('Eventos', verEventos));
  if (!sesion) {
    nav.append(boton('Iniciar sesión', verAcceso), boton('Registrarme', verRegistro));
    return;
  }
  nav.append(boton('Mis inscripciones', verMias));
  if (rol() === 'ADMIN' || rol() === 'ORGANIZADOR') nav.append(boton('Nuevo evento', verNuevo), boton('Asistencia', verAsistencia));
  if (rol() === 'ADMIN') nav.append(boton('Usuarios', verUsuarios));
  nav.append(el('span', { textContent: `${sesion.usuario.nombre} (${rol()})` }), boton('Salir', salir));
}

function salir() {
  sesion = null;
  sessionStorage.removeItem('sesion');
  menu();
  verEventos();
}

async function verEventos() {
  await intentar(async () => {
    const eventos = await api('/api/eventos');
    vista.replaceChildren(el('h2', { textContent: 'Eventos' }), el('div', { className: 'tarjetas' }, ...eventos.map(e =>
      el('article', { className: 'tarjeta' },
        el('h3', { textContent: e.titulo }),
        el('p', { textContent: e.descripcion || '' }),
        el('p', { textContent: `${e.categoria.nombre} · ${e.espacio.nombre}` }),
        el('p', { textContent: `Del ${e.fechaInicio} al ${e.fechaFin}, ${e.horaInicio.slice(0, 5)} a ${e.horaFin.slice(0, 5)}` }),
        el('p', { textContent: `Cupo: ${e.cupo} · ${e.estado}` }),
        el('div', { className: 'acciones' },
          sesion && e.estado === 'PROGRAMADO' && boton('Inscribirme', () => intentar(async () => {
            const i = await api('/api/inscripciones', { metodo: 'POST', cuerpo: { idEvento: e.id } });
            await verMias();
            avisar(i.estado === 'INSCRITO' ? 'Inscripción registrada' : 'Cupo lleno: quedaste en lista de espera');
          })),
          boton('Ver clima', ev => intentar(async () => {
            const c = await api(`/api/eventos/${e.id}/clima`);
            const tarjeta = ev.target.closest('.tarjeta');
            tarjeta.querySelectorAll('.clima').forEach(x => x.remove());
            tarjeta.append(...c.dias.map(d => el('p', { className: 'clima', textContent:
              `${d.fecha}: ${d.temperaturaMax} °C, lluvia ${d.probabilidadLluvia} %, viento ${d.vientoMax} km/h` +
              (d.riesgo && c.alAireLibre ? ' · RIESGO al aire libre' : '') })));
          })),
          gestiona(e) && boton('Ver inscritos', () => verInscritos(e)),
          gestiona(e) && e.estado === 'PROGRAMADO' && boton('Cancelar evento', () => intentar(async () => {
            await api('/api/eventos/' + e.id, { metodo: 'DELETE' });
            await verEventos();
          }, 'Evento cancelado'), 'peligro'))))));
  });
}

function verAcceso() {
  avisar('');
  vista.replaceChildren(formulario('Iniciar sesión',
    [campo('Usuario', 'username'), campo('Contraseña', 'password', 'password')], 'Entrar',
    datos => intentar(async () => {
      sesion = await api('/api/auth/login', { metodo: 'POST', cuerpo: datos });
      sessionStorage.setItem('sesion', JSON.stringify(sesion));
      menu();
      await verEventos();
    })));
}

function verRegistro() {
  avisar('');
  vista.replaceChildren(formulario('Crear cuenta', [
    campo('Nombre completo', 'nombre'), campo('Correo', 'correo', 'email'), campo('Usuario', 'username'),
    campo('Contraseña (mínimo 8)', 'password', 'password'),
    lista('Soy', 'rol', [['ESTUDIANTE', 'Estudiante'], ['DOCENTE', 'Docente']])], 'Registrarme',
    datos => intentar(async () => {
      await api('/api/auth/registro', { metodo: 'POST', cuerpo: datos });
      verAcceso();
      avisar('Cuenta creada, ya puedes iniciar sesión');
    })));
}

async function verMias() {
  await intentar(async () => {
    const [mias, eventos] = await Promise.all([api('/api/inscripciones/mias'), api('/api/eventos')]);
    const titulo = id => eventos.find(e => e.id === id)?.titulo || 'Evento ' + id;
    vista.replaceChildren(el('h2', { textContent: 'Mis inscripciones' }), el('div', { className: 'tarjetas' }, ...mias.map(i => {
      const tarjeta = el('article', { className: 'tarjeta' },
        el('h3', { textContent: titulo(i.idEvento) }),
        el('p', { textContent: 'Estado: ' + i.estado }),
        el('p', { textContent: 'Código: ' + i.codigo }));
      if (i.estado !== 'CANCELADA') {
        tarjeta.append(el('div', { className: 'acciones' },
          boton('Ver QR', () => intentar(async () => {
            const png = await api(`/api/inscripciones/${i.id}/qr`, { archivo: true });
            tarjeta.append(el('img', { src: URL.createObjectURL(png), alt: 'Código QR de asistencia', width: 220 }));
          })),
          boton('Constancia', () => intentar(async () => {
            const c = await api('/api/constancias', { metodo: 'POST', cuerpo: { idInscripcion: i.id } });
            const pdf = await api(`/api/constancias/${c.id}/pdf`, { archivo: true });
            el('a', { href: URL.createObjectURL(pdf), download: c.folio + '.pdf' }).click();
          }, 'Constancia generada')),
          boton('Cancelar inscripción', () => intentar(async () => {
            await api('/api/inscripciones/' + i.id, { metodo: 'DELETE' });
            await verMias();
          }, 'Inscripción cancelada'), 'peligro')));
      }
      return tarjeta;
    })));
  });
}

function tabla(titulos, filas) {
  return el('table', {},
    el('tr', {}, ...titulos.map(t => el('th', { textContent: t }))),
    ...filas.map(f => el('tr', {}, ...f.map(c => el('td', { textContent: c })))));
}

async function verInscritos(evento) {
  await intentar(async () => {
    const [inscritos, asistencias] = await Promise.all([
      api('/api/inscripciones/evento/' + evento.id), api('/api/asistencias/evento/' + evento.id)]);
    vista.replaceChildren(
      el('h2', { textContent: 'Inscritos en ' + evento.titulo }),
      tabla(['Nombre', 'Estado', 'Código'], inscritos.map(i => [i.nombreUsuario, i.estado, i.codigo])),
      el('h2', { textContent: 'Asistencias registradas' }),
      tabla(['Nombre', 'Fecha', 'Hora'], asistencias.map(a => [a.inscripcion.nombreUsuario, a.fecha, a.hora])));
  });
}

async function verNuevo() {
  await intentar(async () => {
    const [categorias, espacios] = await Promise.all([api('/api/categorias'), api('/api/espacios')]);
    vista.replaceChildren(formulario('Nuevo evento', [
      campo('Título', 'titulo'), campo('Descripción', 'descripcion'),
      lista('Categoría', 'idCategoria', categorias.map(c => [c.id, c.nombre])),
      lista('Espacio', 'idEspacio', espacios.map(s => [s.id, `${s.nombre} (${s.capacidad})`])),
      campo('Fecha inicial', 'fechaInicio', 'date'), campo('Fecha final', 'fechaFin', 'date'),
      campo('Hora inicial', 'horaInicio', 'time'), campo('Hora final', 'horaFin', 'time'),
      campo('Cupo', 'cupo', 'number')], 'Guardar',
      datos => intentar(async () => {
        await api('/api/eventos', { metodo: 'POST', cuerpo: datos });
        await verEventos();
      }, 'Evento creado')));
  });
}

function verAsistencia() {
  avisar('');
  vista.replaceChildren(formulario('Registrar asistencia', [campo('Código del participante (o lectura del QR)', 'codigo')],
    'Registrar', datos => intentar(async () => {
      const a = await api('/api/asistencias', { metodo: 'POST', cuerpo: datos });
      verAsistencia();
      avisar(`Asistencia registrada: ${a.inscripcion.nombreUsuario}, ${a.fecha} ${a.hora}`);
    })));
}

async function verUsuarios() {
  await intentar(async () => {
    const usuarios = await api('/api/usuarios');
    vista.replaceChildren(el('h2', { textContent: 'Usuarios' }),
      tabla(['Id', 'Nombre', 'Usuario', 'Correo', 'Rol', 'Activo'],
        usuarios.map(u => [u.id, u.nombre, u.username, u.correo, u.rol, u.activo ? 'Sí' : 'No'])));
  });
}

menu();
verEventos();
