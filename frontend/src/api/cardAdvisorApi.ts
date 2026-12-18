import type { LoginResponse, RecommendRequest, RecommendResponse } from '../types/api'
import { requestJson } from './client'

export function postLogin(username: string, password: string): Promise<LoginResponse> {
  return requestJson<LoginResponse>('/api/login', {
    method: 'POST',
    body: { username, password },
  })
}

export function postRecommend(token: string, request: RecommendRequest): Promise<RecommendResponse> {
  return requestJson<RecommendResponse>('/api/recommend', {
    method: 'POST',
    token,
    body: request,
  })
}
