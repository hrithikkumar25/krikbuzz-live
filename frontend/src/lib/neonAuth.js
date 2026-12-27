import { createAuthClient } from 'better-auth/react';

const neonAuthUrl = (import.meta.env.VITE_NEON_AUTH_URL || '').replace(/\/+$/, '');

export { neonAuthUrl };
export const neonAuthEnabled = Boolean(neonAuthUrl);

export const neonAuthClient = neonAuthUrl
  ? createAuthClient({
      baseURL: neonAuthUrl,
      fetchOptions: {
        credentials: 'include',
      },
    })
  : null;
