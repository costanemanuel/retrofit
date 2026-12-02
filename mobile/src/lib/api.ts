import { API_BASE } from '../config';
import type {
  AiMessage,
  AiSession,
  ChatResponse,
  ImagePayload,
  OutfitLog,
  OutfitPayload,
  ScanResult,
  WardrobeItem,
  WardrobePayload,
  WornItem,
} from './types';

/**
 * One small wrapper around fetch() used by every screen.
 * - adds "Authorization: Bearer <token>" when the user is logged in
 * - sends/reads JSON
 * - turns backend errors ({ "message": "..." }) into a readable ApiError
 * - stops waiting after 15 s (2 min for the AI) so the app never hangs on a dead network
 */

export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

let authToken: string | null = null;
let onUnauthorized: (() => void) | null = null;

export function setAuthToken(token: string | null) {
  authToken = token;
}

/** The auth layer registers a callback here: if the token expires, the user is logged out. */
export function setUnauthorizedHandler(handler: (() => void) | null) {
  onUnauthorized = handler;
}

type Options = { method?: 'GET' | 'POST' | 'PUT' | 'DELETE'; body?: unknown; auth?: boolean; timeoutMs?: number };

export async function api<T>(path: string, { method = 'GET', body, auth = true, timeoutMs = 15000 }: Options = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (auth && authToken) headers.Authorization = `Bearer ${authToken}`;

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  let res: Response;
  try {
    res = await fetch(API_BASE + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: controller.signal,
    });
  } catch {
    throw new ApiError(
      `Cannot reach the server at ${API_BASE}. Make sure the backend is running and the phone is on the same Wi-Fi.`,
      0,
    );
  } finally {
    clearTimeout(timer);
  }

  const text = await res.text();
  let data: any = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!res.ok) {
    if (res.status === 401 && auth && authToken) onUnauthorized?.();
    const message =
      (data && typeof data === 'object' && (data.message || data.error)) ||
      (res.status === 401 ? 'Your session expired. Please sign in again.' : `Request failed (${res.status}).`);
    throw new ApiError(String(message), res.status);
  }

  return data as T;
}

/**
 * Last wardrobe list we downloaded, kept in memory. Screens show it instantly
 * (no spinner when you switch tabs or open a piece) and refresh it quietly in the background.
 */
let wardrobeCache: WardrobeItem[] | null = null;
export const cachedWardrobe = () => wardrobeCache;

/** Wardrobe endpoints — the same CRUD the website calls. */
export const wardrobeApi = {
  list: async () => {
    wardrobeCache = await api<WardrobeItem[]>('/api/wardrobe');
    return wardrobeCache;
  },
  create: (payload: WardrobePayload) => api<WardrobeItem>('/api/wardrobe', { method: 'POST', body: payload }),
  update: (id: number, payload: WardrobePayload) =>
    api<WardrobeItem>(`/api/wardrobe/${id}`, { method: 'PUT', body: payload }),
  remove: (id: number) => api<void>(`/api/wardrobe/${id}`, { method: 'DELETE' }),
  /** AI scan: send a photo, get back the filled-in form fields. Saves nothing. */
  scan: (photo: { mimeType: string; data: string }) =>
    api<ScanResult>('/api/wardrobe/scan', { method: 'POST', body: photo, timeoutMs: 90000 }),
  /** Real photo of a piece: upload (base64, the server shrinks it) or remove. Both return the updated piece. */
  setPhoto: async (id: number, photo: { mimeType: string; data: string }) =>
    rememberItem(await api<WardrobeItem>(`/api/wardrobe/${id}/photo`, { method: 'PUT', body: photo, timeoutMs: 60000 })),
  removePhoto: async (id: number) => rememberItem(await api<WardrobeItem>(`/api/wardrobe/${id}/photo`, { method: 'DELETE' })),
};

/** Puts an updated piece into the in-memory list, so every screen shows the new photo right away. */
function rememberItem(item: WardrobeItem) {
  if (wardrobeCache) wardrobeCache = wardrobeCache.map((i) => (i.id === item.id ? item : i));
  return item;
}

/** AI stylist endpoints (same as the website). The long answer can take a while, so no 15 s limit there. */
export const aiApi = {
  sessions: () => api<AiSession[]>('/api/ai/sessions'),
  messages: (sessionId: number) => api<AiMessage[]>(`/api/ai/sessions/${sessionId}/messages`),
  deleteSession: (sessionId: number) => api<void>(`/api/ai/sessions/${sessionId}`, { method: 'DELETE' }),
  quota: () => api<{ remainingToday: number }>('/api/ai/quota'),
  chat: (body: { message: string; sessionId: number | null; image: ImagePayload | null; clientRequestId: string }) =>
    api<ChatResponse>('/api/ai/chat', { method: 'POST', body, timeoutMs: 120000 }),
};

/** Outfit journal: what you wore and when (each outfit links to pieces from your wardrobe). */
export const outfitsApi = {
  list: () => api<OutfitLog[]>('/api/outfits'),
  create: (payload: OutfitPayload) => api<OutfitLog>('/api/outfits', { method: 'POST', body: payload }),
  remove: (id: number) => api<void>(`/api/outfits/${id}`, { method: 'DELETE' }),
};

/** Wardrobe statistics — the backend's custom queries (JPQL with GROUP BY / NOT EXISTS). */
export const statsApi = {
  mostWorn: (limit = 5) => api<WornItem[]>(`/api/wardrobe/stats/most-worn?limit=${limit}`),
  neverWorn: () => api<WardrobeItem[]>('/api/wardrobe/stats/never-worn'),
};
