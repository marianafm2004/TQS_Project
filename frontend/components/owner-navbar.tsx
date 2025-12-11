"use client"

import { useState } from "react"
import { useRouter, usePathname } from "next/navigation" // Adicionado usePathname
import Image from "next/image"
import { LogOut, User, MessageSquare, BarChart3, Box, History } from "lucide-react"

// ... (Interface OwnerNavbarProps) ...

export default function OwnerNavbar({ onNavigate, currentUser, currentSection }: OwnerNavbarProps) {
  const [isDropdownOpen, setIsDropdownOpen] = useState(false)
  const router = useRouter()
  const pathname = usePathname() // Usar usePathname para verificar a rota atual

  const handleLogout = () => {
    localStorage.removeItem('userId')
    localStorage.removeItem('userRole')
    localStorage.removeItem('userName')
    localStorage.removeItem('userEmail')
    setIsDropdownOpen(false)
    router.push('/')
    router.refresh()
  }

  // NOVO manipulador: Envia a navegação através do query param se for necessário redirecionar.
  const handleDashboardNavigation = (section: 'home' | 'rentals' | 'analytics') => {
    const targetPath = '/dashboard';
    const viewParam = section === 'home' ? '' : `?view=${section}`;

    // Se estivermos em /dashboard/messages ou noutra rota, forçamos o redirecionamento
    if (pathname !== targetPath) {
        // Redireciona usando o query param
        router.push(`${targetPath}${viewParam}`);
    } 
    
    // De qualquer forma, chamamos a função do componente pai para atualizar a view
    // (Isto só terá efeito se já estivermos na rota /dashboard)
    onNavigate(section);
  }

  // Helper para normalizar o currentSection
  const isActive = (section: string) => {
      // 'home' e 'inventory' são equivalentes
      if (section === 'home' && (currentSection === 'inventory' || currentSection === 'home')) return true;
      return currentSection === section;
  }

  return (
    <>
      {/* Top Navbar - Logo and Profile Only */}
      <nav className="bg-primary text-primary-foreground shadow-lg fixed top-0 left-0 right-0 z-40">
        <div className="container mx-auto px-4 py-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 cursor-pointer" onClick={() => handleDashboardNavigation("home")}>
              <Image src="/logobranco.png" alt="Scout&Scouts Logo" width={40} height={40} className="object-contain" />
              <span className="font-bold text-lg">Scout&Scouts</span>
            </div>

            <div className="relative">
              <button
                onClick={() => setIsDropdownOpen(!isDropdownOpen)}
                className="flex items-center gap-2 px-4 py-2 rounded-lg hover:bg-primary-foreground/20 transition-colors"
              >
                <div className="w-8 h-8 rounded-full bg-primary-foreground/30 flex items-center justify-center">
                  {currentUser?.avatar ? (
                    <Image
                      src={currentUser.avatar || "/placeholder.svg"}
                      alt={currentUser.name}
                      width={32}
                      height={32}
                      className="rounded-full"
                    />
                  ) : (
                    <User size={20} />
                  )}
                </div>
                <span className="hidden sm:inline text-sm font-medium">{currentUser?.name || "Profile"}</span>
              </button>

              {isDropdownOpen && (
                <div className="absolute right-0 mt-2 w-48 bg-white text-foreground rounded-lg shadow-xl border border-border overflow-hidden z-50">
                  <div className="px-4 py-3 border-b border-border bg-card">
                    <p className="font-semibold text-sm">{currentUser?.name || "User"}</p>
                    <p className="text-xs text-muted-foreground">{currentUser?.email || "user@example.com"}</p>
                  </div>

                  <button
                    onClick={() => {
                      onNavigate("profile")
                      setIsDropdownOpen(false)
                    }}
                    className="w-full px-4 py-3 hover:bg-accent/10 transition-colors flex items-center gap-2 text-left text-sm font-medium"
                  >
                    <User size={18} />
                    My Profile
                  </button>

                  <button
                    onClick={handleLogout}
                    className="w-full px-4 py-3 hover:bg-red-50 transition-colors flex items-center gap-2 text-left text-sm font-medium text-red-600 border-t border-border"
                  >
                    <LogOut size={18} />
                    Log Out
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      </nav>

      {/* Bottom Navbar - Navigation Actions */}
      <nav className="fixed bottom-0 left-0 right-0 bg-primary text-primary-foreground shadow-lg border-t border-primary-foreground/20 z-40">
        <div className="container mx-auto px-4 py-3">
          <div className="flex items-center justify-between md:justify-center md:gap-12">
            
            {/* Inventory */}
            <button
              onClick={() => handleDashboardNavigation("home")}
              className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
                isActive("home") ? "bg-primary-foreground/30 text-white" : "hover:bg-primary-foreground/20 text-primary-foreground/80"
              }`}
              title="Inventory"
            >
              <Box size={24} />
              <span className="text-xs font-medium">Inventory</span>
            </button>

            {/* NEW: Rentals (History/Actions) */}
            <button
              onClick={() => handleDashboardNavigation("rentals")}
              className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
                isActive("rentals") ? "bg-primary-foreground/30 text-white" : "hover:bg-primary-foreground/20 text-primary-foreground/80"
              }`}
              title="Rentals Management"
            >
              <History size={24} />
              <span className="text-xs font-medium">Rentals</span>
            </button>

            {/* Analytics */}
            <button
              onClick={() => handleDashboardNavigation("analytics")}
              className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
                isActive("analytics") ? "bg-primary-foreground/30 text-white" : "hover:bg-primary-foreground/20 text-primary-foreground/80"
              }`}
              title="Analytics"
            >
              <BarChart3 size={24} />
              <span className="text-xs font-medium">Analytics</span>
            </button>
            
            {/* Messages */}
            <button
              onClick={() => onNavigate("messages")} 
              className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
                isActive("messages") ? "bg-primary-foreground/30 text-white" : "hover:bg-primary-foreground/20 text-primary-foreground/80"
              }`}
              title="Messages"
            >
              <MessageSquare size={24} />
              <span className="text-xs font-medium">Messages</span>
            </button>

          </div>
        </div>
      </nav>
    </>
  )
}