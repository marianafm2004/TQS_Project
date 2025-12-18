"use client"

import type React from "react"
import { useState } from "react"
import { FormInput } from "./form-input"
import { RoleSelector } from "./role-selector"
import { useRouter } from "next/navigation"

interface RegistrationFormState {
  fullName: string
  email: string
  password: string
  confirmPassword: string
  role: "owner" | "renter" | null
}

interface ValidationErrors {
  fullName?: string
  email?: string
  password?: string
  confirmPassword?: string
  role?: string
  submit?: string
}

interface RegistrationProps {
  onSuccess?: (data: RegistrationFormState) => void
  onSignInClick?: () => void
}

// Validation helper function for password strength
const validatePassword = (password: string): string | null => {
  if (password.length < 8) {
    return "Password must be at least 8 characters long"
  }
  if (!/[A-Z]/.test(password)) {
    return "Password must contain at least one uppercase letter"
  }
  if (!/[0-9]/.test(password)) {
    return "Password must contain at least one number"
  }
  return null
}

// Registration component for new users
export const Registration: React.FC<RegistrationProps> = ({ onSuccess, onSignInClick }) => {
  const router = useRouter() 
  const [formData, setFormData] = useState<RegistrationFormState>({
    fullName: "",
    email: "",
    password: "",
    confirmPassword: "",
    role: null,
  })
  const [errors, setErrors] = useState<ValidationErrors>({})
  const [isLoading, setIsLoading] = useState(false)
  const [successMessage, setSuccessMessage] = useState("")

  // Update form field with real-time validation
  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target
    setFormData((prev) => ({ ...prev, [name]: value }))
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

  // Update selected role
  const handleRoleChange = (role: "owner" | "renter") => {
    setFormData((prev) => ({ ...prev, role }))
    if (errors.role) {
      setErrors((prev) => ({ ...prev, role: undefined }))
    }
    // Clear submit error when user changes role
    if (errors.submit) {
      setErrors((prev) => ({ ...prev, submit: undefined }))
    }
    // Clear success message when user changes role
    if (successMessage) {
      setSuccessMessage("")
    }
  }

  // Validate form and return errors object
  const validateForm = (): boolean => {
    const newErrors: ValidationErrors = {}

    // Validate full name
    if (!formData.fullName.trim()) {
      newErrors.fullName = "Full name is required"
    } else if (formData.fullName.trim().length < 2) {
      newErrors.fullName = "Full name must be at least 2 characters"
    }

    // Validate email
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    if (!formData.email.trim()) {
      newErrors.email = "Email is required"
    } else if (!emailRegex.test(formData.email)) {
      newErrors.email = "Invalid email format"
    }

    // Validate password
    if (!formData.password) {
      newErrors.password = "Password is required"
    } else {
      const passwordError = validatePassword(formData.password)
      if (passwordError) {
        newErrors.password = passwordError
      }
    }

    // Validate confirm password
    if (!formData.confirmPassword) {
      newErrors.confirmPassword = "Please confirm your password"
    } else if (formData.password !== formData.confirmPassword) {
      newErrors.confirmPassword = "Passwords do not match"
    }

    // Validate role selection
    if (!formData.role) {
      newErrors.role = "Please select a role"
    }

    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  // Handle form submission
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()

    if (!validateForm()) {
      return
    }

    setIsLoading(true)
    setSuccessMessage("")
    setErrors({})

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: formData.email,
          password: formData.password,
          fullName: formData.fullName,
          role: formData.role?.toUpperCase() 
        }),
      })

      const result = await response.json()

      if (!response.ok) {
        throw new Error(result.message || 'Registration failed')
      }

      console.log('Registration successful:', result)
      
      // --- FIX: AUTO-LOGIN (Guardar dados no LocalStorage) ---
      if (result.user) {
        localStorage.setItem('userId', String(result.user.id))
        localStorage.setItem('userRole', result.user.role)
        localStorage.setItem('userName', result.user.fullName)
        localStorage.setItem('userEmail', result.user.email)
      }
      // -------------------------------------------------------

      setSuccessMessage("Account created successfully! Redirecting...")
      
      onSuccess?.(formData)

      setTimeout(() => {
        if (formData.role === 'renter') {
          router.push('/rentals')
        } else {
          router.push('/dashboard')
        }
      }, 1500)

    } catch (error) {
      console.error('Registration error:', error)
      setErrors({
        submit: error instanceof Error ? error.message : "Registration failed. Please try again.",
      })
    } finally {
      setIsLoading(false)
    }
  }

  // Check if form is valid for submit button state
  const isFormValid =
    formData.fullName.trim() !== "" &&
    formData.email.trim() !== "" &&
    formData.password !== "" &&
    formData.confirmPassword !== "" &&
    formData.role !== null &&
    !errors.fullName &&
    !errors.email &&
    !errors.password &&
    !errors.confirmPassword &&
    !errors.role

  return (
    <div className="w-full max-w-md mx-auto">
      <div className="bg-card border border-border rounded-lg p-8 shadow-lg hover:shadow-xl transition-shadow">
        <h1 className="text-3xl font-bold text-foreground mb-2">Create Account</h1>
        <p className="text-muted-foreground text-sm mb-6">Join our scout equipment rental community</p>

        {successMessage && (
          <div
            className="mb-4 p-3 rounded-lg bg-accent/20 text-accent border border-accent/30 text-sm font-medium"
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
            label="Full Name"
            type="text"
            name="fullName"
            value={formData.fullName}
            onChange={handleInputChange}
            error={errors.fullName}
            placeholder="John Doe"
            required
            disabled={isLoading}
          />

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

          <RoleSelector selectedRole={formData.role} onRoleChange={handleRoleChange} disabled={isLoading} />
          {errors.role && (
            <span className="text-xs text-destructive" role="alert">
              {errors.role}
            </span>
          )}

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

          <FormInput
            label="Confirm Password"
            type="password"
            name="confirmPassword"
            value={formData.confirmPassword}
            onChange={handleInputChange}
            error={errors.confirmPassword}
            placeholder="••••••••"
            required
            disabled={isLoading}
          />

          <button
            type="submit"
            disabled={isLoading || !isFormValid}
            className="w-full py-3 px-4 rounded-lg bg-primary text-primary-foreground font-medium hover:opacity-90 hover:shadow-lg transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:shadow-none flex items-center justify-center gap-2"
          >
            {isLoading && (
              <span className="inline-block w-4 h-4 border-2 border-primary-foreground border-t-transparent rounded-full animate-spin" />
            )}
            {isLoading ? "Creating Account..." : "Create Account"}
          </button>
        </form>

        <p className="text-center text-sm text-muted-foreground mt-6">
          Already have an account?{" "}
          <button
            type="button"
            onClick={onSignInClick}
            className="text-primary hover:underline font-medium hover:text-accent transition-colors"
          >
            Sign In
          </button>
        </p>
      </div>
    </div>
  )
}
