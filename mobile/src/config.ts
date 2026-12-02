/**
 * Where the app finds the Spring Boot backend.
 *
 * Expo reads variables that start with EXPO_PUBLIC_ and bakes them into the app when it is bundled:
 *  - in development (Expo Go) from `mobile/.env`
 *  - in the APK build (EAS) from the "env" section of `eas.json`
 * If neither is set, the app uses the online backend on Render.
 */
export const API_BASE = (process.env.EXPO_PUBLIC_API_URL || 'https://retrofit-backend-r3y2.onrender.com').replace(/\/+$/, '');

/** The website — the app opens it for things done in the browser (e.g. resetting a forgotten password). */
export const WEB_URL = (process.env.EXPO_PUBLIC_WEB_URL || 'https://retrofit-bay.vercel.app').replace(/\/+$/, '');
