import React, { useEffect, useState } from 'react'
import {
  CAlert,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CCol,
  CForm,
  CFormCheck,
  CFormInput,
  CFormLabel,
  CFormSelect,
  CFormTextarea,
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

const Settings = () => {
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [alert, setAlert] = useState({ type: '', msg: '' })

  const [storeInfo, setStoreInfo] = useState({
    name: 'Reign Electronics & Mali Mali',
    email: 'hello@reignshop.com',
    hotline: '+254 712 345 678',
    whatsapp: '+254 712 345 678',
    hours: 'Mon-Sat: 8:00 AM - 8:30 PM | Sun: 10:00 AM - 6:00 PM',
    currency: 'KES',
    address: 'Posta Road, Opp. Post Office, Molo Town, Nakuru County, Kenya',
  })

  const [gateways, setGateways] = useState({ mpesa: true, stripe: true, paypal: true, pod: true })
  const [announcement, setAnnouncement] = useState('')
  const [flashSale, setFlashSale] = useState({ enabled: true, title: 'FLASH SALES', durationHours: 4, durationMinutes: 0 })
  const [loyalty, setLoyalty] = useState({ enabled: true, welcomePoints: 150, redemptionRate: 1, pointsEarnedRate: 0.01 })
  const [deliveryPoints, setDeliveryPoints] = useState([])
  const [newStation, setNewStation] = useState({ name: '', address: '', phone: '', fee: 0 })

  const loadConfig = async () => {
    setLoading(true)
    try {
      const [cfgRes, dpRes] = await Promise.all([
        api.get('/app-config'),
        api.get('/delivery-points').catch(() => ({ data: { deliveryPoints: [] } })),
      ])
      const cfg = cfgRes.data?.config || {}
      if (cfg.storeInfo) setStoreInfo((prev) => ({ ...prev, ...cfg.storeInfo }))
      if (cfg.gateways) setGateways((prev) => ({ ...prev, ...cfg.gateways }))
      if (cfg.announcement !== undefined) setAnnouncement(cfg.announcement || '')
      if (cfg.flashSale) setFlashSale((prev) => ({ ...prev, ...cfg.flashSale }))
      if (cfg.loyalty) setLoyalty((prev) => ({ ...prev, ...cfg.loyalty }))
      setDeliveryPoints(dpRes.data?.deliveryPoints || dpRes.data?.points || [])
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadConfig()
  }, [])

  const saveAllSettings = async (e) => {
    e.preventDefault()
    setSaving(true)
    setAlert({ type: '', msg: '' })
    try {
      const payload = {
        storeInfo: {
          ...storeInfo,
          phone: storeInfo.hotline,
          currencySymbol: storeInfo.currency === 'USD' ? '$' : storeInfo.currency === 'EUR' ? '€' : 'KSh',
        },
        gateways,
        announcement,
        flashSale,
        loyalty,
      }
      await api.post('/app-config', payload)
      setAlert({ type: 'success', msg: 'Store contact info, gateways, flash sale & loyalty settings saved and synced live!' })
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    } finally {
      setSaving(false)
    }
  }

  const addStation = async (e) => {
    e.preventDefault()
    try {
      await api.post('/delivery-points', newStation)
      setNewStation({ name: '', address: '', phone: '', fee: 0 })
      loadConfig()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  const deleteStation = async (id) => {
    try {
      await api.delete(`/delivery-points/${id}`)
      loadConfig()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  if (loading) {
    return <div className="text-center py-5"><CSpinner color="primary" /></div>
  }

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <div>
          <h3 className="fw-bold mb-0">Store Settings &amp; Customer Contact Info</h3>
          <small className="text-body-secondary">Changes sync immediately to the customer storefront footer, Contact page, and WhatsApp order buttons.</small>
        </div>
      </div>

      {alert.msg && (
        <CAlert color={alert.type} dismissible onClose={() => setAlert({ type: '', msg: '' })}>
          {alert.msg}
        </CAlert>
      )}

      <CForm onSubmit={saveAllSettings}>
        <CRow className="g-4 mb-4">
          <CCol lg={6}>
            <CCard className="h-100">
              <CCardHeader className="fw-bold">Customer Contact Information &amp; Store Identity</CCardHeader>
              <CCardBody>
                <div className="mb-3">
                  <CFormLabel>Store Brand Name</CFormLabel>
                  <CFormInput value={storeInfo.name || ''} onChange={(e) => setStoreInfo({ ...storeInfo, name: e.target.value })} required />
                </div>
                <div className="mb-3">
                  <CFormLabel>Contact Email</CFormLabel>
                  <CFormInput type="email" value={storeInfo.email || ''} onChange={(e) => setStoreInfo({ ...storeInfo, email: e.target.value })} required />
                </div>
                <CRow className="g-3 mb-3">
                  <CCol sm={6}>
                    <CFormLabel>Customer Hotline</CFormLabel>
                    <CFormInput value={storeInfo.hotline || ''} onChange={(e) => setStoreInfo({ ...storeInfo, hotline: e.target.value })} required />
                  </CCol>
                  <CCol sm={6}>
                    <CFormLabel>WhatsApp Order Number</CFormLabel>
                    <CFormInput value={storeInfo.whatsapp || ''} onChange={(e) => setStoreInfo({ ...storeInfo, whatsapp: e.target.value })} placeholder="+2547..." />
                  </CCol>
                </CRow>
                <CRow className="g-3 mb-3">
                  <CCol sm={8}>
                    <CFormLabel>Opening Hours</CFormLabel>
                    <CFormInput value={storeInfo.hours || ''} onChange={(e) => setStoreInfo({ ...storeInfo, hours: e.target.value })} />
                  </CCol>
                  <CCol sm={4}>
                    <CFormLabel>Currency</CFormLabel>
                    <CFormSelect value={storeInfo.currency || 'KES'} onChange={(e) => setStoreInfo({ ...storeInfo, currency: e.target.value })}>
                      <option value="KES">KES (KSh)</option>
                      <option value="USD">USD ($)</option>
                      <option value="EUR">EUR (€)</option>
                    </CFormSelect>
                  </CCol>
                </CRow>
                <div>
                  <CFormLabel>Showroom Physical Address</CFormLabel>
                  <CFormTextarea rows={2} value={storeInfo.address || ''} onChange={(e) => setStoreInfo({ ...storeInfo, address: e.target.value })} />
                </div>
              </CCardBody>
            </CCard>
          </CCol>

          <CCol lg={6}>
            <CCard className="h-100">
              <CCardHeader className="fw-bold">Payment Gateways, Flash Sale &amp; Loyalty</CCardHeader>
              <CCardBody>
                <div className="mb-3">
                  <CFormLabel className="fw-semibold">Enabled Checkout Gateways</CFormLabel>
                  <CFormCheck id="gw-mpesa" label="M-Pesa Daraja STK Push" checked={Boolean(gateways.mpesa)} onChange={(e) => setGateways({ ...gateways, mpesa: e.target.checked })} />
                  <CFormCheck id="gw-pod" label="Pay on Delivery (Cash / M-Pesa)" checked={Boolean(gateways.pod)} onChange={(e) => setGateways({ ...gateways, pod: e.target.checked })} />
                  <CFormCheck id="gw-card" label="Card / Stripe" checked={Boolean(gateways.stripe)} onChange={(e) => setGateways({ ...gateways, stripe: e.target.checked })} />
                  <CFormCheck id="gw-pp" label="PayPal" checked={Boolean(gateways.paypal)} onChange={(e) => setGateways({ ...gateways, paypal: e.target.checked })} />
                </div>
                <div className="mb-3">
                  <CFormLabel>Storewide Announcement</CFormLabel>
                  <CFormInput value={announcement} onChange={(e) => setAnnouncement(e.target.value)} placeholder="Flash sale or delivery notice..." />
                </div>
                <CRow className="g-2 mb-3">
                  <CCol sm={6}>
                    <CFormLabel>Flash Sale Duration (Hours)</CFormLabel>
                    <CFormInput type="number" min="1" value={flashSale.durationHours || 4} onChange={(e) => setFlashSale({ ...flashSale, durationHours: Number(e.target.value) })} />
                  </CCol>
                  <CCol sm={6}>
                    <CFormLabel>Welcome Loyalty Points</CFormLabel>
                    <CFormInput type="number" min="0" value={loyalty.welcomePoints ?? 150} onChange={(e) => setLoyalty({ ...loyalty, welcomePoints: Number(e.target.value) })} />
                  </CCol>
                </CRow>
                <CButton type="submit" color="primary" className="w-100 fw-bold" disabled={saving}>
                  {saving ? <CSpinner size="sm" className="me-2" /> : null}
                  Save All Settings &amp; Sync Live
                </CButton>
              </CCardBody>
            </CCard>
          </CCol>
        </CRow>
      </CForm>

      <CCard>
        <CCardHeader className="fw-bold">Pickup &amp; Delivery Stations ({deliveryPoints.length})</CCardHeader>
        <CCardBody>
          <CForm onSubmit={addStation} className="row g-2 mb-3">
            <CCol md={3}><CFormInput size="sm" placeholder="Station name" value={newStation.name} onChange={(e) => setNewStation({ ...newStation, name: e.target.value })} required /></CCol>
            <CCol md={4}><CFormInput size="sm" placeholder="Physical address" value={newStation.address} onChange={(e) => setNewStation({ ...newStation, address: e.target.value })} required /></CCol>
            <CCol md={2}><CFormInput size="sm" placeholder="Phone" value={newStation.phone} onChange={(e) => setNewStation({ ...newStation, phone: e.target.value })} /></CCol>
            <CCol md={2}><CFormInput size="sm" type="number" placeholder="Fee (KSh)" value={newStation.fee} onChange={(e) => setNewStation({ ...newStation, fee: Number(e.target.value) })} /></CCol>
            <CCol md={1}><CButton size="sm" type="submit" color="success" className="text-white w-100">Add</CButton></CCol>
          </CForm>
          <CTable hover responsive className="mb-0 align-middle">
            <CTableHead>
              <CTableRow>
                <CTableHeaderCell>Name</CTableHeaderCell>
                <CTableHeaderCell>Address</CTableHeaderCell>
                <CTableHeaderCell>Phone</CTableHeaderCell>
                <CTableHeaderCell>Fee</CTableHeaderCell>
                <CTableHeaderCell className="text-end">Action</CTableHeaderCell>
              </CTableRow>
            </CTableHead>
            <CTableBody>
              {deliveryPoints.map((dp) => (
                <CTableRow key={dp.id}>
                  <CTableDataCell className="fw-semibold">{dp.name}</CTableDataCell>
                  <CTableDataCell>{dp.address}</CTableDataCell>
                  <CTableDataCell>{dp.phone || '—'}</CTableDataCell>
                  <CTableDataCell>KSh {Number(dp.fee || 0).toLocaleString()}</CTableDataCell>
                  <CTableDataCell className="text-end">
                    <CButton size="sm" color="danger" variant="outline" onClick={() => deleteStation(dp.id)}>Remove</CButton>
                  </CTableDataCell>
                </CTableRow>
              ))}
            </CTableBody>
          </CTable>
        </CCardBody>
      </CCard>
    </>
  )
}

export default Settings
