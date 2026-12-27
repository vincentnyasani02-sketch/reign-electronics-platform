import React from 'react'

const Dashboard = React.lazy(() => import('../features/dashboard/Dashboard'))
const PointOfSale = React.lazy(() => import('../features/pos/PointOfSale'))
const Inventory = React.lazy(() => import('../features/inventory/Inventory'))
const Orders = React.lazy(() => import('../features/orders/Orders'))
const Repairs = React.lazy(() => import('../features/repairs/Repairs'))
const Customers = React.lazy(() => import('../features/customers/Customers'))
const Users = React.lazy(() => import('../features/users/Users'))
const Settings = React.lazy(() => import('../features/settings/Settings'))
const Logout = React.lazy(() => import('../features/session/Logout'))

export const routes = [
  { path: '/', exact: true, name: 'Home' },
  { path: '/dashboard', name: 'Dashboard', element: Dashboard },
  { path: '/pos', name: 'Point of Sale', element: PointOfSale },
  { path: '/inventory', name: 'Products & Inventory', element: Inventory },
  { path: '/orders', name: 'Orders & Dispatch', element: Orders },
  { path: '/repairs', name: 'Repairs & Tech Care', element: Repairs },
  { path: '/customers', name: 'Customers', element: Customers },
  { path: '/users', name: 'Staff & Riders', element: Users },
  { path: '/settings', name: 'Settings & Contact Info', element: Settings },
  { path: '/logout', name: 'Logout', element: Logout },
]
