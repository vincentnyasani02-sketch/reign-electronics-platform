import React, { useEffect, useState } from 'react'
import {
  CAlert,
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CForm,
  CFormInput,
  CFormLabel,
  CFormSelect,
  CFormTextarea,
  CModal,
  CModalBody,
  CModalFooter,
  CModalHeader,
  CModalTitle,
  CSpinner,
  CTable,
  CTableBody,
  CTableDataCell,
  CTableHead,
  CTableHeaderCell,
  CTableRow,
} from '@coreui/react'
import api, { getApiError } from '../../services/api'

const STAGES = ['Received', 'Diagnosing', 'Repairing', 'Ready for Pickup', 'Delivered']

const Repairs = () => {
  const [tickets, setTickets] = useState([])
  const [loading, setLoading] = useState(true)
  const [alert, setAlert] = useState({ type: '', msg: '' })
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState({
    customerName: '',
    customerPhone: '',
    deviceModel: '',
    issueDescription: '',
    intakeMethod: 'Station Drop-off',
    estimatedCost: '',
  })

  const loadRepairs = async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/repairs')
      setTickets(data.tickets || data.repairs || [])
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadRepairs()
  }, [])

  const updateStage = async (t, stage) => {
    const tid = t.ticketId || t.ticket_id || t.id
    try {
      await api.put(`/repairs/${tid}/stage`, { stage })
      setAlert({ type: 'success', msg: `Ticket #${tid} updated to "${stage}".` })
      loadRepairs()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  const createTicket = async (e) => {
    e.preventDefault()
    try {
      await api.post('/repairs', {
        ...form,
        estimatedCost: Number(form.estimatedCost) || 0,
      })
      setModalOpen(false)
      setForm({ customerName: '', customerPhone: '', deviceModel: '', issueDescription: '', intakeMethod: 'Station Drop-off', estimatedCost: '' })
      setAlert({ type: 'success', msg: 'Repair ticket logged.' })
      loadRepairs()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <div>
          <h3 className="fw-bold mb-0">Repairs &amp; Tech Care Lab</h3>
          <small className="text-body-secondary">Manage station drop-off and rider pick-up diagnostic tickets</small>
        </div>
        <CButton color="primary" onClick={() => setModalOpen(true)}>+ Log Repair Ticket</CButton>
      </div>

      {alert.msg && (
        <CAlert color={alert.type} dismissible onClose={() => setAlert({ type: '', msg: '' })}>
          {alert.msg}
        </CAlert>
      )}

      <CCard>
        <CCardBody className="p-0">
          {loading ? (
            <div className="text-center py-5"><CSpinner color="primary" /></div>
          ) : (
            <CTable hover responsive className="mb-0 align-middle">
              <CTableHead>
                <CTableRow>
                  <CTableHeaderCell>Ticket #</CTableHeaderCell>
                  <CTableHeaderCell>Customer</CTableHeaderCell>
                  <CTableHeaderCell>Device &amp; Issue</CTableHeaderCell>
                  <CTableHeaderCell>Intake</CTableHeaderCell>
                  <CTableHeaderCell>Stage</CTableHeaderCell>
                </CTableRow>
              </CTableHead>
              <CTableBody>
                {tickets.map((t) => {
                  const tid = t.ticketId || t.ticket_id || t.id
                  return (
                    <CTableRow key={tid}>
                      <CTableDataCell className="fw-bold">{tid}</CTableDataCell>
                      <CTableDataCell>
                        <div>{t.customerName || t.customer_name}</div>
                        <small className="text-body-secondary">{t.customerPhone || t.customer_phone}</small>
                      </CTableDataCell>
                      <CTableDataCell>
                        <div className="fw-semibold">{t.deviceModel || t.device_model}</div>
                        <small className="text-body-secondary">{t.issueDescription || t.issue_description}</small>
                      </CTableDataCell>
                      <CTableDataCell><CBadge color="info">{t.intakeMethod || 'Station Drop-off'}</CBadge></CTableDataCell>
                      <CTableDataCell>
                        <CFormSelect
                          size="sm"
                          value={t.stage || t.status || 'Received'}
                          onChange={(e) => updateStage(t, e.target.value)}
                        >
                          {STAGES.map((st) => <option key={st} value={st}>{st}</option>)}
                        </CFormSelect>
                      </CTableDataCell>
                    </CTableRow>
                  )
                })}
                {tickets.length === 0 && (
                  <CTableRow>
                    <CTableDataCell colSpan={5} className="text-center py-4 text-body-secondary">
                      No repair tickets yet.
                    </CTableDataCell>
                  </CTableRow>
                )}
              </CTableBody>
            </CTable>
          )}
        </CCardBody>
      </CCard>

      <CModal visible={modalOpen} onClose={() => setModalOpen(false)}>
        <CModalHeader><CModalTitle>New Repair Ticket</CModalTitle></CModalHeader>
        <CForm onSubmit={createTicket}>
          <CModalBody>
            <div className="mb-2">
              <CFormLabel>Customer Name</CFormLabel>
              <CFormInput value={form.customerName} onChange={(e) => setForm({ ...form, customerName: e.target.value })} required />
            </div>
            <div className="mb-2">
              <CFormLabel>Phone</CFormLabel>
              <CFormInput value={form.customerPhone} onChange={(e) => setForm({ ...form, customerPhone: e.target.value })} required />
            </div>
            <div className="mb-2">
              <CFormLabel>Device Model</CFormLabel>
              <CFormInput value={form.deviceModel} onChange={(e) => setForm({ ...form, deviceModel: e.target.value })} required />
            </div>
            <div className="mb-2">
              <CFormLabel>Intake Method</CFormLabel>
              <CFormSelect value={form.intakeMethod} onChange={(e) => setForm({ ...form, intakeMethod: e.target.value })}>
                <option value="Station Drop-off">Station Drop-off</option>
                <option value="Rider Pick-up">Rider Pick-up</option>
              </CFormSelect>
            </div>
            <div className="mb-2">
              <CFormLabel>Estimated Cost (KSh)</CFormLabel>
              <CFormInput type="number" value={form.estimatedCost} onChange={(e) => setForm({ ...form, estimatedCost: e.target.value })} />
            </div>
            <div className="mb-2">
              <CFormLabel>Issue Description</CFormLabel>
              <CFormTextarea rows={2} value={form.issueDescription} onChange={(e) => setForm({ ...form, issueDescription: e.target.value })} required />
            </div>
          </CModalBody>
          <CModalFooter>
            <CButton color="secondary" variant="outline" onClick={() => setModalOpen(false)}>Cancel</CButton>
            <CButton type="submit" color="primary">Create Ticket</CButton>
          </CModalFooter>
        </CForm>
      </CModal>
    </>
  )
}

export default Repairs
