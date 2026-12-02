/** Shapes of the JSON the Spring Boot API sends back (same as the website uses). */

export type User = {
  id: number;
  username: string;
  email: string;
  role: string;
  createdAt?: string;
  hasPassword?: boolean;
  googleLinked?: boolean;
};

export type AuthResponse = { token: string; user: User };

export type WardrobeItem = {
  id: number;
  customName?: string | null;
  category?: string | null;
  color?: string | null;
  fabric?: string | null;
  pattern?: string | null;
  fit?: string | null;
  season?: string | null;
  notes?: string | null;
  garmentId?: number | null;
  addedAt?: string | null;
  effectiveName?: string | null;
  effectiveCategory?: string | null;
  effectiveColor?: string | null;
  effectiveFabric?: string | null;
  effectivePattern?: string | null;
  /** null = no real photo (the drawing is shown). Otherwise changes on every upload. */
  photoVersion?: number | null;
};

/** What we send when creating / editing a piece. */
export type WardrobePayload = {
  customName: string;
  category: string;
  color: string;
  fabric: string;
  pattern: string;
  fit: string;
  season: string;
  notes: string;
  garmentId: number | null;
};

/** What the AI recognised in a photo (POST /api/wardrobe/scan). Values come from the same lists as the form. */
export type ScanResult = {
  name: string;
  category: string;
  colors: string[];
  fabric: string;
  pattern: string;
  fit: string;
  seasons: string[];
  notes: string;
};

export type AiSession = { id: number; title: string; startedAt?: string };

export type AiMessage = {
  id: number | string;
  sender: 'USER' | 'AI';
  content: string;
  timestamp?: string;
  imageAttached?: boolean;
  /** Only on the phone: the photo we just sent, so it can be shown in the chat. */
  localImage?: string;
  /** Only on the phone: true while the answer is still being written live. */
  streaming?: boolean;
};

export type ChatResponse = {
  session: AiSession;
  userMessage: AiMessage;
  reply: AiMessage;
  remainingToday: number;
  clientRequestId?: string;
};

export type ImagePayload = { mimeType: string; data: string };

export type OutfitLog = {
  id: number;
  title?: string | null;
  occasion?: string | null;
  wornDate?: string | null; // "2026-11-26"
  createdAt?: string | null;
  notes?: string | null;
  items: WardrobeItem[];
};

export type OutfitPayload = { title: string; occasion: string; wornDate: string; notes: string; itemIds: number[] };

export type WornItem = { item: WardrobeItem; timesWorn: number };
