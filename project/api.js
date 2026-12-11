// Spring Boot serves both the frontend and API. Override for a separate frontend host.
const BACKEND_URL = window.KHAO_DAO_API_URL || (['5500', '5501'].includes(location.port) ? 'http://localhost:8080' : '');
async function api(path, method = 'GET', body) {
  let session;
  try { session = JSON.parse(sessionStorage.getItem('s')); } catch (_) {}
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session?.token) headers.Authorization = 'Bearer ' + session.token;
  let response;
  try { response = await fetch(BACKEND_URL + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), cache: 'no-store' }); }
  catch (_) { throw new Error('Cannot connect to the server. Start the Spring Boot backend first.'); }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401 && path !== '/api/login') { sessionStorage.removeItem('s'); location.hash = '#/login'; }
    throw new Error(data.message || 'Request failed (' + response.status + ')');
  }
  return data;
}
