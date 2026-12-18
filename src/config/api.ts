// One place for the backend address.
// Local: http://localhost:8080 (default). Deployed (e.g. Vercel): set VITE_API_URL in .env.production
export const API_URL: string =
  (import.meta.env.VITE_API_URL as string | undefined)?.replace(/\/$/, '') ||
  'http://localhost:8080'

/**
 * Reads the error message the backend sends back, e.g.
 * { "status": 409, "message": "Seat 5 is already booked on this trip" }
 * so the page can show the real reason instead of "Failed".
 */
export async function readApiError(response: Response, fallback: string): Promise<string> {
  if (response.status === 401) {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    window.location.href = '/'
    return 'Your session has expired. Please log in again.'
  }
  if (response.status === 403) {
    return 'You do not have permission to do this (Admin only).'
  }
  try {
    const data = await response.clone().json()
    if (data && typeof data.message === 'string' && data.message.trim()) {
      return data.message
    }
  } catch {
    // body was not JSON
  }
  return fallback
}

/**
 * Phone numbers: keep digits only (a "+" is allowed only as the first character, e.g. +855).
 * Used on the phone boxes so letters cannot be typed or pasted.
 */
export function onlyPhoneChars(value: string): string {
  const v = (value || '').replace(/[^\d+]/g, '')
  return (v.startsWith('+') ? '+' : '') + v.replace(/\+/g, '').slice(0, 12)
}

export function isAdmin(): boolean {
  return (localStorage.getItem('role') || '').toUpperCase() === 'ADMIN'
}
