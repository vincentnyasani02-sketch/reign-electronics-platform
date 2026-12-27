import React, { Suspense, useEffect } from 'react'
import { HashRouter, Navigate, Route, Routes } from 'react-router-dom'
import { useSelector } from 'react-redux'
import { CSpinner, useColorModes } from '@coreui/react'

import '../scss/style.scss'

const AppLayout = React.lazy(() => import('../layouts/AppLayout'))
const Login = React.lazy(() => import('../features/auth/Login'))
const ForgotPassword = React.lazy(() => import('../features/auth/ForgotPassword'))
const ChangePassword = React.lazy(() => import('../features/auth/ChangePassword'))

const App = () => {
  const { isColorModeSet, setColorMode } = useColorModes('smartstock-theme')
  const storedTheme = useSelector((state) => state.theme)
  const currentUser = useSelector((state) => state.user)
  const hasToken = Boolean(localStorage.getItem('reign_admin_token') || localStorage.getItem('smartstock_access')) || Boolean(currentUser)

  useEffect(() => {
    const urlParams = new URLSearchParams(window.location.href.split('?')[1])
    const theme = urlParams.get('theme')?.match(/^[A-Za-z0-9\s]+/)?.[0]
    if (theme) setColorMode(theme)
    if (isColorModeSet()) return
    setColorMode(storedTheme)
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <HashRouter>
      <Suspense
        fallback={
          <div className="pt-5 text-center">
            <CSpinner color="primary" variant="grow" />
          </div>
        }
      >
        <Routes>
          <Route exact path="/authentication/login" element={<Login />} />
          <Route exact path="/authentication/forgot-password" element={<ForgotPassword />} />
          <Route exact path="/authentication/change-password" element={<ChangePassword />} />
          <Route
            path="*"
            element={
              hasToken ? (
                <AppLayout />
              ) : (
                <Navigate to="/authentication/login" replace />
              )
            }
          />
        </Routes>
      </Suspense>
    </HashRouter>
  )
}

export default App
