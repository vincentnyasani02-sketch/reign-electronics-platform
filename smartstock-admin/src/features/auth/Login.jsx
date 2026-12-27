import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useDispatch } from 'react-redux'
import {
  CAlert,
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CCol,
  CContainer,
  CForm,
  CFormInput,
  CFormLabel,
  CRow,
  CSpinner,
} from '@coreui/react'
import { clearAuthStorage, getApiError } from '../../services/api'
import { login, resend2FA, verify2FA } from '../../services/auth'
import PasswordInput from '../../shared/PasswordInput'

const Login = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [loading, setLoading] = useState(false)
  const [challenge, setChallenge] = useState(null)
  const [otp, setOtp] = useState('')

  const completeLogin = (user, token) => {
    localStorage.setItem('reign_admin_token', token)
    localStorage.setItem('smartstock_access', token)
    localStorage.setItem('reign_admin_user', JSON.stringify(user))
    localStorage.setItem('smartstock_user', JSON.stringify(user))
    dispatch({ type: 'set', user })
    navigate('/dashboard', { replace: true })
  }

  const handleLogin = async (e) => {
    e.preventDefault()
    setError('')
    setInfo('')
    if (!email.trim() || !password) {
      setError('Please enter both your staff email and password.')
      return
    }
    setLoading(true)
    clearAuthStorage()
    try {
      const { data } = await login(email.trim(), password)
      if (!data.success) {
        setError(data.error || 'Authentication failed. Please verify your credentials.')
        return
      }
      if (data.require2FA) {
        setChallenge(data)
        setInfo(data.message || 'Enter the 6-digit 2FA security code.')
      } else {
        completeLogin(data.user, data.token || data.accessToken)
      }
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  const handleVerifyOtp = async (e) => {
    e.preventDefault()
    setError('')
    if (!otp.trim()) {
      setError('Please enter the 6-digit verification code.')
      return
    }
    setLoading(true)
    try {
      const { data } = await verify2FA(challenge.tempToken, otp.trim())
      if (!data.success) {
        setError(data.error || 'Verification failed.')
        return
      }
      completeLogin(data.user, data.token || data.accessToken)
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  const handleResend = async () => {
    setError('')
    setLoading(true)
    try {
      const { data } = await resend2FA(challenge.tempToken)
      setChallenge((prev) => ({ ...prev, ...data }))
      setInfo(data.message || 'A new 6-digit code was sent.')
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="bg-body-tertiary min-vh-100 d-flex flex-row align-items-center">
      <CContainer>
        <CRow className="justify-content-center">
          <CCol md={8} lg={6} xl={5}>
            <CCard className="shadow-lg border-0">
              <CCardBody className="p-4 p-sm-5">
                <div className="d-flex align-items-center gap-2 mb-3">
                  <span className="ss-brand-badge">R</span>
                  <div>
                    <h4 className="mb-0 fw-bold">Reign SmartStock Admin</h4>
                    <small className="text-body-secondary">Backoffice, Inventory &amp; POS Portal</small>
                  </div>
                </div>

                {error && <CAlert color="danger">{error}</CAlert>}
                {info && <CAlert color="info">{info}</CAlert>}

                {!challenge ? (
                  <CForm onSubmit={handleLogin}>
                    <div className="mb-3">
                      <CFormLabel htmlFor="admin-email">Staff Email</CFormLabel>
                      <CFormInput
                        id="admin-email"
                        type="email"
                        placeholder="admin@reignshop.com"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        autoComplete="email"
                        required
                      />
                    </div>
                    <div className="mb-3">
                      <div className="d-flex justify-content-between align-items-center">
                        <CFormLabel htmlFor="admin-password">Password</CFormLabel>
                        <Link to="/authentication/forgot-password" className="small text-decoration-none">
                          Forgot password?
                        </Link>
                      </div>
                      <PasswordInput
                        id="admin-password"
                        name="password"
                        placeholder="Enter password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        autoComplete="current-password"
                        required
                      />
                    </div>
                    <div className="d-grid gap-2 mt-4">
                      <CButton type="submit" color="primary" disabled={loading}>
                        {loading ? <CSpinner size="sm" className="me-2" /> : null}
                        Sign In to Admin Portal
                      </CButton>
                    </div>
                  </CForm>
                ) : (
                  <CForm onSubmit={handleVerifyOtp}>
                    <div className="mb-3">
                      <div className="d-flex justify-content-between align-items-center mb-2">
                        <span className="fw-semibold">2-Step Verification</span>
                        <CBadge color="warning" textColor="dark">2FA Required</CBadge>
                      </div>
                      {challenge.devOtp && (
                        <div className="p-2 rounded border border-info bg-info bg-opacity-10 small mb-2 d-flex justify-content-between align-items-center">
                          <span>Security Code: <strong className="font-monospace">{challenge.devOtp}</strong></span>
                          <CButton size="sm" color="info" variant="ghost" onClick={() => setOtp(String(challenge.devOtp))}>
                            Auto-Fill
                          </CButton>
                        </div>
                      )}
                      <CFormLabel htmlFor="otp-code">6-Digit Code</CFormLabel>
                      <CFormInput
                        id="otp-code"
                        type="text"
                        maxLength={6}
                        placeholder="123456"
                        value={otp}
                        onChange={(e) => setOtp(e.target.value)}
                        className="font-monospace text-center fs-5"
                        required
                      />
                    </div>
                    <div className="d-grid gap-2">
                      <CButton type="submit" color="success" className="text-white" disabled={loading}>
                        {loading ? <CSpinner size="sm" className="me-2" /> : null}
                        Verify &amp; Enter Dashboard
                      </CButton>
                      <div className="d-flex justify-content-between mt-1">
                        <CButton type="button" color="link" size="sm" onClick={handleResend} disabled={loading}>
                          Resend Code
                        </CButton>
                        <CButton type="button" color="link" size="sm" onClick={() => { setChallenge(null); setOtp(''); }}>
                          Back to Login
                        </CButton>
                      </div>
                    </div>
                  </CForm>
                )}
              </CCardBody>
            </CCard>
          </CCol>
        </CRow>
      </CContainer>
    </div>
  )
}

export default Login
