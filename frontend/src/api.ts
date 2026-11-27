import {
  ActionItem,
  DashboardData,
  FamilyMember,
  FilterEquipment,
  Hotspot,
  LocationSearchResult,
  MemberUiPreferences,
  TelemetryEvaluateResponse,
  WellnessCheckin
} from './types';

const API_BASE =
  (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') || '';

const TOKEN_KEY = 'vayukavach_jwt';

/**
 * Typed HTTP API error carrying response status code alongside sanitized message.
 */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/**
 * Retrieves the persisted household JWT bearer token if the user signed in.
 */
export function getAuthToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

/**
 * Stores or clears the JWT bearer token in browser storage.
 */
export function setAuthToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const token = getAuthToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(init?.headers as Record<string, string> | undefined)
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers
  });

  if (!res.ok) {
    const errBody = await res.json().catch(() => ({}));
    throw new ApiError(res.status, errBody.error || `Request failed (${res.status})`);
  }
  return res.json() as Promise<T>;
}

export const api = {
  getDashboard: (params: {
    city?: string;
    persona: string;
    inversionSpike: boolean;
    lat?: number | null;
    lon?: number | null;
    locationLabel?: string | null;
  }) => {
    const qs = new URLSearchParams();
    if (params.city) qs.set('city', params.city);
    qs.set('persona', params.persona);
    qs.set('inversionSpike', String(params.inversionSpike));
    if (params.lat != null && params.lon != null) {
      qs.set('lat', String(params.lat));
      qs.set('lon', String(params.lon));
    }
    if (params.locationLabel) {
      qs.set('locationLabel', params.locationLabel);
    }
    return request<DashboardData>(`/api/v1/dashboard?${qs.toString()}`);
  },

  searchLocations: (q: string) =>
    request<LocationSearchResult[]>(`/api/v1/locations/search?q=${encodeURIComponent(q)}`),

  addFamilyMember: (payload: {
    displayName: string;
    age: number;
    personaType: 'KID' | 'ADULT' | 'SENIOR';
    healthConditions: string;
    uiPreferences: MemberUiPreferences;
  }) =>
    request<FamilyMember>('/api/v1/members', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  updateMemberPreferences: (memberId: number, prefs: MemberUiPreferences) =>
    request<FamilyMember>(`/api/v1/members/${memberId}/preferences`, {
      method: 'PATCH',
      body: JSON.stringify(prefs)
    }),

  deleteFamilyMember: (memberId: number) =>
    request<{ status: string }>(`/api/v1/members/${memberId}`, {
      method: 'DELETE'
    }),

  evaluateTelemetry: (payload: {
    cityKey: string;
    lat: number;
    lon: number;
    isMoving: boolean;
    speedKmh: number;
    headingDeg: number;
    simulateInversionSpike: boolean;
    focusPersona: string;
  }) =>
    request<TelemetryEvaluateResponse>('/api/v1/telemetry/evaluate', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  updateActionStatus: (id: number, status: 'COMPLETED' | 'PENDING' | 'DISMISSED') =>
    request<{
      action: ActionItem;
      pm25SavedTotalUg: number;
      co2SavedTotalG: number;
      pm25InhaledEstimateUg: number;
      aiAdaptationNoteEn: string;
      aiAdaptationNoteHi: string;
      prioritizedActions: ActionItem[];
    }>(`/api/v1/actions/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status })
    }),

  refreshActions: (city: string, persona: string) =>
    request<ActionItem[]>(
      `/api/v1/actions/refresh?city=${encodeURIComponent(city)}&persona=${encodeURIComponent(persona)}`,
      { method: 'POST' }
    ),

  recordWellness: (payload: {
    memberId?: number;
    mood: 'FRESH' | 'MILD_IRRITATION' | 'BREATHLESS';
    notes?: string;
    aqiAtCheckin: number;
  }) =>
    request<WellnessCheckin>('/api/v1/wellness/checkin', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  updateFilter: (payload: { equipmentId: number; addHours: number; resetReplaced: boolean }) =>
    request<FilterEquipment>('/api/v1/filters/log', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  createHazardPin: (payload: {
    cityKey: string;
    lat: number;
    lon: number;
    triggerType: string;
    label?: string;
  }) =>
    request<Hotspot>('/api/v1/hazards', {
      method: 'POST',
      body: JSON.stringify(payload)
    }),

  resetDemo: (city: string) =>
    request<DashboardData>(`/api/v1/demo/reset?city=${encodeURIComponent(city)}`, {
      method: 'POST'
    }),

  updatePrivacySettings: (locationTrackingEnabled: boolean) =>
    request<{ status: string; locationTrackingEnabled: boolean }>('/api/v1/privacy/settings', {
      method: 'PATCH',
      body: JSON.stringify({ locationTrackingEnabled })
    }),

  exportPrivacyData: () => request<Record<string, unknown>>('/api/v1/privacy/export'),

  forgetFamilyData: () =>
    request<{ status: string; message: string }>('/api/v1/privacy/forget', {
      method: 'DELETE'
    }),

  restoreDemoFamily: () =>
    request<{ status: string; familyName: string }>('/api/v1/privacy/restore-demo', {
      method: 'POST'
    }),

  login: (email: string, password: string) =>
    request<{ token: string; email: string; displayName: string; familyName: string }>(
      '/api/v1/auth/login',
      {
        method: 'POST',
        body: JSON.stringify({ email, password })
      }
    ),

  register: (payload: {
    email: string;
    password: string;
    displayName: string;
    familyName: string;
    cityKey: string;
  }) =>
    request<{ token: string; email: string; displayName: string; familyName: string }>(
      '/api/v1/auth/register',
      {
        method: 'POST',
        body: JSON.stringify(payload)
      }
    ),

  sseUrl: `${API_BASE}/api/v1/stream/alerts`
};
