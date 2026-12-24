import axios from 'axios'
import type { ApiError } from '../types/auth'

let currentToken: string | null = null
let unauthorizedHandler: (() => void) | null = null

export const api = axios.create({
  baseURL: '/api',
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

export function setAccessToken(token: string | null) {
  currentToken = token

  if (token) {
    api.defaults.headers.common.Authorization = `Bearer ${token}`
  } else {
    delete api.defaults.headers.common.Authorization
  }
}

export function setUnauthorizedHandler(
  handler: (() => void) | null,
) {
  unauthorizedHandler = handler
}

api.interceptors.response.use(
  response => response,
  (error: unknown) => {
    if (axios.isAxiosError(error)) {
      const status = error.response?.status
      const requestUrl = error.config?.url ?? ''
      const requestToken =
        error.config?.headers.get('Authorization')

      const isPublicAuthRequest =
        requestUrl === '/auth/login' ||
        requestUrl === '/auth/register'

      if (
        status === 401 &&
        !isPublicAuthRequest &&
        currentToken &&
        requestToken === `Bearer ${currentToken}`
      ) {
        unauthorizedHandler?.()
      }
    }

    return Promise.reject(error)
  },
)

export function getApiError(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) {
    if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      return 'The server is taking longer than expected. Please try again shortly.'
    }

    if (error.response?.status === 429) {
      return 'Too many requests. Please wait before trying again.'
    }

    if ([502, 503, 504].includes(error.response?.status ?? 0)) {
      return 'The cloud server may be starting up. Please try again shortly.'
    }

    if (!error.response) {
      return 'Unable to reach the server. Please try again.'
    }

    return error.response.data?.message
      || 'Something went wrong. Please try again.'
  }

  return 'An unexpected error occurred.'
}
