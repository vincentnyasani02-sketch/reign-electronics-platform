import React, { useEffect, useState } from 'react'
import {
  CAlert,
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CFormSelect,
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

const STATUSES = ['All', 'Pending', 'Processing', 'Shipped', 'Delivered', 'Cancelled']

const Orders = () => {
  const [orders, setOrders] = useState([])
  const [riders, setRiders] = useState([])
  const [filter, setFilter] = useState('All')
  const [loading, setLoading] = useState(true)
  const [alert, setAlert] = useState({ type: '', msg: '' })
  const [selectedOrder, setSelectedOrder] = useState(null)

  const loadOrders = async () => {
    setLoading(true)
    try {
      const [ordRes, ridRes] = await Promise.all([
        api.get('/orders'),
        api.get('/riders').catch(() => ({ data: { riders: [] } })),
      ])
      setOrders(ordRes.data?.orders || [])
      setRiders(ridRes.data?.riders || [])
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadOrders()
  }, [])

  const updateStatus = async (order, status) => {
    const oid = order.orderId || order.order_id || order.id
    try {
      await api.put(`/orders/${oid}/status`, { status })
      setAlert({ type: 'success', msg: `Order #${oid} marked as ${status}.` })
      loadOrders()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  const assignRider = async (order, riderId) => {
    if (!riderId) return
    const oid = order.orderId || order.order_id || order.id
    try {
      await api.post('/riders/assign', { orderId: oid, riderId })
      setAlert({ type: 'success', msg: `Rider assigned to Order #${oid}.` })
      loadOrders()
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    }
  }

  const visible = orders.filter((o) => filter === 'All' || (o.status || '').toLowerCase() === filter.toLowerCase())

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <div>
          <h3 className="fw-bold mb-0">Orders &amp; Rider Dispatch</h3>
          <small className="text-body-secondary">Mark orders as Delivered to unlock verified customer product reviews.</small>
        </div>
        <CButton color="secondary" variant="outline" onClick={loadOrders}>Refresh</CButton>
      </div>

      {alert.msg && (
        <CAlert color={alert.type} dismissible onClose={() => setAlert({ type: '', msg: '' })}>
          {alert.msg}
        </CAlert>
      )}

      <CCard>
        <CCardHeader className="d-flex flex-wrap gap-1">
          {STATUSES.map((s) => (
            <CButton
              key={s}
              size="sm"
              color={filter === s ? 'primary' : 'secondary'}
              variant={filter === s ? undefined : 'outline'}
              onClick={() => setFilter(s)}
            >
              {s}
            </CButton>
          ))}
        </CCardHeader>
        <CCardBody className="p-0">
          {loading ? (
            <div className="text-center py-5"><CSpinner color="primary" /></div>
          ) : (
            <CTable hover responsive className="mb-0 align-middle">
              <CTableHead>
                <CTableRow>
                  <CTableHeaderCell>Order #</CTableHeaderCell>
                  <CTableHeaderCell>Customer</CTableHeaderCell>
                  <CTableHeaderCell>Total</CTableHeaderCell>
                  <CTableHeaderCell>Status</CTableHeaderCell>
                  <CTableHeaderCell>Assign Rider</CTableHeaderCell>
                  <CTableHeaderCell className="text-end">Details</CTableHeaderCell>
                </CTableRow>
              </CTableHead>
              <CTableBody>
                {visible.map((o) => {
                  const oid = o.orderId || o.order_id || o.id
                  return (
                    <CTableRow key={oid}>
                      <CTableDataCell className="fw-bold">#{oid}</CTableDataCell>
                      <CTableDataCell>
                        <div>{o.customerName || o.customer_name || 'Customer'}</div>
                        <small className="text-body-secondary">{o.customerPhone || o.customer_phone || ''}</small>
                      </CTableDataCell>
                      <CTableDataCell className="fw-bold">KSh {Number(o.total || o.totalAmount || 0).toLocaleString()}</CTableDataCell>
                      <CTableDataCell>
                        <CFormSelect
                          size="sm"
                          style={{ minWidth: 130 }}
                          value={o.status || 'Pending'}
                          onChange={(e) => updateStatus(o, e.target.value)}
                        >
                          {STATUSES.filter((x) => x !== 'All').map((st) => (
                            <option key={st} value={st}>{st}</option>
                          ))}
                        </CFormSelect>
                      </CTableDataCell>
                      <CTableDataCell>
                        <CFormSelect
                          size="sm"
                          style={{ minWidth: 150 }}
                          value={o.riderId || o.rider_id || ''}
                          onChange={(e) => assignRider(o, e.target.value)}
                        >
                          <option value="">Select Rider...</option>
                          {riders.map((r) => (
                            <option key={r.id} value={r.id}>{r.name || r.fullName}</option>
                          ))}
                        </CFormSelect>
                      </CTableDataCell>
                      <CTableDataCell className="text-end">
                        <CButton size="sm" color="info" variant="outline" onClick={() => setSelectedOrder(o)}>
                          View
                        </CButton>
                      </CTableDataCell>
                    </CTableRow>
                  )
                })}
                {visible.length === 0 && (
                  <CTableRow>
                    <CTableDataCell colSpan={6} className="text-center py-4 text-body-secondary">
                      No orders in this status.
                    </CTableDataCell>
                  </CTableRow>
                )}
              </CTableBody>
            </CTable>
          )}
        </CCardBody>
      </CCard>

      <CModal visible={Boolean(selectedOrder)} onClose={() => setSelectedOrder(null)}>
        <CModalHeader><CModalTitle>Order #{selectedOrder?.orderId || selectedOrder?.id}</CModalTitle></CModalHeader>
        <CModalBody>
          {selectedOrder && (
            <div className="small">
              <div><strong>Customer:</strong> {selectedOrder.customerName || selectedOrder.customer_name}</div>
              <div><strong>Phone:</strong> {selectedOrder.customerPhone || selectedOrder.customer_phone}</div>
              <div><strong>Address:</strong> {selectedOrder.deliveryAddress || selectedOrder.address || 'Pickup'}</div>
              <div><strong>Items:</strong> {selectedOrder.itemsSummary || selectedOrder.items_summary}</div>
              <div className="mt-2">
                <CBadge color="success">Total: KSh {Number(selectedOrder.total || selectedOrder.totalAmount || 0).toLocaleString()}</CBadge>
              </div>
            </div>
          )}
        </CModalBody>
        <CModalFooter>
          <CButton color="secondary" onClick={() => setSelectedOrder(null)}>Close</CButton>
        </CModalFooter>
      </CModal>
    </>
  )
}

export default Orders
