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
  CFormCheck,
  CFormInput,
  CFormLabel,
  CFormSelect,
  CFormTextarea,
  CInputGroup,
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

const CATEGORIES = ['Computing', 'Audio', 'Gaming', 'Mobile', 'Smart home', 'Wearables', 'Photography', 'Mali Mali', 'LPG Gas']

const emptyProduct = {
  id: '',
  title: '',
  category: 'Computing',
  sku: '',
  brand: 'Reign',
  price: '',
  originalPrice: '',
  stock: 10,
  badge: '',
  description: '',
  isOnOffer: false,
  images: [],
}

const Inventory = () => {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [catFilter, setCatFilter] = useState('All')
  const [feedback, setFeedback] = useState({ type: '', msg: '' })

  const [modalOpen, setModalOpen] = useState(false)
  const [isEditing, setIsEditing] = useState(false)
  const [form, setForm] = useState(emptyProduct)
  const [extraUrl, setExtraUrl] = useState('')
  const [saving, setSaving] = useState(false)

  const [broadcastOpen, setBroadcastOpen] = useState(false)
  const [broadcast, setBroadcast] = useState({
    campaignType: 'flash_sale',
    productId: '',
    subject: 'Weekend Flash Sale — Up to 40% OFF at Reign Electronics!',
    discountTag: 'UP TO 40% OFF',
    message: 'Shop genuine electronics, audio, laptops, and Mali Mali essentials in Molo Town today.',
  })
  const [sendingBroadcast, setSendingBroadcast] = useState(false)

  const loadProducts = async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/products?limit=250')
      setProducts(data.products || [])
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadProducts()
  }, [])

  const openAdd = () => {
    setIsEditing(false)
    setForm({ ...emptyProduct, images: [] })
    setExtraUrl('')
    setModalOpen(true)
  }

  const openEdit = (p) => {
    setIsEditing(true)
    const imgs = Array.isArray(p.images) && p.images.length
      ? p.images.filter(Boolean)
      : (p.image || p.imageUrl ? [p.image || p.imageUrl] : [])
    setForm({
      id: p.id,
      title: p.title || '',
      category: p.category || 'Computing',
      sku: p.sku || '',
      brand: p.brand || 'Reign',
      price: p.price || '',
      originalPrice: p.originalPrice || '',
      stock: p.stock ?? p.stockCount ?? 0,
      badge: p.badge || '',
      description: p.fullDescription || p.shortDescription || p.description || '',
      isOnOffer: Boolean(p.isDealOfDay || p.isOnOffer),
      images: imgs,
    })
    setExtraUrl('')
    setModalOpen(true)
  }

  const handleFilesSelected = (e) => {
    const files = Array.from(e.target.files || [])
    if (!files.length) return
    files.forEach((file) => {
      const reader = new FileReader()
      reader.onload = (evt) => {
        const b64 = evt.target.result
        if (b64) {
          setForm((prev) => ({
            ...prev,
            images: prev.images.includes(b64) ? prev.images : [...prev.images, b64],
          }))
        }
      }
      reader.readAsDataURL(file)
    })
  }

  const addExtraImageUrl = () => {
    const raw = extraUrl.trim()
    if (!raw) return
    const urls = raw.split(/[\n,]+/).map((s) => s.trim()).filter(Boolean)
    setForm((prev) => {
      const next = [...prev.images]
      urls.forEach((u) => {
        if (!next.includes(u)) next.push(u)
      })
      return { ...prev, images: next }
    })
    setExtraUrl('')
  }

  const setPrimaryImage = (idx) => {
    setForm((prev) => {
      const next = [...prev.images]
      const [chosen] = next.splice(idx, 1)
      next.unshift(chosen)
      return { ...prev, images: next }
    })
  }

  const removeImage = (idx) => {
    setForm((prev) => ({
      ...prev,
      images: prev.images.filter((_, i) => i !== idx),
    }))
  }

  const handleSaveProduct = async (e) => {
    e.preventDefault()
    setSaving(true)
    const primary = form.images[0] || 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80'
    const payload = {
      title: form.title.trim(),
      category: form.category,
      sku: form.sku.trim() || undefined,
      brand: form.brand.trim() || 'Reign',
      price: Number(form.price),
      originalPrice: form.originalPrice ? Number(form.originalPrice) : null,
      stock: parseInt(form.stock, 10) || 0,
      badge: form.badge.trim(),
      description: form.description.trim(),
      shortDescription: form.description.trim(),
      fullDescription: form.description.trim(),
      isDealOfDay: form.isOnOffer,
      isOnOffer: form.isOnOffer,
      isFeatured: form.isOnOffer,
      image: primary,
      imageUrl: primary,
      images: form.images.length ? form.images : [primary],
    }

    try {
      if (isEditing) {
        await api.put(`/products/${form.id}`, payload)
        setFeedback({ type: 'success', msg: `Updated "${payload.title}" with ${payload.images.length} image(s).` })
      } else {
        await api.post('/products', payload)
        setFeedback({ type: 'success', msg: `Created "${payload.title}" and synced to storefront.` })
      }
      setModalOpen(false)
      loadProducts()
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    } finally {
      setSaving(false)
    }
  }

  const adjustStock = async (p, delta) => {
    const nextStock = Math.max(0, (Number(p.stock) || 0) + delta)
    try {
      await api.put(`/products/${p.id}`, { stock: nextStock })
      setProducts((prev) => prev.map((x) => (x.id === p.id ? { ...x, stock: nextStock } : x)))
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    }
  }

  const toggleOffer = async (p) => {
    try {
      await api.post(`/products/${p.id}/toggle-offer`)
      loadProducts()
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    }
  }

  const deleteProd = async (p) => {
    if (!window.confirm(`Delete "${p.title}"?`)) return
    try {
      await api.delete(`/products/${p.id}`)
      setFeedback({ type: 'info', msg: `Deleted "${p.title}".` })
      loadProducts()
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    }
  }

  const handleBroadcast = async (e) => {
    e.preventDefault()
    setSendingBroadcast(true)
    try {
      const { data } = await api.post('/products/broadcast', broadcast)
      setFeedback({ type: 'success', msg: data.message || 'Marketing email broadcast sent!' })
      setBroadcastOpen(false)
    } catch (err) {
      setFeedback({ type: 'danger', msg: getApiError(err) })
    } finally {
      setSendingBroadcast(false)
    }
  }

  const filtered = products.filter((p) => {
    const matchCat = catFilter === 'All' || (p.category || '').toLowerCase() === catFilter.toLowerCase()
    const q = search.trim().toLowerCase()
    const matchQ = !q || (p.title || '').toLowerCase().includes(q) || (p.sku || '').toLowerCase().includes(q)
    return matchCat && matchQ
  })

  const previewImg = form.images[0] || 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80'

  return (
    <>
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h3 className="fw-bold mb-0">Products &amp; Multi-Image Catalog</h3>
          <small className="text-body-secondary">Edit frontend product details, upload multiple photos, and trigger promo broadcasts.</small>
        </div>
        <div className="d-flex gap-2 flex-wrap">
          <CButton color="warning" className="fw-semibold" onClick={() => setBroadcastOpen(true)}>
            Broadcast Promo Email
          </CButton>
          <CButton color="primary" onClick={openAdd}>
            + Add New Product
          </CButton>
        </div>
      </div>

      {feedback.msg && (
        <CAlert color={feedback.type || 'info'} dismissible onClose={() => setFeedback({ type: '', msg: '' })}>
          {feedback.msg}
        </CAlert>
      )}

      <CCard className="mb-4">
        <CCardHeader className="d-flex flex-wrap gap-2 justify-content-between align-items-center">
          <div className="d-flex flex-wrap gap-1">
            {['All', ...CATEGORIES].map((cat) => (
              <CButton
                key={cat}
                size="sm"
                color={catFilter === cat ? 'primary' : 'secondary'}
                variant={catFilter === cat ? undefined : 'outline'}
                onClick={() => setCatFilter(cat)}
              >
                {cat}
              </CButton>
            ))}
          </div>
          <CFormInput
            style={{ maxWidth: 260 }}
            size="sm"
            placeholder="Search title or SKU..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </CCardHeader>
        <CCardBody className="p-0">
          {loading ? (
            <div className="text-center py-5"><CSpinner color="primary" /></div>
          ) : (
            <CTable hover responsive className="mb-0 align-middle">
              <CTableHead>
                <CTableRow>
                  <CTableHeaderCell>Product</CTableHeaderCell>
                  <CTableHeaderCell>Category</CTableHeaderCell>
                  <CTableHeaderCell>Price</CTableHeaderCell>
                  <CTableHeaderCell>Stock</CTableHeaderCell>
                  <CTableHeaderCell>Offer</CTableHeaderCell>
                  <CTableHeaderCell className="text-end">Actions</CTableHeaderCell>
                </CTableRow>
              </CTableHead>
              <CTableBody>
                {filtered.map((p) => (
                  <CTableRow key={p.id}>
                    <CTableDataCell>
                      <div className="d-flex align-items-center gap-2">
                        <img
                          src={p.image || p.imageUrl}
                          alt={p.title}
                          style={{ width: 44, height: 44, objectFit: 'cover', borderRadius: 8 }}
                        />
                        <div>
                          <div className="fw-semibold">{p.title}</div>
                          <small className="text-body-secondary">
                            SKU: {p.sku} &bull; {(p.images && p.images.length) || 1} photo(s)
                          </small>
                        </div>
                      </div>
                    </CTableDataCell>
                    <CTableDataCell><CBadge color="secondary">{p.category}</CBadge></CTableDataCell>
                    <CTableDataCell>
                      <div className="fw-bold">KSh {Number(p.price || 0).toLocaleString()}</div>
                      {p.originalPrice > p.price && (
                        <small className="text-decoration-line-through text-body-secondary">
                          KSh {Number(p.originalPrice).toLocaleString()}
                        </small>
                      )}
                    </CTableDataCell>
                    <CTableDataCell>
                      <div className="d-inline-flex align-items-center gap-1">
                        <CButton size="sm" color="secondary" variant="outline" onClick={() => adjustStock(p, -1)}>-</CButton>
                        <span className="fw-bold px-2">{p.stock ?? 0}</span>
                        <CButton size="sm" color="secondary" variant="outline" onClick={() => adjustStock(p, 1)}>+</CButton>
                      </div>
                    </CTableDataCell>
                    <CTableDataCell>
                      <CButton
                        size="sm"
                        color={p.isDealOfDay || p.isOnOffer ? 'warning' : 'secondary'}
                        variant={p.isDealOfDay || p.isOnOffer ? undefined : 'outline'}
                        onClick={() => toggleOffer(p)}
                      >
                        {p.isDealOfDay || p.isOnOffer ? 'ON OFFER' : '+ Offer'}
                      </CButton>
                    </CTableDataCell>
                    <CTableDataCell className="text-end">
                      <div className="d-inline-flex gap-1">
                        <CButton size="sm" color="info" variant="outline" onClick={() => openEdit(p)}>Edit</CButton>
                        <CButton size="sm" color="danger" variant="outline" onClick={() => deleteProd(p)}>Delete</CButton>
                      </div>
                    </CTableDataCell>
                  </CTableRow>
                ))}
              </CTableBody>
            </CTable>
          )}
        </CCardBody>
      </CCard>

      {/* Add / Edit Product Modal with Multi-Image & Live Card Preview */}
      <CModal size="xl" visible={modalOpen} onClose={() => setModalOpen(false)}>
        <CModalHeader>
          <CModalTitle>{isEditing ? 'Edit Product & Live Storefront Preview' : 'Add Product to Catalog'}</CModalTitle>
        </CModalHeader>
        <CForm onSubmit={handleSaveProduct}>
          <CModalBody>
            <CRow className="g-4">
              <CCol lg={8}>
                <CRow className="g-3">
                  <CCol md={8}>
                    <CFormLabel>Product Title (As Displayed)</CFormLabel>
                    <CFormInput value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Category</CFormLabel>
                    <CFormSelect value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                      {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                    </CFormSelect>
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Selling Price (KSh)</CFormLabel>
                    <CFormInput type="number" min="0" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} required />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Original Price (Optional)</CFormLabel>
                    <CFormInput type="number" min="0" value={form.originalPrice} onChange={(e) => setForm({ ...form, originalPrice: e.target.value })} />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Stock Units</CFormLabel>
                    <CFormInput type="number" min="0" value={form.stock} onChange={(e) => setForm({ ...form, stock: e.target.value })} required />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>SKU Code</CFormLabel>
                    <CFormInput value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} placeholder="Auto if blank" />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Brand</CFormLabel>
                    <CFormInput value={form.brand} onChange={(e) => setForm({ ...form, brand: e.target.value })} />
                  </CCol>
                  <CCol md={4}>
                    <CFormLabel>Promo Badge</CFormLabel>
                    <CFormInput value={form.badge} onChange={(e) => setForm({ ...form, badge: e.target.value })} placeholder="e.g. -25%, Hot" />
                  </CCol>
                  <CCol xs={12}>
                    <div className="d-flex justify-content-between align-items-center mb-1">
                      <CFormLabel className="mb-0">Product Images (Upload Multiple or Add URLs)</CFormLabel>
                      <label className="btn btn-sm btn-outline-primary mb-0">
                        Upload Photo(s)
                        <input type="file" accept="image/*" multiple hidden onChange={handleFilesSelected} />
                      </label>
                    </div>
                    <CInputGroup className="mb-2">
                      <CFormInput
                        placeholder="Paste image URL (or multiple comma/newline separated)..."
                        value={extraUrl}
                        onChange={(e) => setExtraUrl(e.target.value)}
                      />
                      <CButton type="button" color="secondary" variant="outline" onClick={addExtraImageUrl}>
                        + Add Image
                      </CButton>
                    </CInputGroup>
                    <div className="d-flex flex-wrap gap-2 p-2 rounded border">
                      {form.images.length === 0 && (
                        <small className="text-body-secondary">No images added yet.</small>
                      )}
                      {form.images.map((url, idx) => (
                        <div key={idx} className="position-relative border rounded p-1" style={{ width: 92 }}>
                          <img src={url} alt={`Photo ${idx + 1}`} style={{ width: '100%', height: 64, objectFit: 'cover', borderRadius: 4 }} />
                          <div className="d-flex justify-content-between mt-1 gap-1">
                            {idx === 0 ? (
                              <CBadge color="success" style={{ fontSize: 9 }}>Primary</CBadge>
                            ) : (
                              <CButton size="sm" color="dark" className="py-0 px-1" style={{ fontSize: 9 }} onClick={() => setPrimaryImage(idx)}>
                                Main
                              </CButton>
                            )}
                            <CButton size="sm" color="danger" className="py-0 px-1" style={{ fontSize: 9 }} onClick={() => removeImage(idx)}>
                              &times;
                            </CButton>
                          </div>
                        </div>
                      ))}
                    </div>
                  </CCol>
                  <CCol xs={12}>
                    <CFormLabel>Frontend Description</CFormLabel>
                    <CFormTextarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
                  </CCol>
                  <CCol xs={12}>
                    <CFormCheck
                      id="offer-switch"
                      label="Feature in Flash Sale / Offers"
                      checked={form.isOnOffer}
                      onChange={(e) => setForm({ ...form, isOnOffer: e.target.checked })}
                    />
                  </CCol>
                </CRow>
              </CCol>

              <CCol lg={4}>
                <div className="p-3 rounded border h-100 d-flex flex-column justify-content-center align-items-center">
                  <div className="small text-uppercase text-body-secondary fw-bold mb-2">Live Storefront Card Preview</div>
                  <CCard style={{ width: 245, overflow: 'hidden' }}>
                    <img src={previewImg} alt="Preview" style={{ height: 145, width: '100%', objectFit: 'cover' }} />
                    <CCardBody className="p-2">
                      <div className="d-flex justify-content-between small text-body-secondary">
                        <span>{form.category}</span>
                        <span>4.9 ★</span>
                      </div>
                      <div className="fw-bold text-truncate my-1">{form.title || 'Product Title'}</div>
                      <div className="fw-bold fs-6">KSh {Number(form.price || 0).toLocaleString()}</div>
                    </CCardBody>
                  </CCard>
                </div>
              </CCol>
            </CRow>
          </CModalBody>
          <CModalFooter>
            <CButton color="secondary" variant="outline" onClick={() => setModalOpen(false)}>Cancel</CButton>
            <CButton type="submit" color="primary" disabled={saving}>
              {saving ? <CSpinner size="sm" className="me-2" /> : null}
              Save &amp; Sync to Storefront
            </CButton>
          </CModalFooter>
        </CForm>
      </CModal>

      {/* Marketing Broadcast Email Modal */}
      <CModal visible={broadcastOpen} onClose={() => setBroadcastOpen(false)}>
        <CModalHeader>
          <CModalTitle>Send Customer Marketing Email</CModalTitle>
        </CModalHeader>
        <CForm onSubmit={handleBroadcast}>
          <CModalBody>
            <div className="mb-3">
              <CFormLabel>Campaign Type</CFormLabel>
              <CFormSelect
                value={broadcast.campaignType}
                onChange={(e) => setBroadcast({ ...broadcast, campaignType: e.target.value })}
              >
                <option value="flash_sale">Flash Sale Alert</option>
                <option value="new_product">New Product Arrival</option>
              </CFormSelect>
            </div>
            <div className="mb-3">
              <CFormLabel>Featured Product (Optional)</CFormLabel>
              <CFormSelect
                value={broadcast.productId}
                onChange={(e) => setBroadcast({ ...broadcast, productId: e.target.value })}
              >
                <option value="">All Store Offers</option>
                {products.map((p) => <option key={p.id} value={p.id}>{p.title} (KSh {p.price})</option>)}
              </CFormSelect>
            </div>
            <div className="mb-3">
              <CFormLabel>Email Subject</CFormLabel>
              <CFormInput value={broadcast.subject} onChange={(e) => setBroadcast({ ...broadcast, subject: e.target.value })} required />
            </div>
            <div className="mb-3">
              <CFormLabel>Promo Tag</CFormLabel>
              <CFormInput value={broadcast.discountTag} onChange={(e) => setBroadcast({ ...broadcast, discountTag: e.target.value })} />
            </div>
            <div className="mb-2">
              <CFormLabel>Message Body</CFormLabel>
              <CFormTextarea rows={3} value={broadcast.message} onChange={(e) => setBroadcast({ ...broadcast, message: e.target.value })} required />
            </div>
          </CModalBody>
          <CModalFooter>
            <CButton color="secondary" variant="outline" onClick={() => setBroadcastOpen(false)}>Cancel</CButton>
            <CButton type="submit" color="warning" disabled={sendingBroadcast}>
              {sendingBroadcast ? <CSpinner size="sm" className="me-2" /> : null}
              Launch Broadcast
            </CButton>
          </CModalFooter>
        </CForm>
      </CModal>
    </>
  )
}

export default Inventory
