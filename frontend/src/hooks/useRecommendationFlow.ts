import { useState } from 'react'
import { postLogin, postRecommend } from '../api/cardAdvisorApi'
import { ApiError } from '../api/client'
import type { RecommendRequest, RecommendationResult } from '../types/api'

export type FlowStatus = 'signedOut' | 'signingIn' | 'ready' | 'loading' | 'done' | 'error'

const NETWORK_ERROR = 'Cannot reach the backend. Check that it is running on port 8085.'

function errorText(error: unknown): string {
  return error instanceof ApiError ? error.message : NETWORK_ERROR
}

/** Sign-in and recommendation flow. The token lives only in React state, never in storage. */
export function useRecommendationFlow() {
  const [token, setToken] = useState<string | null>(null)
  const [status, setStatus] = useState<FlowStatus>('signedOut')
  const [results, setResults] = useState<RecommendationResult[]>([])
  const [message, setMessage] = useState<string | null>(null)

  async function signIn(username: string, password: string) {
    setStatus('signingIn')
    setMessage(null)
    try {
      const response = await postLogin(username, password)
      setToken(response.token)
      setStatus('ready')
    } catch (error) {
      setStatus('signedOut')
      setMessage(errorText(error))
    }
  }

  async function recommend(request: RecommendRequest) {
    if (token === null) {
      setStatus('signedOut')
      setMessage('Sign in first.')
      return
    }
    setStatus('loading')
    setMessage(null)
    try {
      const response = await postRecommend(token, request)
      setResults(response.results)
      setStatus('done')
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        setToken(null)
        setResults([])
        setStatus('signedOut')
        setMessage('Session expired. Sign in again.')
        return
      }
      setStatus('error')
      setMessage(errorText(error))
    }
  }

  return {
    signedIn: token !== null,
    status,
    results,
    message,
    signIn,
    recommend,
  }
}
