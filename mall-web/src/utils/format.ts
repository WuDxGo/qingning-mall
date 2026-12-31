export function formatPrice(value: number): string {
  const fixed = (Math.round(value * 100) / 100).toFixed(2)
  return fixed.endsWith('.00') ? fixed.slice(0, -3) : fixed
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 19)
}
