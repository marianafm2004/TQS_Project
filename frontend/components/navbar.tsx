"use client"

import { useState, useEffect } from "react"
import Image from "next/image"
import { LogOut, User, Loader2 } from "lucide-react"
import { useRouter } from "next/navigation"

interface NavbarProps {
  onNavigate?: (section: string) => void
  currentUser?: {
    name: string
    email: string
    avatar?: string
  }
  isAdmin?: boolean
}

// Interface para os dados que vêm da API
interface UserProfileDto {
  id: number
  fullName: string
  email: string
  photo?: string
  role?: string
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export function Navbar({ onNavigate, currentUser: initialUser, isAdmin = false }: NavbarProps) {
  const router = useRouter()
  const [isDropdownOpen, setIsDropdownOpen] = useState(false)
  
  // Estado local para o utilizador (começa com o das props ou null)
  const [user, setUser] = useState<UserProfileDto | null>(
    initialUser ? { 
        id: 0, 
        fullName: initialUser.name, 
        email: initialUser.email, 
        photo: initialUser.avatar 
    } : null
  )
  const [isLoading, setIsLoading] = useState(!initialUser)

  // Função auxiliar para imagem
  const getImageUrl = (imagePath: string | undefined) => {
    if (!imagePath) return null // Retorna null para mostrar o ícone de User
    if (imagePath.startsWith("http")) return imagePath
    return imagePath
  }

  // --- 1. FETCH DADOS DO UTILIZADOR (API) ---
  useEffect(() => {
    const fetchUserProfile = async () => {
      // Se já recebemos o user via props, não precisamos de fazer fetch
      if (initialUser) {
        setIsLoading(false)
        return
      }

      const storedUserId = localStorage.getItem("userId")
      
      if (!storedUserId) {
        // Se não há ID, o utilizador não está logado
        setIsLoading(false)
        return
      }

      try {
        const res = await fetch(`${API_BASE_URL}/users/me`, {
            headers: {
                'X-User-Id': storedUserId
            }
        })

        if (res.ok) {
          const data = await res.json()
          setUser(data)
        } else {
            // Se o token/ID for inválido, fazemos logout forçado?
            // Por enquanto apenas não mostramos dados
            console.error("Failed to fetch user profile")
        }
      } catch (error) {
        console.error("Error connecting to API", error)
      } finally {
        setIsLoading(false)
      }
    }

    fetchUserProfile()
  }, [initialUser])

  // --- 2. LOGOUT LOGIC ---
  const handleLogout = () => {
    // 1. Limpar dados da sessão local
    localStorage.removeItem("userId")
    localStorage.removeItem("userRole")
    
    // 2. Fechar dropdown
    setIsDropdownOpen(false)
    
    // 3. Redirecionar para login
    router.push("/") // Ou "/" dependendo da tua rota
    router.refresh()
  }

  // --- 3. NAVIGATE LOGIC (Corrigida) ---
  const handleNavigation = (path: string) => {
    setIsDropdownOpen(false)
    
    // SE onNavigate EXISTE (i.e., estamos no RentalsPage), usamos navegação de estado interno
    if (onNavigate) {
        onNavigate(path)
        return
    }

    // CASO CONTRÁRIO (se o Navbar é usado num contexto onde onNavigate não foi passado), 
    // usamos o Next.js Router para garantir o funcionamento.
    switch (path) {
        case "home": router.push("/rentals"); break;
        // Estas rotas (profile, wishlist, reviews) devem ser geridas internamente pelo onNavigate
        case "profile": router.push("/rentals/profile"); break; 
        case "wishlist": router.push("/rentals/wishlist"); break;
        case "reviews": router.push("/rentals/reviews"); break;
        default: break;
    }
  }

  return (
    <nav className="bg-primary text-primary-foreground shadow-lg fixed top-0 left-0 right-0 z-50 h-16">
      <div className="container mx-auto px-4 h-full flex items-center justify-between">
        
        {/* LOGO */}
        <div className="flex items-center gap-2 cursor-pointer" onClick={() => handleNavigation("home")}>
          <Image src="/logobranco.png" alt="Scout&Scouts Logo" width={60} height={60} className="object-contain" />
          <span className="font-bold text-lg hidden sm:inline">Scout&Scouts</span>
        </div>

        {/* USER PROFILE */}
        <div className="relative">
          <button
            onClick={() => setIsDropdownOpen(!isDropdownOpen)}
            className="flex items-center gap-2 px-3 py-2 rounded-lg hover:bg-primary-foreground/20 transition-colors"
          >
            <div className="w-9 h-9 rounded-full bg-primary-foreground/30 flex items-center justify-center overflow-hidden border border-primary-foreground/20">
              {isLoading ? (
                 <Loader2 className="animate-spin w-4 h-4" />
              ) : user?.photo ? (
                <Image
                  src={getImageUrl(user.photo) || "/placeholder.svg"}
                  alt={user.fullName}
                  width={36}
                  height={36}
                  className="object-cover w-full h-full"
                />
              ) : (
                <User size={20} />
              )}
            </div>
            
            {!isLoading && user && (
                <span className="hidden sm:inline text-sm font-medium max-w-[100px] truncate">
                    {user.fullName.split(' ')[0]} {/* Mostra apenas o primeiro nome para poupar espaço */}
                </span>
            )}
          </button>

          {/* DROPDOWN MENU */}
          {isDropdownOpen && (
            <div className="absolute right-0 mt-2 w-56 bg-card text-card-foreground rounded-lg shadow-xl border border-border overflow-hidden z-50 animate-in fade-in zoom-in-95 duration-200">
              
              {/* Header do Dropdown */}
              <div className="px-4 py-3 border-b border-border bg-muted/30">
                <p className="font-semibold text-sm truncate">{user?.fullName || "Guest"}</p>
                <p className="text-xs text-muted-foreground truncate">{user?.email || "Please log in"}</p>
              </div>

              {!isAdmin && user && (
                <div className="py-1">
                  <button
                    onClick={() => handleNavigation("profile")}
                    className="w-full px-4 py-2.5 hover:bg-accent hover:text-accent-foreground transition-colors flex items-center gap-3 text-left text-sm"
                  >
                    <User size={16} />
                    My Profile
                  </button>

                  <button
                    onClick={() => handleNavigation("wishlist")}
                    className="w-full px-4 py-2.5 hover:bg-accent hover:text-accent-foreground transition-colors flex items-center gap-3 text-left text-sm"
                  >
                    <svg
                      xmlns="http://www.w3.org/2000/svg"
                      width="16"
                      height="16"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      strokeWidth="2"
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    >
                      <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z" />
                    </svg>
                    My Wishlist
                  </button>

                  <button
                    onClick={() => handleNavigation("reviews")}
                    className="w-full px-4 py-2.5 hover:bg-accent hover:text-accent-foreground transition-colors flex items-center gap-3 text-left text-sm"
                  >
                    <svg
                      xmlns="http://www.w3.org/2000/svg"
                      width="16"
                      height="16"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      strokeWidth="2"
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    >
                      <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8" />
                      <path d="M3 3v5h5" />
                      <path d="M12 7v5l4 2" />
                    </svg>
                    My Reviews
                  </button>
                </div>
              )}

              <div className="border-t border-border py-1">
                <button
                    onClick={handleLogout}
                    className="w-full px-4 py-2.5 hover:bg-destructive/10 text-destructive hover:text-destructive transition-colors flex items-center gap-3 text-left text-sm font-medium"
                >
                    <LogOut size={16} />
                    Log Out
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </nav>
  )
}

export default Navbar