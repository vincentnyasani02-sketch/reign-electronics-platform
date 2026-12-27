import { legacy_createStore as createStore } from 'redux'

const storedUser = (() => {
  try {
    return JSON.parse(localStorage.getItem('reign_admin_user') || localStorage.getItem('smartstock_user') || 'null')
  } catch {
    return null
  }
})()

const initialState = {
  sidebarShow: true,
  sidebarUnfoldable: false,
  theme: 'dark',
  user: storedUser,
}

const changeState = (state = initialState, { type, ...rest }) => {
  switch (type) {
    case 'set':
      return { ...state, ...rest }
    default:
      return state
  }
}

const store = createStore(changeState)
export default store
