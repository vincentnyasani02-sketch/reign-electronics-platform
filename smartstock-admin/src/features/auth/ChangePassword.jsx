import React, { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useSelector } from 'react-redux'
import {
  CAlert,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CCol,
  CContainer,
  CForm,
  CFormLabel,
  CRow,
  CSpinner,
} from '@coreui/react'
import { getApiError } from '../../services/api'
import { changePassword } from '../../services/auth'
import PasswordInput from '../../shared/PasswordInput'

const ChangePassword = () => {
  const navigate = useNavigate()
  const user = useSelector((state) => state.user)
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSuccess('')
    if (newPassword.length < 6) {
      setError('New password must be at least 6 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('New password and confirmation do not match.')
      return
    }
    setLoading(true)
    try {
      const { data } = await changePassword({
        userId: user?.id,
        email: user?.email,
        currentPassword,
        newPassword,
        confirmPassword,
      })
      if (!data.success) {
        setError(data.error || 'Could not update password.')
        return
      }
      setSuccess(data.message || 'Password updated successfully!')
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="bg-body-tertiary min-vh-100 py-5">
      <CContainer>
        <CRow className="justify-content-center">
          <CCol md={7} lg={5}>
            <CCard className="shadow-sm">
              <CCardHeader className="d-flex justify-content-between align-items-center">
                <span className="fw-bold">Change Admin Password</span>
                <CButton size="sm" color="secondary" variant="outline" onClick={() => navigate('/dashboard')}>
                  Back to Dashboard
                </CButton>
              </CCardHeader>
              <CCardBody className="p-4">
                {error && <CAlert color="danger">{error}</CAlert>}
                {success && <CAlert color="success">{success}</CAlert>}
                <CForm onSubmit={handleSubmit}>
                  <div className="mb-3">
                    <CFormLabel>Current Password</CFormLabel>
                    <PasswordInput value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} required />
                  </div>
                  <div className="mb-3">
                    <CFormLabel>New Password</CFormLabel>
                    <PasswordInput value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
                  </div>
                  <div className="mb-4">
                    <CFormLabel>Confirm New Password</CFormLabel>
                    <PasswordInput value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} required />
                  </div>
                  <CButton type="submit" color="primary" className="w-100" disabled={loading}>
                    {loading ? <CSpinner size="sm" className="me-2" /> : null}
                    Update Password
                  </CButton>
                </CForm>
              </CCardBody>
            </CCard>
          </CCol>
        </CRow>
      </CContainer>
    </div>
  )
}

export default ChangePassword
