import React from 'react'
import { useNavigate } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import {
  CAvatar,
  CBadge,
  CDropdown,
  CDropdownDivider,
  CDropdownHeader,
  CDropdownItem,
  CDropdownMenu,
  CDropdownToggle,
} from '@coreui/react'
import { cilAccountLogout, cilExternalLink, cilLockLocked, cilSettings, cilSpeedometer } from '@coreui/icons'
import CIcon from '@coreui/icons-react'

import { clearAuthStorage } from '../../services/api'

const AppHeaderDropdown = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const user = useSelector((state) => state.user)
  const displayName = user?.name || user?.email || 'Admin User'
  const initials = displayName.slice(0, 2).toUpperCase()

  const handleLogout = () => {
    clearAuthStorage()
    dispatch({ type: 'set', user: null })
    navigate('/authentication/login', { replace: true })
  }

  return (
    <CDropdown variant="nav-item">
      <CDropdownToggle placement="bottom-end" className="py-0 pe-0 d-flex align-items-center gap-2" caret={false}>
        <CAvatar color="primary" textColor="white" size="md">
          {initials}
        </CAvatar>
      </CDropdownToggle>
      <CDropdownMenu className="pt-0" placement="bottom-end">
        <CDropdownHeader className="bg-body-secondary fw-semibold mb-2">
          <div>{displayName}</div>
          <div className="small text-body-secondary fw-normal">{user?.email || ''}</div>
          <CBadge color="info" className="mt-1">
            {user?.role || 'ADMIN'}
          </CBadge>
        </CDropdownHeader>
        <CDropdownItem onClick={() => navigate('/dashboard')} style={{ cursor: 'pointer' }}>
          <CIcon icon={cilSpeedometer} className="me-2" />
          Dashboard
        </CDropdownItem>
        <CDropdownItem onClick={() => navigate('/settings')} style={{ cursor: 'pointer' }}>
          <CIcon icon={cilSettings} className="me-2" />
          Store &amp; Contact Settings
        </CDropdownItem>
        <CDropdownItem onClick={() => navigate('/authentication/change-password')} style={{ cursor: 'pointer' }}>
          <CIcon icon={cilLockLocked} className="me-2" />
          Change Password
        </CDropdownItem>
        <CDropdownItem href="/" target="_blank">
          <CIcon icon={cilExternalLink} className="me-2" />
          View Storefront
        </CDropdownItem>
        <CDropdownDivider />
        <CDropdownItem onClick={handleLogout} style={{ cursor: 'pointer' }} className="text-danger">
          <CIcon icon={cilAccountLogout} className="me-2" />
          Logout
        </CDropdownItem>
      </CDropdownMenu>
    </CDropdown>
  )
}

export default AppHeaderDropdown
