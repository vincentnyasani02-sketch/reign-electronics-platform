import React, { useEffect, useRef, useState } from 'react'
import {
  CAlert,
  CBadge,
  CButton,
  CCard,
  CCardBody,
  CCardHeader,
  CCol,
  CFormInput,
  CFormLabel,
  CInputGroup,
  CInputGroupText,
  CModal,
  CModalBody,
  CModalFooter,
  CModalHeader,
  CModalTitle,
  CRow,
  CSpinner,
} from '@coreui/react'
import api, { getApiError } from '../../services/api'

const BANKNOTES = [100, 200, 500, 1000, 2000, 5000]
const PAYMENT_METHODS = ['Cash', 'M-Pesa', 'Card', 'Split']
const CATEGORIES = ['All', 'Computing', 'Audio', 'Gaming', 'Mobile', 'Smart home', 'Mali Mali', 'LPG Gas']

const PointOfSale = () => {
  const searchRef = useRef(null)
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [catFilter, setCatFilter] = useState('All')
  const [cart, setCart] = useState([])
  const [discountPct, setDiscountPct] = useState(0)
  const [paymentMethod, setPaymentMethod] = useState('Cash')
  const [customerName, setCustomerName] = useState('Walk-in Customer')
  const [customerPhone, setCustomerPhone] = useState('')
  const [tendered, setTendered] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [alert, setAlert] = useState({ type: '', msg: '' })
  const [receipt, setReceipt] = useState(null)

  useEffect(() => {
    setLoading(true)
    api
      .get('/products?limit=250')
      .then(({ data }) => setProducts(data.products || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    const onKeyDown = (e) => {
      if (e.key === 'F2') {
        e.preventDefault()
        searchRef.current?.focus()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  const addToCart = (p) => {
    if ((Number(p.stock) || 0) <= 0) {
      setAlert({ type: 'warning', msg: `"${p.title}" is currently out of stock.` })
      return
    }
    setCart((prev) => {
      const idx = prev.findIndex((i) => i.id === p.id)
      if (idx !== -1) {
        return prev.map((i, k) => (k === idx ? { ...i, qty: i.qty + 1 } : i))
      }
      return [
        ...prev,
        {
          id: p.id,
          sku: p.sku,
          title: p.title,
          price: Number(p.price) || 0,
          qty: 1,
          image: p.image || p.imageUrl,
        },
      ]
    })
  }

  const updateQty = (id, delta) => {
    setCart((prev) =>
      prev
        .map((i) => (i.id === id ? { ...i, qty: i.qty + delta } : i))
        .filter((i) => i.qty > 0),
    )
  }

  const removeItem = (id) => {
    setCart((prev) => prev.filter((i) => i.id !== id))
  }

  const getCartQty = (id) => cart.find((i) => i.id === id)?.qty || 0

  const totalUnits = cart.reduce((s, i) => s + i.qty, 0)
  const subtotal = cart.reduce((s, i) => s + i.price * i.qty, 0)
  const discountAmt = Math.round((subtotal * discountPct) / 100)
  const total = Math.max(0, subtotal - discountAmt)
  const tenderedNum = Number(tendered) || 0
  const changeDue = Math.max(0, tenderedNum - total)

  const handleCheckout = async () => {
    if (!cart.length) {
      setAlert({ type: 'warning', msg: 'Select at least one product to start a sale.' })
      return
    }
    if (paymentMethod === 'M-Pesa' && !customerPhone.trim()) {
      setAlert({ type: 'warning', msg: 'Enter customer M-Pesa phone number for STK Push.' })
      return
    }

    setSubmitting(true)
    setAlert({ type: '', msg: '' })
    try {
      const payload = {
        customerName: customerName.trim() || 'Walk-in Customer',
        customerPhone: customerPhone.trim() || '0700000000',
        paymentMethod,
        discount: discountAmt,
        subtotal,
        total,
        status: 'Delivered',
        orderType: 'POS',
        items: cart.map((i) => ({
          id: i.id,
          productId: i.id,
          sku: i.sku,
          title: i.title,
          price: i.price,
          quantity: i.qty,
        })),
      }

      if (paymentMethod === 'M-Pesa' && customerPhone.trim()) {
        await api
          .post('/payments/stk-push', {
            phone: customerPhone.trim(),
            amount: total,
            accountReference: 'POS-SALE',
          })
          .catch(() => null)
      }

      const { data } = await api.post('/orders/pos-checkout', payload).catch(() => api.post('/orders', payload))
      const orderId = data?.order?.orderId || data?.orderId || `POS-${Date.now().toString().slice(-4)}`
      setReceipt({
        orderId,
        date: new Date().toLocaleString(),
        items: cart,
        subtotal,
        discountAmt,
        total,
        tendered: tenderedNum || total,
        changeDue: tenderedNum > total ? changeDue : 0,
        paymentMethod,
        customerName: payload.customerName,
      })
      setCart([])
      setTendered('')
      setDiscountPct(0)
      setAlert({ type: 'success', msg: `Sale #${orderId} completed successfully!` })
    } catch (err) {
      setAlert({ type: 'danger', msg: getApiError(err) })
    } finally {
      setSubmitting(false)
    }
  }

  const filtered = products.filter((p) => {
    const matchCat =
      catFilter === 'All' || (p.category || '').toLowerCase().includes(catFilter.toLowerCase())
    const q = search.trim().toLowerCase()
    const matchQ =
      !q ||
      (p.title || '').toLowerCase().includes(q) ||
      (p.sku || '').toLowerCase().includes(q) ||
      (p.barcode || '').includes(q)
    return matchCat && matchQ
  })

  const handleBarcodeEnter = (e) => {
    if (e.key === 'Enter' && search.trim()) {
      const exact = products.find(
        (p) =>
          (p.barcode || '').toLowerCase() === search.trim().toLowerCase() ||
          (p.sku || '').toLowerCase() === search.trim().toLowerCase(),
      )
      if (exact) {
        addToCart(exact)
        setSearch('')
      } else if (filtered.length === 1) {
        addToCart(filtered[0])
        setSearch('')
      }
    }
  }

  return (
    <>
      {/* POS Top Bar */}
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h3 className="fw-bold mb-0">Point of Sale Terminal</h3>
          <small className="text-body-secondary">
            Fast retail checkout &bull; Press <kbd>F2</kbd> to scan/search &bull; Enter to quick-add
          </small>
        </div>
        <div className="d-flex align-items-center gap-2">
          <CBadge color="primary" className="px-3 py-2 fs-6">
            {products.length} Active SKUs
          </CBadge>
        </div>
      </div>

      {alert.msg && (
        <CAlert color={alert.type} dismissible onClose={() => setAlert({ type: '', msg: '' })}>
          {alert.msg}
        </CAlert>
      )}

      <CRow className="g-3 align-items-start">
        {/* LEFT: Product Catalog & Category Pills */}
        <CCol lg={7} xl={8}>
          <CCard className="border-0 shadow-sm">
            <CCardHeader className="p-3">
              <CInputGroup className="mb-2">
                <CInputGroupText className="fw-bold">SCAN / SEARCH</CInputGroupText>
                <CFormInput
                  ref={searchRef}
                  placeholder="Scan barcode or search product name, SKU..."
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  onKeyDown={handleBarcodeEnter}
                />
                {search && (
                  <CButton color="secondary" variant="outline" onClick={() => setSearch('')}>
                    Clear
                  </CButton>
                )}
              </CInputGroup>

              <div className="d-flex flex-wrap gap-1">
                {CATEGORIES.map((cat) => (
                  <CButton
                    key={cat}
                    size="sm"
                    color={catFilter === cat ? 'primary' : 'secondary'}
                    variant={catFilter === cat ? undefined : 'outline'}
                    className="rounded-pill px-3"
                    onClick={() => setCatFilter(cat)}
                  >
                    {cat}
                  </CButton>
                ))}
              </div>
            </CCardHeader>

            <CCardBody style={{ maxHeight: '68vh', overflowY: 'auto' }} className="p-3">
              {loading ? (
                <div className="text-center py-5">
                  <CSpinner color="primary" />
                </div>
              ) : filtered.length === 0 ? (
                <div className="text-center py-5 text-body-secondary">
                  No products match "{search}" in {catFilter}.
                </div>
              ) : (
                <CRow className="g-2">
                  {filtered.map((p) => {
                    const inCartQty = getCartQty(p.id)
                    const outOfStock = (Number(p.stock) || 0) <= 0
                    return (
                      <CCol xs={6} sm={4} xl={3} key={p.id}>
                        <CCard
                          className={`h-100 position-relative ${
                            inCartQty > 0 ? 'border-primary border-2' : 'border'
                          }`}
                          style={{
                            cursor: outOfStock ? 'not-allowed' : 'pointer',
                            opacity: outOfStock ? 0.55 : 1,
                            transition: 'transform 0.12s ease',
                          }}
                          onClick={() => addToCart(p)}
                        >
                          {inCartQty > 0 && (
                            <CBadge
                              color="primary"
                              shape="rounded-pill"
                              className="position-absolute top-0 end-0 m-1"
                              style={{ zIndex: 2 }}
                            >
                              {inCartQty}
                            </CBadge>
                          )}
                          <img
                            src={p.image || p.imageUrl}
                            alt={p.title}
                            style={{ height: 96, width: '100%', objectFit: 'cover' }}
                          />
                          <CCardBody className="p-2 d-flex flex-column">
                            <div
                              className="fw-semibold small lh-sm mb-1"
                              style={{
                                display: '-webkit-box',
                                WebkitLineClamp: 2,
                                WebkitBoxOrient: 'vertical',
                                overflow: 'hidden',
                                minHeight: '2.2em',
                              }}
                            >
                              {p.title}
                            </div>
                            <div className="mt-auto d-flex justify-content-between align-items-center pt-1">
                              <span className="fw-bold text-info small">
                                KSh {Number(p.price || 0).toLocaleString()}
                              </span>
                              <CBadge
                                color={outOfStock ? 'danger' : p.stock <= 5 ? 'warning' : 'success'}
                                style={{ fontSize: 10 }}
                              >
                                {outOfStock ? 'Out' : `${p.stock}`}
                              </CBadge>
                            </div>
                          </CCardBody>
                        </CCard>
                      </CCol>
                    )
                  })}
                </CRow>
              )}
            </CCardBody>
          </CCard>
        </CCol>

        {/* RIGHT: Sticky Register & Tender Panel */}
        <CCol lg={5} xl={4}>
          <CCard className="border-0 shadow-sm position-sticky" style={{ top: '5rem' }}>
            <CCardHeader className="d-flex justify-content-between align-items-center py-2 px-3">
              <div className="fw-bold">
                Current Ticket{' '}
                <CBadge color="info" className="ms-1">
                  {totalUnits} item{totalUnits === 1 ? '' : 's'}
                </CBadge>
              </div>
              <CButton
                size="sm"
                color="danger"
                variant="ghost"
                disabled={!cart.length}
                onClick={() => setCart([])}
              >
                Clear All
              </CButton>
            </CCardHeader>

            <CCardBody className="p-3">
              {/* Ticket Line Items */}
              <div
                style={{ maxHeight: 210, overflowY: 'auto' }}
                className="mb-3 pe-1 border-bottom pb-2"
              >
                {cart.length === 0 ? (
                  <div className="text-center text-body-secondary py-4 small">
                    Tap any product card on the left or scan a barcode to ring up a sale.
                  </div>
                ) : (
                  cart.map((item) => (
                    <div
                      key={item.id}
                      className="d-flex align-items-center gap-2 py-2 border-bottom border-opacity-25"
                    >
                      <img
                        src={item.image}
                        alt={item.title}
                        style={{ width: 36, height: 36, objectFit: 'cover', borderRadius: 6 }}
                      />
                      <div style={{ minWidth: 0, flex: 1 }}>
                        <div className="fw-semibold small text-truncate">{item.title}</div>
                        <small className="text-body-secondary">
                          KSh {item.price.toLocaleString()} &times; {item.qty} ={' '}
                          <strong>KSh {(item.price * item.qty).toLocaleString()}</strong>
                        </small>
                      </div>
                      <div className="d-flex align-items-center gap-1">
                        <CButton
                          size="sm"
                          color="secondary"
                          variant="outline"
                          className="px-2 py-0"
                          onClick={() => updateQty(item.id, -1)}
                        >
                          -
                        </CButton>
                        <span className="fw-bold small px-1">{item.qty}</span>
                        <CButton
                          size="sm"
                          color="secondary"
                          variant="outline"
                          className="px-2 py-0"
                          onClick={() => updateQty(item.id, 1)}
                        >
                          +
                        </CButton>
                        <CButton
                          size="sm"
                          color="danger"
                          variant="ghost"
                          className="px-1 py-0"
                          onClick={() => removeItem(item.id)}
                          title="Remove item"
                        >
                          &times;
                        </CButton>
                      </div>
                    </div>
                  ))
                )}
              </div>

              {/* Customer Details */}
              <CRow className="g-2 mb-2">
                <CCol sm={6}>
                  <CFormLabel className="small mb-1 text-body-secondary">Customer</CFormLabel>
                  <CFormInput
                    size="sm"
                    value={customerName}
                    onChange={(e) => setCustomerName(e.target.value)}
                  />
                </CCol>
                <CCol sm={6}>
                  <CFormLabel className="small mb-1 text-body-secondary">Phone (M-Pesa)</CFormLabel>
                  <CFormInput
                    size="sm"
                    placeholder="07..."
                    value={customerPhone}
                    onChange={(e) => setCustomerPhone(e.target.value)}
                  />
                </CCol>
              </CRow>

              {/* Segmented Payment Method */}
              <div className="mb-2">
                <CFormLabel className="small mb-1 text-body-secondary">Payment Method</CFormLabel>
                <div className="d-grid gap-1" style={{ gridTemplateColumns: 'repeat(4, 1fr)' }}>
                  {PAYMENT_METHODS.map((pm) => (
                    <CButton
                      key={pm}
                      size="sm"
                      color={paymentMethod === pm ? 'primary' : 'secondary'}
                      variant={paymentMethod === pm ? undefined : 'outline'}
                      onClick={() => setPaymentMethod(pm)}
                    >
                      {pm}
                    </CButton>
                  ))}
                </div>
              </div>

              {/* Discount Presets */}
              <div className="d-flex justify-content-between align-items-center mb-2">
                <span className="small text-body-secondary">Discount</span>
                <div className="d-flex gap-1">
                  {[0, 5, 10, 15].map((pct) => (
                    <CButton
                      key={pct}
                      size="sm"
                      color={discountPct === pct ? 'warning' : 'secondary'}
                      variant={discountPct === pct ? undefined : 'outline'}
                      className="py-0 px-2"
                      onClick={() => setDiscountPct(pct)}
                    >
                      {pct}%
                    </CButton>
                  ))}
                </div>
              </div>

              {/* Cash Banknote Quick Buttons */}
              {paymentMethod === 'Cash' && (
                <div className="mb-2">
                  <div className="d-flex flex-wrap gap-1 mb-1">
                    {BANKNOTES.map((note) => (
                      <CButton
                        key={note}
                        size="sm"
                        color="info"
                        variant="outline"
                        className="py-0 px-2"
                        onClick={() => setTendered(String(note))}
                      >
                        {note}
                      </CButton>
                    ))}
                    <CButton
                      size="sm"
                      color="success"
                      variant="outline"
                      className="py-0 px-2"
                      onClick={() => setTendered(String(total))}
                    >
                      Exact
                    </CButton>
                  </div>
                  <CInputGroup size="sm">
                    <CInputGroupText>Tendered KSh</CInputGroupText>
                    <CFormInput
                      type="number"
                      placeholder="0"
                      value={tendered}
                      onChange={(e) => setTendered(e.target.value)}
                    />
                  </CInputGroup>
                </div>
              )}

              {/* Totals Summary Box */}
              <div className="p-2 rounded border mb-3 small">
                <div className="d-flex justify-content-between">
                  <span className="text-body-secondary">Subtotal</span>
                  <span>KSh {subtotal.toLocaleString()}</span>
                </div>
                {discountAmt > 0 && (
                  <div className="d-flex justify-content-between text-warning">
                    <span>Discount ({discountPct}%)</span>
                    <span>- KSh {discountAmt.toLocaleString()}</span>
                  </div>
                )}
                <div className="d-flex justify-content-between align-items-center fw-bold fs-5 mt-1 pt-1 border-top">
                  <span>Total Due</span>
                  <span className="text-info">KSh {total.toLocaleString()}</span>
                </div>
                {paymentMethod === 'Cash' && tenderedNum > 0 && (
                  <div className="d-flex justify-content-between text-success fw-bold mt-1">
                    <span>Change Due</span>
                    <span>KSh {changeDue.toLocaleString()}</span>
                  </div>
                )}
              </div>

              <CButton
                color="success"
                className="w-100 text-white fw-bold py-2 fs-6"
                disabled={submitting || !cart.length}
                onClick={handleCheckout}
              >
                {submitting ? <CSpinner size="sm" className="me-2" /> : null}
                Complete Sale &bull; KSh {total.toLocaleString()}
              </CButton>
            </CCardBody>
          </CCard>
        </CCol>
      </CRow>

      {/* Thermal Receipt Modal */}
      <CModal visible={Boolean(receipt)} onClose={() => setReceipt(null)}>
        <CModalHeader>
          <CModalTitle>POS Receipt #{receipt?.orderId}</CModalTitle>
        </CModalHeader>
        <CModalBody>
          {receipt && (
            <div className="font-monospace small p-2">
              <div className="text-center mb-2">
                <div className="fw-bold fs-6">REIGN ELECTRONICS &amp; MALI MALI</div>
                <div>Molo Town &bull; Official POS Receipt</div>
                <div className="text-body-secondary">{receipt.date}</div>
              </div>
              <hr />
              <div>Receipt: #{receipt.orderId}</div>
              <div>Customer: {receipt.customerName}</div>
              <div>Payment: {receipt.paymentMethod}</div>
              <hr />
              {receipt.items.map((it) => (
                <div key={it.id} className="d-flex justify-content-between mb-1">
                  <span>
                    {it.title} x{it.qty}
                  </span>
                  <span>KSh {(it.price * it.qty).toLocaleString()}</span>
                </div>
              ))}
              <hr />
              <div className="d-flex justify-content-between">
                <span>Subtotal:</span>
                <span>KSh {receipt.subtotal.toLocaleString()}</span>
              </div>
              {receipt.discountAmt > 0 && (
                <div className="d-flex justify-content-between">
                  <span>Discount:</span>
                  <span>- KSh {receipt.discountAmt.toLocaleString()}</span>
                </div>
              )}
              <div className="d-flex justify-content-between fw-bold fs-6 mt-1">
                <span>TOTAL PAID:</span>
                <span>KSh {receipt.total.toLocaleString()}</span>
              </div>
              {receipt.changeDue > 0 && (
                <div className="d-flex justify-content-between mt-1">
                  <span>Change:</span>
                  <span>KSh {receipt.changeDue.toLocaleString()}</span>
                </div>
              )}
            </div>
          )}
        </CModalBody>
        <CModalFooter>
          <CButton color="secondary" variant="outline" onClick={() => window.print()}>
            Print Receipt
          </CButton>
          <CButton color="primary" onClick={() => setReceipt(null)}>
            New Sale
          </CButton>
        </CModalFooter>
      </CModal>
    </>
  )
}

export default PointOfSale
