import api from './api'

export const login = (email, password) =>
  api.post('/auth/login', { email, password, require2FA: true })

export const verify2FA = (tempToken, otp) =>
  api.post('/auth/verify-2fa', { tempToken, otp })

export const resend2FA = (tempToken) =>
  api.post('/auth/resend-2fa', { tempToken })

export const forgotPassword = (identifier) =>
  api.post('/auth/forgot-password', { identifier })

export const resetPassword = (tempToken, otp, newPassword) =>
  api.post('/auth/reset-password', { tempToken, otp, newPassword })

export const changePassword = (payload) =>
  api.post('/auth/change-password', payload)

export const registerStaff = (payload) =>
  api.post('/auth/admin-register', payload)
