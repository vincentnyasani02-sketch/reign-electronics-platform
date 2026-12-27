import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  CAlert,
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
import { getApiError } from '../../services/api'
import { forgotPassword, resetPassword } from '../../services/auth'
import PasswordInput from '../../shared/PasswordInput'

const ForgotPassword = () => {
  const navigate = useNavigate()
  const [identifier, setIdentifier] = useState('')
  const [tempToken, setTempToken] = useState('')
  const [devOtp, setDevOtp] = useState('')
  const [otp, setOtp] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)

  const handleRequest = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const { data } = await forgotPassword(identifier.trim())
      if (!data.success) {
        setError(data.error || 'Account not found.')
        return
      }
      setTempToken(data.tempToken)
      setDevOtp(data.devOtp || '')
      setSuccess(data.message || 'Verification code sent.')
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  const handleReset = async (e) => {
    e.preventDefault()
    setError('')
    if (newPassword.length < 6) {
      setError('Password must be at least 6 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    setLoading(true)
    try {
      const { data } = await resetPassword(tempToken, otp.trim(), newPassword)
      if (!data.success) {
        setError(data.error || 'Reset failed.')
        return
      }
      setSuccess('Password reset! Redirecting to login...')
      setTimeout(() => navigate('/authentication/login', { replace: true }), 1200)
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
                <h4 className="fw-bold mb-1">Reset Admin Password</h4>
                <p className="text-body-secondary small mb-3">
                  Enter your staff email or phone to receive a 6-digit security code.
                </p>

                {error && <CAlert color="danger">{error}</CAlert>}
                {success && <CAlert color="success">{success}</CAlert>}

                {!tempToken ? (
                  <CForm onSubmit={handleRequest}>
                    <div className="mb-3">
                      <CFormLabel htmlFor="fp-id">Email or Phone</CFormLabel>
                      <CFormInput
                        id="fp-id"
                        value={identifier}
                        onChange={(e) => setIdentifier(e.target.value)}
                        placeholder="admin@reignshop.com"
                        required
                      />
                    </div>
                    <div className="d-grid gap-2">
                      <CButton type="submit" color="primary" disabled={loading}>
                        {loading ? <CSpinner size="sm" className="me-2" /> : null}
                        Send Verification Code
                      </CButton>
                      <Link to="/authentication/login" className="btn btn-link btn-sm">
                        Back to Login
                      </Link>
                    </div>
                  </CForm>
                ) : (
                  <CForm onSubmit={handleReset}>
                    {devOtp && (
                      <div className="p-2 rounded border border-info bg-info bg-opacity-10 small mb-3 d-flex justify-content-between align-items-center">
                        <span>Reset Code: <strong className="font-monospace">{devOtp}</strong></span>
                        <CButton size="sm" color="info" variant="ghost" onClick={() => setOtp(String(devOtp))}>
                          Auto-Fill
                        </CButton>
                      </div>
                    )}
                    <div className="mb-3">
                      <CFormLabel>6-Digit Code</CFormLabel>
                      <CFormInput
                        value={otp}
                        onChange={(e) => setOtp(e.target.value)}
                        maxLength={6}
                        placeholder="123456"
                        required
                      />
                    </div>
                    <div className="mb-3">
                      <CFormLabel>New Password</CFormLabel>
                      <PasswordInput value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
                    </div>
                    <div className="mb-3">
                      <CFormLabel>Confirm New Password</CFormLabel>
                      <PasswordInput value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} required />
                    </div>
                    <div className="d-grid gap-2">
                      <CButton type="submit" color="success" className="text-white" disabled={loading}>
                        {loading ? <CSpinner size="sm" className="me-2" /> : null}
                        Reset Password
                      </CButton>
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

export default ForgotPassword
