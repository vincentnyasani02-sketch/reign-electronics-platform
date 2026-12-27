import { useEffect } from 'react'
import { useDispatch } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { clearAuthStorage } from '../../services/api'

const Logout = () => {
  const dispatch = useDispatch()
  const navigate = useNavigate()

  useEffect(() => {
    clearAuthStorage()
    dispatch({ type: 'set', user: null })
    navigate('/authentication/login', { replace: true })
  }, [dispatch, navigate])

  return null
}

export default Logout
