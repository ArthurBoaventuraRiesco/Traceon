const HEALTH_MESSAGE = 'Traceon API is running!'

export async function checkHealth(signal?: AbortSignal): Promise<boolean> {
  const timeout = AbortSignal.timeout(5000)
  const requestSignal = signal ? AbortSignal.any([signal, timeout]) : timeout
  const response = await fetch('/api/health', {
    headers: { Accept: 'text/plain' },
    cache: 'no-store',
    signal: requestSignal,
  })
  return response.ok && (await response.text()).trim() === HEALTH_MESSAGE
}
