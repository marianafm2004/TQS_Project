"use client"

import type React from "react"

interface RoleSelectorProps {
  selectedRole: "owner" | "renter" | null
  onRoleChange: (role: "owner" | "renter") => void
  disabled?: boolean
}

// Role selection component for registration with visual feedback
export const RoleSelector: React.FC<RoleSelectorProps> = ({ selectedRole, onRoleChange, disabled = false }) => {
  const roles = [
    {
      id: "owner",
      label: "Owner",
      description: "List and manage scout equipment for rent",
    },
    {
      id: "renter",
      label: "Renter",
      description: "Browse and book scout equipment",
    },
  ] as const

  return (
    <div className="flex flex-col gap-3">
      <label className="text-sm font-medium text-foreground">
        Select Your Role <span className="text-destructive">*</span>
      </label>
      <div className="grid grid-cols-2 gap-3">
        {roles.map(({ id, label, description }) => (
          <button
            key={id}
            type="button"
            onClick={() => onRoleChange(id)}
            disabled={disabled}
            aria-pressed={selectedRole === id}
            className={`p-4 rounded-lg border-2 transition-all text-left disabled:opacity-50 disabled:cursor-not-allowed ${
              selectedRole === id
                ? "border-primary bg-primary/15 shadow-md shadow-primary/20"
                : "border-input hover:border-primary/50 hover:bg-secondary"
            }`}
          >
            <div className="font-medium text-foreground">{label}</div>
            <div className="text-xs text-muted-foreground mt-1">{description}</div>
          </button>
        ))}
      </div>
    </div>
  )
}
