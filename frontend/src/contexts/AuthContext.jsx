import React, { createContext, useContext, useState, useEffect, useCallback } from 'react'
import { authAPI } from '../services/api'
import toast from 'react-hot-toast'

const AuthContext = createContext(null)

export const useAuth = () => {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null)
  const [token, setToken] = useState(() => localStorage.getItem('token'))
  const [loading, setLoading] = useState(true)

  const logout = useCallback(async () => {
    try {
      await authAPI.logout()
    } catch {
      // ignore errors on logout
    } finally {
      setUser(null)
      setToken(null)
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }, [])

  const fetchProfile = useCallback(async () => {
    try {
      const response = await authAPI.getProfile()
      // The interceptor already returns response.data.data (the user object)
      const userData = response
      setUser(userData)
      localStorage.setItem('user', JSON.stringify(userData))
      return userData
    } catch (error) {
      if (error.response?.status === 401) {
        setUser(null)
        setToken(null)
        localStorage.removeItem('token')
        localStorage.removeItem('user')
      }
      return null
    }
  }, [])

  useEffect(() => {
    const initAuth = async () => {
      const savedToken = localStorage.getItem('token')
      const savedUser = localStorage.getItem('user')

      // 1. Immediately restore from localStorage to avoid UI flickers
      if (savedUser) {
        try {
          setUser(JSON.parse(savedUser))
        } catch (e) {
          localStorage.removeItem('user')
        }
      }

      if (savedToken) {
        try {
          setToken(savedToken)
          // 2. Verify session with server silently
          const response = await authAPI.getProfile()
          // The interceptor already returns response.data.data
          const userData = response
          setUser(userData)
          localStorage.setItem('user', JSON.stringify(userData))
        } catch (error) {
          if (error.response?.status === 401) {
            // Access token expired — try refresh via HttpOnly cookie
            try {
              const refreshRes = await authAPI.refreshToken()
              const newToken = refreshRes.data.accessToken
              localStorage.setItem('token', newToken)
              setToken(newToken)
              // Retry profile with new token
              const profileRes = await authAPI.getProfile()
              const userData = profileRes
              setUser(userData)
              localStorage.setItem('user', JSON.stringify(userData))
            } catch {
              // Refresh also failed — truly logged out
              setUser(null)
              setToken(null)
              localStorage.removeItem('token')
              localStorage.removeItem('user')
            }
          }
        }
      }
      setLoading(false)
    }
    initAuth()
  }, [])

  const login = async (credentials) => {
    try {
      const response = await authAPI.login(credentials)
      // response IS the AuthResponse object (interceptor returns response.data)
      const { accessToken: newToken, user: userData } = response
      setToken(newToken)
      setUser(userData)
      localStorage.setItem('token', newToken)
      localStorage.setItem('user', JSON.stringify(userData))
      toast.success(`Chào mừng ${userData.name}!`)
      return { success: true, user: userData }
    } catch (error) {
      const message = error.response?.data?.message || 'Đăng nhập thất bại'
      toast.error(message)
      return { success: false, error: message }
    }
  }

  const register = async (userData) => {
    try {
      const response = await authAPI.register(userData)
      // response IS the AuthResponse object
      const { accessToken: newToken, user: newUser } = response
      setToken(newToken)
      setUser(newUser)
      localStorage.setItem('token', newToken)
      localStorage.setItem('user', JSON.stringify(newUser))
      toast.success('Đăng ký thành công!')
      return { success: true, user: newUser }
    } catch (error) {
      if (error.response?.status === 422 && error.response.data.errors) {
        const validationErrors = error.response.data.errors
        validationErrors.forEach((err) => toast.error(err.message))
        return { success: false, errors: validationErrors }
      }
      const message = error.response?.data?.message || 'Đăng ký thất bại'
      toast.error(message)
      return { success: false, error: message }
    }
  }

  const updateUser = async (data) => {
    try {
      const response = await authAPI.updateProfile(data)
      const updatedUser = response
      setUser(updatedUser)
      localStorage.setItem('user', JSON.stringify(updatedUser))
      toast.success('Cập nhật thông tin thành công!')
      return { success: true, user: updatedUser }
    } catch (error) {
      const message = error.response?.data?.message || 'Cập nhật thất bại'
      toast.error(message)
      return { success: false, error: message }
    }
  }

  const isAdmin = user?.role === 'ADMIN'
  const isAuthenticated = !!token && !!user

  const value = {
    user,
    token,
    loading,
    login,
    logout,
    register,
    updateUser,
    fetchProfile,
    isAdmin,
    isAuthenticated
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
