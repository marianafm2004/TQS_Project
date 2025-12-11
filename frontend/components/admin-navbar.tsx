"use client"

import { useState } from "react"
import { useRouter } from "next/navigation"
import Image from "next/image"
import { LogOut, User } from "lucide-react"

interface AdminNavbarProps {
  currentUser?: {
    name: string
    email: string
    avatar?: string
  }
  onNavigate?: (section: string) => void
}

export function AdminNavbar({ currentUser }: AdminNavbarProps) {
  const [isDropdownOpen, setIsDropdownOpen] = useState(false)
  const router = useRouter()

  const handleLogout = () => {
    localStorage.removeItem('userId')
    localStorage.removeItem('userRole')
    localStorage.removeItem('userName')
    localStorage.removeItem('userEmail')
    setIsDropdownOpen(false)
    router.push('/')
    router.refresh()
  }

  return (
    <nav className="bg-primary text-primary-foreground shadow-lg sticky top-0 z-50">
      <div className="container mx-auto px-4 py-3 flex items-center justify-between">
        {/* LOGO */}
        <div className="flex items-center gap-3 cursor-pointer" onClick={() => router.push('/admin')}>
          <div className="w-55 h-10  rounded-lg flex items-center justify-center ">
            <span className="text-xl font-black ">Scout&Scouts Admin</span>
          </div>
        </div>

        {/* USER MENU */}
        <div className="relative">
          <button
            onClick={() => setIsDropdownOpen(!isDropdownOpen)}
            className="flex items-center gap-3 px-3 py-1.5 rounded-lg hover:bg-primary-foreground/10 transition-colors border border-transparent hover:border-primary-foreground/20"
          >
            <div className="w-8 h-8 rounded-full bg-white/20 flex items-center justify-center overflow-hidden">
              {currentUser?.avatar ? (
                <Image src={currentUser.avatar} alt="User" width={32} height={32} className="object-cover" />
              ) : (
                <User size={18} />
              )}
            </div>
            <div className="hidden sm:block text-left">
              <p className="text-sm font-semibold leading-tight">{currentUser?.name || "Administrator"}</p>
              <p className="text-[10px] opacity-80 ">ADMIN ACCESS</p>
            </div>
          </button>

          {isDropdownOpen && (
            <>
              <div className="fixed inset-0 z-40" onClick={() => setIsDropdownOpen(false)} />
              <div className="absolute right-0 mt-2 w-56 bg-card text-foreground rounded-lg shadow-xl border border-border overflow-hidden z-50 animate-in fade-in zoom-in-95 duration-100">
                <div className="px-4 py-3 border-b border-border bg-muted/50">
                  <p className="font-medium text-sm text-foreground">Signed in as</p>
                  <p className="text-xs text-muted-foreground truncate  mt-1">{currentUser?.email}</p>
                </div>
                <button
                  onClick={handleLogout}
                  className="w-full px-4 py-3 hover:bg-destructive/10 text-destructive transition-colors flex items-center gap-2 text-sm font-medium"
                >
                  <LogOut size={16} /> Sign out
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </nav>
  )
}

export default AdminNavbar