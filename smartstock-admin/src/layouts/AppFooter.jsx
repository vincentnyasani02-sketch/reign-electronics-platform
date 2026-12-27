import { CFooter } from '@coreui/react'

const AppFooter = () => {
  return (
    <CFooter className="px-4 d-flex justify-content-between small text-body-secondary">
      <span>Reign Electronics &amp; Mali Mali — SmartStock Admin</span>
      <a href="/" target="_blank" rel="noopener noreferrer" className="text-decoration-none">
        Open Storefront ↗
      </a>
    </CFooter>
  )
}

export default AppFooter
