import axios from 'axios'
import type { ApiError } from '../types/auth'

export const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

export function setAccessToken(token: string | null) {
  if (token) {
    api.defaults.headers.common.Authorization = `Bearer ${token}`
  } else {
    delete api.defaults.headers.common.Authorization
  }
}

export function getApiError(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) {
    if (!error.response) {
      return 'Unable to reach the server. Please try again.'
    }

    return error.response.data?.message
      || 'Something went wrong. Please try again.'
  }

  return 'An unexpected error occurred.'
}
