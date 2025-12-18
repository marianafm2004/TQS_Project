"use client"

import { useState, useEffect } from "react"
import { useRouter, useSearchParams } from "next/navigation"
import Navbar from "@/components/navbar"
import RenterBottomNavbar from "@/components/renter-bottom-navbar"
import MessagingSystem from "@/components/messaging-system"
import ProfileView from "@/components/profile-view"
import WishlistView from "@/components/wishlist-view"
import RentalHistory from "@/components/rental-history"
import { Loader2, X } from "lucide-react"

// --- INTERFACES ---
interface WishlistItemDto {
    id: string
    name: string
    category: string
    price: number
    image: string
    location: string
    owner: string
    rating: number
    reviews: number
    availability: "available" | "unavailable"
    isFavorite?: boolean
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function RenterMessagesPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  
  // --- ESTADOS DE UTILIZADOR ---
  const [currentUser, setCurrentUser] = useState<any>(null)
  const [isLoadingUser, setIsLoadingUser] = useState(true)

  // --- ESTADOS DOS MODAIS (URL Sync) ---
  const viewParam = searchParams.get("view") as "messages" | "profile" | "wishlist" | "reviews" | null
  const [activeView, setActiveView] = useState<"messages" | "profile" | "wishlist" | "reviews">(
    viewParam === "messages" || !viewParam ? "messages" : (viewParam as any)
  )

  // Estado para dados da Wishlist (carregado apenas se necessário)
  const [wishlistItems, setWishlistItems] = useState<WishlistItemDto[]>([])

  // 1. CAPTURAR PARÂMETROS DE MENSAGEM
  const conversationId = searchParams.get("conversationId")
  const ownerId = searchParams.get("ownerId")
  const ownerName = searchParams.get("ownerName")
  const itemId = searchParams.get("itemId")
  const itemName = searchParams.get("itemName")

  // --- EFEITO: SYNC VIEW COM URL ---
  useEffect(() => {
    const view = searchParams.get("view")
    if (view) setActiveView(view as any)
    else setActiveView("messages")
  }, [searchParams])

  // --- EFEITO: CARREGAR USUÁRIO ---
  useEffect(() => {
    const userId = localStorage.getItem('userId')
    const userName = localStorage.getItem('userName')
    
    if (userId) {
        setCurrentUser({ id: userId, name: userName || 'Renter', email: '' })
    } else {
        router.push('/login')
        return;
    }
    setIsLoadingUser(false);
  }, [router])

  // --- EFEITO: FETCH WISHLIST DATA (Lazy Load) ---
  useEffect(() => {
    if (activeView === 'wishlist' && currentUser?.id) {
        const fetchWishlistData = async () => {
            try {
                // 1. Obter IDs da Wishlist
                const wishRes = await fetch(`${API_BASE_URL}/wishlist/${currentUser.id}`, {
                    headers: { 'X-User-Id': String(currentUser.id) }
                })
                if (!wishRes.ok) return;
                
                const wishData = await wishRes.json()
                const ids: string[] = wishData.itemIds || wishData

                // 2. Obter Detalhes (usando search endpoint para simplificar)
                if (ids.length > 0) {
                     const itemsRes = await fetch(`${API_BASE_URL}/search/items`)
                     if (itemsRes.ok) {
                         const data = await itemsRes.json()
                         const allItems = data.items || data
                         const filtered = allItems.filter((i: any) => ids.includes(String(i.id)))
                         
                         const mapped: WishlistItemDto[] = filtered.map((dto: any) => ({
                            id: dto.id.toString(),
                            name: dto.name,
                            category: dto.categoryName || "General",
                            price: dto.pricePerDay || 0,
                            image: dto.mainImageUrl || "/placeholder.svg",
                            location: dto.location || "",
                            owner: dto.ownerName || "",
                            rating: dto.avgRating || 0,
                            reviews: dto.ratingCount || 0,
                            availability: dto.isAvailable ? "available" : "unavailable",
                            isFavorite: true
                         }))
                         setWishlistItems(mapped)
                     }
                } else {
                    setWishlistItems([])
                }
            } catch (error) {
                console.error("Error loading wishlist details:", error)
            }
        }
        fetchWishlistData()
    }
  }, [activeView, currentUser])

  // --- FUNÇÃO PARA MANTER OS PARÂMETROS ATUAIS AO NAVEGAR ---
  const navigateWithParams = (newPath: string, newParams: Record<string, string> = {}) => {
     const current = new URLSearchParams(Array.from(searchParams.entries()));
     
     // Remove view antiga se existir para substituir ou limpar
     current.delete("view");

     // Adiciona novos params (ex: view=profile)
     Object.entries(newParams).forEach(([key, value]) => {
         current.set(key, value);
     });

     // Se o path for diferente do atual, usamos o path novo, senão mantemos relativo
     // Aqui simplificamos: se for navegação interna (modais), mantemos path atual + params
     // Se for externa, router.push normal.
     
     if (newPath === window.location.pathname) {
         router.push(`${newPath}?${current.toString()}`);
     } else {
         // Se mudarmos de página, geralmente limpamos os params de mensagem, 
         // a menos que seja intencional manter.
         // Para os modais "Profile", "Wishlist", queremos manter o contexto da mensagem?
         // O user pediu "faz o mesmo", nos outros ficheiros substituímos tudo.
         // Mas em mensagens, perder a conversa ao abrir o perfil é chato.
         // Vou optar pela estratégia segura dos outros ficheiros: URL limpo + view.
         router.push(`${newPath}`); 
     }
  }

  // --- NAVEGAÇÃO ---
  const handleNavigate = (section: string) => {
    // Nota: Para ser consistente com os outros ficheiros ("fazer o mesmo"),
    // vamos usar a substituição direta do URL para os modais.
    // Isso pode fechar a conversa atual visualmente se ela depender estritamente do URL,
    // mas garante que o comportamento de fechar o modal (router.back ou push base) funciona igual.
    
    switch (section) {
        case "home": 
            router.push("/rentals")
            break;
        case "profile": 
            // Abre o modal NA página de mensagens
            router.push("/rentals/messages?view=profile") 
            break;
        case "wishlist": 
            router.push("/rentals/messages?view=wishlist") 
            break; 
        case "reviews": 
            router.push("/rentals/messages?view=reviews") 
            break; 
        case "bookings": 
            router.push("/rentals/my-rentals"); 
            break;
        default: break;
    }
  }

  // Fecha o modal e volta para a vista base de mensagens
  // Tenta preservar IDs se possível, mas o padrão "fazer o mesmo" simplifica para base url
  const closeOverlay = () => {
      // Se quisermos ser simpáticos e tentar voltar à conversa:
      const params = new URLSearchParams(Array.from(searchParams.entries()));
      params.delete("view");
      router.push(`/rentals/messages?${params.toString()}`);
  }

  // --- RENDER ---
  if (isLoadingUser || !currentUser) {
      return (
          <div className="flex flex-col h-screen bg-background overflow-hidden justify-center items-center">
              <Loader2 className="h-8 w-8 animate-spin text-primary"/>
              <p className="text-sm text-muted-foreground mt-3">Loading secure messaging...</p>
          </div>
      );
  }

  return (
    <>
      {/* --- MODAIS CENTRAIS --- */}
      
      {activeView === "profile" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           <div className="relative z-[70] w-full max-w-lg bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               <div className="flex-1 overflow-y-auto p-1">
                  <ProfileView onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}

      {activeView === "wishlist" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           <div className="relative z-[70] w-full max-w-2xl bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               <div className="flex-1 overflow-y-auto p-1">
                  <WishlistView items={wishlistItems} onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}

      {activeView === "reviews" && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
           <div className="absolute inset-0 bg-black/60 backdrop-blur-sm" onClick={closeOverlay} />
           <div className="relative z-[70] w-full max-w-2xl bg-white dark:bg-slate-900 text-foreground shadow-2xl rounded-xl overflow-hidden max-h-[90vh] flex flex-col min-h-[200px]">
               <div className="absolute top-2 right-2 z-50">
                  <button onClick={closeOverlay} className="p-2 bg-black/10 hover:bg-black/20 rounded-full transition-colors">
                    <X size={20} />
                  </button>
               </div>
               <div className="flex-1 overflow-y-auto p-1">
                  <RentalHistory onClose={closeOverlay} />
               </div>
           </div>
        </div>
      )}


      {/* --- CONTEÚDO PRINCIPAL --- */}
      <div className="flex flex-col h-screen bg-background overflow-hidden">
        
        <Navbar 
            onNavigate={handleNavigate} 
            currentUser={currentUser} 
        />
        
        {/* Main Content Area */}
        <main className="flex-1 container mx-auto p-4 pt-20 pb-24 h-full relative z-0">
            <div className="h-full rounded-lg overflow-hidden border border-border shadow-sm bg-card">
                <MessagingSystem 
                    initialConversationId={conversationId} 
                    initialRecipientId={ownerId}
                    initialRecipientName={ownerName}
                    initialItemId={itemId}
                    initialItemName={itemName}
                    currentUserId={currentUser.id}
                />
            </div>
        </main>

        {/* Bottom Navbar */}
        <div className="z-40 relative">
            <RenterBottomNavbar 
                onNavigate={(section) => {
                    if (section === "home") router.push("/rentals")
                    else if (section === "search") router.push("/rentals/search")
                    else if (section === "bookings") router.push("/rentals/my-rentals")
                    // Messages: stay here
                }}
                currentSection="messages"
            />
        </div>
      </div>
    </>
  )
}