export const money = (value) => {
  const number = Number(value ?? 0);
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(number) ? number : 0);
};

export const number = (value) => new Intl.NumberFormat('es-CO').format(Number(value ?? 0));

const SOLO_FECHA = /^\d{4}-\d{2}-\d{2}$/;
const FECHA_HORA_SIN_ZONA = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2}(\.\d+)?)?$/;

/**
 * El backend guarda y envia las fechas-hora en UTC pero sin sufijo de zona.
 * Al interpretarlas como UTC y mostrarlas en la zona local se evita el desfase
 * que ocultaba las ventas nocturnas. Las fechas sin hora se tratan como dia
 * calendario y no se desplazan.
 */
export const parseBackendDate = (value) => {
  if (!value) return null;
  if (value instanceof Date) return value;
  const texto = String(value);
  if (SOLO_FECHA.test(texto)) {
    const [y, m, d] = texto.split('-').map(Number);
    return new Date(y, m - 1, d);
  }
  if (FECHA_HORA_SIN_ZONA.test(texto)) {
    return new Date(`${texto}Z`);
  }
  return new Date(texto);
};

export const date = (value) => {
  const fecha = parseBackendDate(value);
  if (!fecha || Number.isNaN(fecha.getTime())) return '-';
  return fecha.toLocaleDateString('es-CO', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
};

export const dateTime = (value) => {
  const fecha = parseBackendDate(value);
  if (!fecha || Number.isNaN(fecha.getTime())) return '-';
  return fecha.toLocaleString('es-CO', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
};

export const timeOnly = (value) => {
  const fecha = parseBackendDate(value);
  if (!fecha || Number.isNaN(fecha.getTime())) return '-';
  return fecha.toLocaleTimeString('es-CO', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
};

export const monthShort = (value) => {
  if (!value) return '-';
  const [y, m] = String(value).split('-').map(Number);
  if (!y || !m) return String(value);
  return new Date(y, m - 1, 1).toLocaleDateString('es-CO', { month: 'short', year: '2-digit' });
};

export const monthLong = (value) => {
  if (!value) return '-';
  const [y, m] = String(value).split('-').map(Number);
  if (!y || !m) return String(value);
  const texto = new Date(y, m - 1, 1).toLocaleDateString('es-CO', { month: 'long', year: 'numeric' });
  return texto.charAt(0).toUpperCase() + texto.slice(1);
};

export const toInputDate = (value) => {
  if (!value) return '';
  const d = new Date(value);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

/**
 * Convierte el inicio y el fin de un dia local al instante UTC equivalente,
 * que es como el backend almacena las fechas-hora.
 */
export const startOfDayIso = (dateString) => {
  if (!dateString) return undefined;
  const [y, m, d] = dateString.split('-').map(Number);
  return new Date(y, m - 1, d, 0, 0, 0, 0).toISOString().slice(0, 19);
};

export const endOfDayIso = (dateString) => {
  if (!dateString) return undefined;
  const [y, m, d] = dateString.split('-').map(Number);
  return new Date(y, m - 1, d, 23, 59, 59, 999).toISOString().slice(0, 19);
};

export const todayInput = () => toInputDate(new Date());

export const daysAgoInput = (days) => {
  const d = new Date();
  d.setDate(d.getDate() - days);
  return toInputDate(d);
};
