const API_BASE_URL = '/api';
export const DATA_UPDATED_EVENT = 'insureflow:data-updated';
export const DATA_UPDATED_STORAGE_KEY = 'insureflow_data_updated';

export type PortalRole = 'ADMIN' | 'OPERATIONS' | 'CUSTOMER';

export function getPortalRole(): PortalRole {
  const path = window.location.pathname;
  if (path.startsWith('/operations')) return 'OPERATIONS';
  if (path.startsWith('/admin')) return 'ADMIN';
  return 'CUSTOMER';
}

export function getSessionKeys(role: PortalRole = getPortalRole()) {
  const prefix = role.toLowerCase();
  return {
    token: `insureflow_${prefix}_access_token`,
    user: `insureflow_${prefix}_user`,
  };
}

export function getPortalToken(role: PortalRole = getPortalRole()): string | null {
  return localStorage.getItem(getSessionKeys(role).token);
}

export function savePortalSession(role: PortalRole, token: string, user: unknown) {
  const keys = getSessionKeys(role);
  localStorage.setItem(keys.token, token);
  localStorage.setItem(keys.user, JSON.stringify(user));
  sessionStorage.setItem('insureflow_active_role', role);
}

export function clearPortalSession(role: PortalRole = getPortalRole()) {
  const keys = getSessionKeys(role);
  localStorage.removeItem(keys.token);
  localStorage.removeItem(keys.user);
  if (sessionStorage.getItem('insureflow_active_role') === role) {
    sessionStorage.removeItem('insureflow_active_role');
  }
}

export function notifyDataUpdated() {
  const stamp = String(Date.now());
  localStorage.setItem(DATA_UPDATED_STORAGE_KEY, stamp);
  window.dispatchEvent(new CustomEvent(DATA_UPDATED_EVENT, { detail: stamp }));
}

export async function apiRequest<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
  // Auth endpoints do not need a bearer token. All other requests use the
  // token belonging to the portal currently open in this browser tab.
  const token = endpoint.startsWith('/auth/') ? null : getPortalToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string> || {}),
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(data.error || `Server request failed with status ${response.status}`);
  }

  if ((options.method || 'GET').toUpperCase() !== 'GET' && !endpoint.startsWith('/auth/')) {
    notifyDataUpdated();
  }

  return data as T;
}
