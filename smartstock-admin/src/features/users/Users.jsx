import React, { useEffect, useState } from 'react'
import {
  CAlert,
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CCol,
  CForm,
  CFormInput,
  CFormLabel,
  CFormSelect,
  CModal,
  CModalBody,
  CModalFooter,
  CModalHeader,
  CModalTitle,
  CRow,
  CSpinner,
  CTable,
  CTableBody,
  CTableDataCell,
  CTableHead,
  CTableHeaderCell,
  CTableRow,
} from '@coreui/react'
import api, { getApiError } from '../../services/api'

const Users = () => {
  const [staff, setStaff] = useState([])
  const [riders, setRiders] = useState([])
  const [loading, setLoading] = useState(true)
  const [alert, setAlert] = useState({ type: '', msg: '' })
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState({ name: '', email: '', phone: '', role: 'MANAGER', password: '' })

  const loadAll = async () => {
    setLoading(true)
    try {
      const [sRes, rRes] = await Promise.all([
        api.get('/auth/staff').catch(() => ({ data: { staff: [] } })),
        api.get('/riders').catch(() => ({ data: { riders: [] } })),
      ])
      setStaff(sRes.data?.staff || [])
      setRiders(rRes.data?.riders || [])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadAll()
  }, [])

  const handleAddStaff = async (e) => {
    e.preventDefault()
    try {
      await api.post('/auth/staff', form)
      setModalOpen(false)
      setForm({ name: '', email: '', phone: '', role: 'MANAGER', password: '' })
      setAlert({ type: 'success', msg: 'Staff account created with 2FA enabled.' })
      loadAll()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  const toggleStatus = async (u) => {
    const nextStatus = (u.status || 'ACTIVE').toUpperCase() === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
    try {
      await api.put(`/auth/staff/${u.id}/status`, { status: nextStatus })
      loadAll()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <div>
          <h3 className="fw-bold mb-0">Staff &amp; Delivery Riders</h3>
          <small className="text-body-secondary">Manage administrative accounts (2FA enforced) and dispatch riders</small>
        </div>
        <CButton color="primary" onClick={() => setModalOpen(true)}>+ Add Staff Account</CButton>
      </div>

      {alert.msg && (
        <CAlert color={alert.type} dismissible onClose={() => setAlert({ type: '', msg: '' })}>
          {alert.msg}
        </CAlert>
      )}

      <CRow className="g-4">
        <CCol lg={7}>
          <CCard>
            <CCardHeader className="fw-bold">Staff &amp; Admin Accounts ({staff.length})</CCardHeader>
            <CCardBody className="p-0">
              {loading ? (
                <div className="text-center py-4"><CSpinner color="primary" /></div>
              ) : (
                <CTable hover responsive className="mb-0 align-middle">
                  <CTableHead>
                    <CTableRow>
                      <CTableHeaderCell>Name</CTableHeaderCell>
                      <CTableHeaderCell>Role</CTableHeaderCell>
                      <CTableHeaderCell>Status</CTableHeaderCell>
                      <CTableHeaderCell className="text-end">Action</CTableHeaderCell>
                    </CTableRow>
                  </CTableHead>
                  <CTableBody>
                    {staff.map((u) => (
                      <CTableRow key={u.id}>
                        <CTableDataCell>
                          <div className="fw-semibold">{u.name}</div>
                          <small className="text-body-secondary">{u.email}</small>
                        </CTableDataCell>
                        <CTableDataCell><CBadge color="info">{u.role}</CBadge></CTableDataCell>
                        <CTableDataCell>
                          <CBadge color={(u.status || 'ACTIVE').toUpperCase() === 'ACTIVE' ? 'success' : 'danger'}>
                            {u.status || 'ACTIVE'}
                          </CBadge>
                        </CTableDataCell>
                        <CTableDataCell className="text-end">
                          <CButton size="sm" color="secondary" variant="outline" onClick={() => toggleStatus(u)}>
                            {(u.status || 'ACTIVE').toUpperCase() === 'ACTIVE' ? 'Disable' : 'Activate'}
                          </CButton>
                        </CTableDataCell>
                      </CTableRow>
                    ))}
                  </CTableBody>
                </CTable>
              )}
            </CCardBody>
          </CCard>
        </CCol>

        <CCol lg={5}>
          <CCard>
            <CCardHeader className="fw-bold">Delivery Riders ({riders.length})</CCardHeader>
            <CCardBody className="p-0">
              <CTable hover responsive className="mb-0 align-middle">
                <CTableHead>
                  <CTableRow>
                    <CTableHeaderCell>Rider</CTableHeaderCell>
                    <CTableHeaderCell>Phone</CTableHeaderCell>
                    <CTableHeaderCell>Status</CTableHeaderCell>
                  </CTableRow>
                </CTableHead>
                <CTableBody>
                  {riders.map((r) => (
                    <CTableRow key={r.id}>
                      <CTableDataCell className="fw-semibold">{r.name || r.fullName}</CTableDataCell>
                      <CTableDataCell>{r.phone || '—'}</CTableDataCell>
                      <CTableDataCell><CBadge color="success">{r.status || 'Available'}</CBadge></CTableDataCell>
                    </CTableRow>
                  ))}
                  {riders.length === 0 && (
                    <CTableRow>
                      <CTableDataCell colSpan={3} className="text-center py-4 text-body-secondary">No riders registered.</CTableDataCell>
                    </CTableRow>
                  )}
                </CTableBody>
              </CTable>
            </CCardBody>
          </CCard>
        </CCol>
      </CRow>

      <CModal visible={modalOpen} onClose={() => setModalOpen(false)}>
        <CModalHeader><CModalTitle>Create Staff Account</CModalTitle></CModalHeader>
        <CForm onSubmit={handleAddStaff}>
          <CModalBody>
            <div className="mb-2"><CFormLabel>Full Name</CFormLabel><CFormInput value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></div>
            <div className="mb-2"><CFormLabel>Email (2FA)</CFormLabel><CFormInput type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></div>
            <div className="mb-2"><CFormLabel>Phone</CFormLabel><CFormInput value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
            <div className="mb-2">
              <CFormLabel>Role</CFormLabel>
              <CFormSelect value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                <option value="ADMIN">ADMIN</option>
                <option value="MANAGER">MANAGER</option>
                <option value="CASHIER">CASHIER</option>
                <option value="INVENTORY_OFFICER">INVENTORY_OFFICER</option>
              </CFormSelect>
            </div>
            <div className="mb-2"><CFormLabel>Initial Password</CFormLabel><CFormInput type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required minLength={6} /></div>
          </CModalBody>
          <CModalFooter>
            <CButton color="secondary" variant="outline" onClick={() => setModalOpen(false)}>Cancel</CButton>
            <CButton type="submit" color="primary">Create Staff</CButton>
          </CModalFooter>
        </CForm>
      </CModal>
    </>
  )
}

export default Users
