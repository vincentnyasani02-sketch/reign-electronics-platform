import CIcon from '@coreui/icons-react'
import {
  cilAccountLogout,
  cilCart,
  cilCash,
  cilList,
  cilPeople,
  cilSettings,
  cilSpeedometer,
  cilTruck,
  cilUser,
  cilCog,
} from '@coreui/icons'
import { CNavItem, CNavTitle } from '@coreui/react'

const navigation = [
  {
    component: CNavItem,
    name: 'Dashboard',
    to: '/dashboard',
    icon: <CIcon icon={cilSpeedometer} customClassName="nav-icon" />,
  },
  { component: CNavTitle, name: 'Store & Sales' },
  {
    component: CNavItem,
    name: 'Point of Sale (POS)',
    to: '/pos',
    icon: <CIcon icon={cilCart} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Products & Inventory',
    to: '/inventory',
    icon: <CIcon icon={cilList} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Orders & Dispatch',
    to: '/orders',
    icon: <CIcon icon={cilTruck} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Repairs & Tech Care',
    to: '/repairs',
    icon: <CIcon icon={cilCog} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Customers',
    to: '/customers',
    icon: <CIcon icon={cilPeople} customClassName="nav-icon" />,
  },
  { component: CNavTitle, name: 'Administration' },
  {
    component: CNavItem,
    name: 'Staff & Riders',
    to: '/users',
    icon: <CIcon icon={cilUser} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Settings & Contact Info',
    to: '/settings',
    icon: <CIcon icon={cilSettings} customClassName="nav-icon" />,
  },
  {
    component: CNavItem,
    name: 'Change Password',
    to: '/authentication/change-password',
    icon: <CIcon icon={cilCash} customClassName="nav-icon" />,
  },
  { component: CNavTitle, name: 'Session' },
  {
    component: CNavItem,
    name: 'Logout',
    to: '/logout',
    icon: <CIcon icon={cilAccountLogout} customClassName="nav-icon" />,
  },
]

export default navigation
