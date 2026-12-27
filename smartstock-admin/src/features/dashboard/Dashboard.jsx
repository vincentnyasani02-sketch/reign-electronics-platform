import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CCol,
  CRow,
  CSpinner,
  CTable,
  CTableBody,
  CTableDataCell,
  CTableHead,
  CTableHeaderCell,
  CTableRow,
} from '@coreui/react'
import { CChartBar } from '@coreui/react-chartjs'
import api from '../../services/api'

const Dashboard = () => {
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [stats, setStats] = useState({})
  const [orders, setOrders] = useState([])
  const [products, setProducts] = useState([])
  const [repairs, setRepairs] = useState([])

  const loadData = async () => {
    setLoading(true)
    try {
      const [statsRes, ordersRes, prodRes, repRes] = await Promise.all([
        api.get('/stats/dashboard').catch(() => ({ data: {} })),
        api.get('/orders').catch(() => ({ data: { orders: [] } })),
        api.get('/products?limit=200').catch(() => ({ data: { products: [] } })),
        api.get('/repairs').catch(() => ({ data: { tickets: [] } })),
      ])
      setStats(statsRes.data?.stats || statsRes.data || {})
      setOrders(ordersRes.data?.orders || [])
      setProducts(prodRes.data?.products || [])
      setRepairs(repRes.data?.tickets || repRes.data?.repairs || [])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadData()
  }, [])

  const totalRevenue =
    Number(stats.totalRevenue ?? stats.revenue ?? orders.reduce((s, o) => s + (Number(o.total || o.totalAmount) || 0), 0))
  const lowStockCount = products.filter((p) => Number(p.stock) <= 5).length
  const activeRepairsCount = repairs.filter((r) => (r.stage || r.status || '').toLowerCase() !== 'delivered').length

  const categoryTotals = {}
  products.forEach((p) => {
    const cat = p.category || 'Other'
    categoryTotals[cat] = (categoryTotals[cat] || 0) + 1
  })

  const statusColor = (status = '') => {
    const s = status.toLowerCase()
    if (s === 'delivered' || s === 'completed') return 'success'
    if (s === 'shipped' || s === 'processing') return 'info'
    if (s === 'cancelled') return 'danger'
    return 'warning'
  }

  return (
    <>
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
        <div>
          <h3 className="fw-bold mb-0">Executive Dashboard</h3>
          <small className="text-body-secondary">Live Reign Electronics &amp; Mali Mali Operations</small>
        </div>
        <div className="d-flex gap-2 flex-wrap">
          <CButton color="primary" onClick={() => navigate('/pos')}>Open POS Terminal</CButton>
          <CButton color="success" className="text-white" onClick={() => navigate('/inventory')}>Manage Products</CButton>
          <CButton color="secondary" variant="outline" onClick={loadData} disabled={loading}>
            {loading ? <CSpinner size="sm" /> : 'Refresh'}
          </CButton>
        </div>
      </div>

      <CRow className="g-3 mb-4">
        <CCol sm={6} xl={3}>
          <CCard className="ss-kpi-card border-start border-4 border-primary h-100">
            <CCardBody>
              <div className="text-body-secondary small text-uppercase fw-semibold">Total Revenue</div>
              <div className="fs-4 fw-bold mt-1">KSh {totalRevenue.toLocaleString()}</div>
              <div className="small text-success mt-1">{orders.length} total orders</div>
            </CCardBody>
          </CCard>
        </CCol>
        <CCol sm={6} xl={3}>
          <CCard className="ss-kpi-card border-start border-4 border-info h-100">
            <CCardBody>
              <div className="text-body-secondary small text-uppercase fw-semibold">Catalog Products</div>
              <div className="fs-4 fw-bold mt-1">{products.length}</div>
              <div className="small text-warning mt-1">{lowStockCount} low stock items</div>
            </CCardBody>
          </CCard>
        </CCol>
        <CCol sm={6} xl={3}>
          <CCard className="ss-kpi-card border-start border-4 border-warning h-100">
            <CCardBody>
              <div className="text-body-secondary small text-uppercase fw-semibold">Pending Dispatch</div>
              <div className="fs-4 fw-bold mt-1">
                {orders.filter((o) => (o.status || '').toLowerCase() !== 'delivered').length}
              </div>
              <div className="small text-body-secondary mt-1">Orders awaiting delivery</div>
            </CCardBody>
          </CCard>
        </CCol>
        <CCol sm={6} xl={3}>
          <CCard className="ss-kpi-card border-start border-4 border-success h-100">
            <CCardBody>
              <div className="text-body-secondary small text-uppercase fw-semibold">Active Repairs</div>
              <div className="fs-4 fw-bold mt-1">{activeRepairsCount}</div>
              <div className="small text-body-secondary mt-1">{repairs.length} total tickets</div>
            </CCardBody>
          </CCard>
        </CCol>
      </CRow>

      <CRow className="g-4">
        <CCol lg={7}>
          <CCard className="h-100">
            <CCardHeader className="d-flex justify-content-between align-items-center fw-bold">
              <span>Recent Customer &amp; POS Orders</span>
              <CButton size="sm" color="link" onClick={() => navigate('/orders')}>View All</CButton>
            </CCardHeader>
            <CCardBody className="p-0">
              <CTable hover responsive className="mb-0 align-middle">
                <CTableHead>
                  <CTableRow>
                    <CTableHeaderCell>Order</CTableHeaderCell>
                    <CTableHeaderCell>Customer</CTableHeaderCell>
                    <CTableHeaderCell>Total</CTableHeaderCell>
                    <CTableHeaderCell>Status</CTableHeaderCell>
                  </CTableRow>
                </CTableHead>
                <CTableBody>
                  {orders.slice(0, 8).map((o) => (
                    <CTableRow key={o.id || o.orderId}>
                      <CTableDataCell className="fw-semibold">#{o.orderId || o.order_id || o.id}</CTableDataCell>
                      <CTableDataCell>{o.customerName || o.customer_name || 'Walk-in'}</CTableDataCell>
                      <CTableDataCell className="fw-bold">KSh {Number(o.total || o.totalAmount || 0).toLocaleString()}</CTableDataCell>
                      <CTableDataCell>
                        <CBadge color={statusColor(o.status)}>{o.status || 'Pending'}</CBadge>
                      </CTableDataCell>
                    </CTableRow>
                  ))}
                  {orders.length === 0 && (
                    <CTableRow>
                      <CTableDataCell colSpan={4} className="text-center py-4 text-body-secondary">
                        No orders recorded yet.
                      </CTableDataCell>
                    </CTableRow>
                  )}
                </CTableBody>
              </CTable>
            </CCardBody>
          </CCard>
        </CCol>

        <CCol lg={5}>
          <CCard className="h-100">
            <CCardHeader className="fw-bold">Inventory by Category</CCardHeader>
            <CCardBody>
              <CChartBar
                data={{
                  labels: Object.keys(categoryTotals),
                  datasets: [
                    {
                      label: 'Products',
                      backgroundColor: '#5856d6',
                      data: Object.values(categoryTotals),
                    },
                  ],
                }}
                options={{
                  plugins: { legend: { display: false } },
                  scales: { y: { beginAtZero: true } },
                }}
              />
            </CCardBody>
          </CCard>
        </CCol>
      </CRow>
    </>
  )
}

export default Dashboard
