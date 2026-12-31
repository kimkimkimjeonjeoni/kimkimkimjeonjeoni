// 역할(customer, seller, admin)마다 로그인 정보를 따로 보관한다.
const key = (role) => `kkj.${role}`
const listeners = new Set()

export function getSession(role) {
  try {
    return JSON.parse(localStorage.getItem(key(role)))
  } catch {
    return null
  }
}

export function setSession(role, session) {
  if (session) localStorage.setItem(key(role), JSON.stringify(session))
  else localStorage.removeItem(key(role))
  listeners.forEach((fn) => fn())
}

export function subscribeSession(fn) {
  listeners.add(fn)
  window.addEventListener('storage', fn)
  return () => {
    listeners.delete(fn)
    window.removeEventListener('storage', fn)
  }
}

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || (status >= 500 ? '서버에 연결할 수 없어요. 백엔드가 켜져 있는지 확인해 주세요.' : '요청을 처리하지 못했어요.'))
    this.status = status
    this.code = body?.code
    this.fields = Object.fromEntries((body?.validationErrors || []).map((e) => [e.field, e.message]))
  }
}

async function send(method, path, body, token, headers) {
  let res
  try {
    res = await fetch(`/api${path}`, {
      method,
      headers: {
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        // accessToken에는 서버가 'Bearer '를 이미 붙여서 준다
        ...(token && { Authorization: token }),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(503)
  }
  const text = await res.text()
  let json = null
  try {
    json = text ? JSON.parse(text) : null
  } catch {
    // JSON이 아닌 응답은 본문 없이 처리한다
  }
  if (!res.ok) throw new ApiError(res.status, json)
  // 문의 API는 공통 응답 형식 없이 데이터만 내려준다
  return json && json.code === 'SUCCESS' && 'timestamp' in json ? json.data : json
}

// 동시에 여러 요청이 401을 받아도 재발급은 한 번만 한다
const refreshing = {}
export function reissue(role) {
  refreshing[role] ??= (async () => {
    const session = getSession(role)
    if (!session?.refreshToken) return null
    const isCurrent = () => getSession(role)?.refreshToken === session.refreshToken
    try {
      const tokens = await send('POST', `/${role}/auth/reissue`, { refreshToken: session.refreshToken })
      if (!isCurrent()) {
        // 재발급 중에 로그아웃했거나 다른 계정으로 바뀌었으면 새 토큰을 저장하지 않고 폐기한다
        await send('POST', `/${role}/auth/logout`, { refreshToken: tokens.refreshToken }).catch(() => {})
        return null
      }
      setSession(role, { ...session, ...tokens })
      return tokens.accessToken
    } catch (e) {
      if (e.status >= 500) throw e
      if (isCurrent()) setSession(role, null)
      return null
    }
  })().finally(() => delete refreshing[role])
  return refreshing[role]
}

async function request(role, method, path, body, headers) {
  const token = getSession(role)?.accessToken
  try {
    return await send(method, path, body, token, headers)
  } catch (e) {
    if (e.status !== 401 || !token) throw e
    const current = getSession(role)?.accessToken
    const next = current && current !== token ? current : await reissue(role)
    // 재발급에 실패하면 비로그인으로 한 번 더 시도한다 (상품 조회 등 공개 API)
    return send(method, path, body, next, headers)
  }
}

export const apiFor = (role) => ({
  get: (path, params) => {
    const query = new URLSearchParams(
      Object.entries(params || {}).filter(([, v]) => v !== undefined && v !== null && v !== ''),
    ).toString()
    return request(role, 'GET', query ? `${path}?${query}` : path)
  },
  post: (path, body, headers) => request(role, 'POST', path, body, headers),
  patch: (path, body) => request(role, 'PATCH', path, body),
  del: (path, body) => request(role, 'DELETE', path, body),
})

export const customerApi = apiFor('customer')
export const sellerApi = apiFor('seller')
export const adminApi = apiFor('admin')

export async function login(role, loginId, password) {
  const data = await send('POST', `/${role}/auth/login`, { loginId, password })
  setSession(role, data)
  return data
}

export async function logout(role) {
  const session = getSession(role)
  setSession(role, null)
  if (session) await send('POST', `/${role}/auth/logout`, { refreshToken: session.refreshToken }).catch(() => {})
}
