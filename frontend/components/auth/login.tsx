"use client"

import type React from "react"
import { useState } from "react"
import { useRouter } from "next/navigation"
import { FormInput } from "./form-input"

interface LoginFormState {
  email: string
  password: string
  isAdmin: boolean
  adminCode: string
  userRole?: "owner" | "renter"
}

interface ValidationErrors {
  email?: string
  password?: string
  adminCode?: string
  submit?: string
}

interface LoginProps {
  onSuccess?: (data: LoginFormState) => void
  onCreateAccountClick?: () => void
  onForgotPasswordClick: () => void
}

export const Login: React.FC<LoginProps> = ({ onSuccess, onCreateAccountClick }) => {
  const router = useRouter()
  const [formData, setFormData] = useState<LoginFormState>({
    email: "",
    password: "",
    isAdmin: false,
    adminCode: "",
  })
  const [errors, setErrors] = useState<ValidationErrors>({})
  const [isLoading, setIsLoading] = useState(false)
  const [successMessage, setSuccessMessage] = useState("")

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, type, value, checked } = e.target
    setFormData((prev) => ({
      ...prev,
      [name]: type === "checkbox" ? checked : value,
    }))
    // Clear error for this field when user starts typing
    if (errors[name as keyof ValidationErrors]) {
      setErrors((prev) => ({ ...prev, [name]: undefined }))
    }
    // Clear submit error when user changes any field
    if (errors.submit) {
      setErrors((prev) => ({ ...prev, submit: undefined }))
    }
    // Clear success message when user changes any field
    if (successMessage) {
      setSuccessMessage("")
    }
  }

  const validateForm = (): boolean => {
    const newErrors: ValidationErrors = {}

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    if (!formData.email.trim()) {
      newErrors.email = "Email is required"
    } else if (!emailRegex.test(formData.email)) {
      newErrors.email = "Invalid email format"
    }

    if (!formData.password) {
      newErrors.password = "Password is required"
    }

    if (formData.isAdmin && !formData.adminCode.trim()) {
      newErrors.adminCode = "Admin verification code is required"
    }

    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()

    if (!validateForm()) {
      return
    }

    setIsLoading(true)
    setSuccessMessage("")
    setErrors({})

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: formData.email,
          password: formData.password,
        }),
      })

      const data = await response.json()

      if (!response.ok) {
        throw new Error(data.message || 'Login failed')
      }

      console.log('Login successful:', data)

      // Store auth data (consider using cookies or session storage for better security)
      if (data.user) {
        localStorage.setItem('userId', String(data.user.id))
        localStorage.setItem('userRole', data.user.role) // Guardar o role original da BD
        localStorage.setItem('userName', data.user.fullName)
        localStorage.setItem('userEmail', data.user.email)
      }

      // Map role for navigation only
      const userRole = data.user.role === "ADMIN" ? "owner" : (data.user.role === "RENTER" ? "renter" : "owner")
      
      const updatedFormData = { 
        ...formData, 
        userRole: userRole as "owner" | "renter" 
      }

      setSuccessMessage(`Login successful! Welcome ${data.user.fullName}...`)
      onSuccess?.(updatedFormData)

      // Redirecionamento baseado no Role
      setTimeout(() => {
        if (data.user.role === "ADMIN") {
            window.location.href = "/admin"
        } else if (data.user.role === "RENTER") {
            window.location.href = "/rentals"
        } else {
            window.location.href = "/dashboard"
        }
      }, 1500)

    } catch (error) {
      console.error("Login Error:", error)
      setErrors({
        submit: error instanceof Error ? error.message : "Login failed. Please check your credentials and try again.",
      })
    } finally {
      setIsLoading(false)
    }
  }

  const isFormValid =
    formData.email.trim() !== "" && 
    formData.password !== "" && 
    (!formData.isAdmin || formData.adminCode.trim() !== "") &&
    !errors.email &&
    !errors.password &&
    !errors.adminCode

  return (
    <div className="w-full max-w-md mx-auto">
      <div className="bg-card border border-border rounded-lg p-8 shadow-lg hover:shadow-xl transition-shadow">
        <h1 className="text-3xl font-bold text-foreground mb-2">Sign In</h1>
        <p className="text-muted-foreground text-sm mb-6">Access your scout equipment rental account</p>

        {successMessage && (
          <div
            className="mb-4 p-3 rounded-lg bg-green-100 text-green-700 border border-green-200 text-sm font-medium"
            role="status"
          >
            ✓ {successMessage}
          </div>
        )}

        {errors.submit && (
          <div
            className="mb-4 p-3 rounded-lg bg-destructive/10 text-destructive border border-destructive/20 text-sm"
            role="alert"
          >
            ✕ {errors.submit}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-5" noValidate>
          <FormInput
            label="Email Address"
            type="email"
            name="email"
            value={formData.email}
            onChange={handleInputChange}
            error={errors.email}
            placeholder="you@example.com"
            required
            disabled={isLoading}
          />

          <FormInput
            label="Password"
            type="password"
            name="password"
            value={formData.password}
            onChange={handleInputChange}
            error={errors.password}
            placeholder="••••••••"
            required
            disabled={isLoading}
          />

          

          {formData.isAdmin && (
            <div className="p-4 rounded-lg bg-accent/10 border border-accent/30">
              <FormInput
                label="Admin Verification Code"
                type="text"
                name="adminCode"
                value={formData.adminCode}
                onChange={handleInputChange}
                error={errors.adminCode}
                placeholder="Enter your admin code"
                required
                disabled={isLoading}
              />
              <p className="text-xs text-muted-foreground mt-2">
                Admin access requires a valid verification code. Contact your system administrator if you don&apos;t
                have one.
              </p>
            </div>
          )}

          <button
            type="submit"
            disabled={isLoading || !isFormValid}
            className="w-full py-3 px-4 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90 hover:shadow-lg transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:shadow-none flex items-center justify-center gap-2"
          >
            {isLoading && (
              <span className="inline-block w-4 h-4 border-2 border-primary-foreground border-t-transparent rounded-full animate-spin" />
            )}
            {isLoading ? "Signing in..." : "Sign In"}
          </button>
        </form>

        <div className="mt-6 flex items-center gap-2 justify-center flex-wrap">
          <button className="text-sm text-primary hover:text-accent hover:underline transition-colors">
            Forgot password?
          </button>
          <span className="text-muted-foreground">•</span>
          <button
            type="button"
            onClick={onCreateAccountClick}
            className="text-sm text-primary hover:text-accent hover:underline transition-colors"
          >
            Create account
          </button>
        </div>
      </div>
    </div>
  )
}