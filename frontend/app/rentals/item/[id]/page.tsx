"use client"

import { useState, useEffect, useCallback } from "react"
import { useRouter, useParams, useSearchParams } from "next/navigation"
import Image from "next/image"
import { ArrowLeft, MapPin, Euro, Star, Calendar, MessageSquare, Heart, Shield, Clock, Loader2, Filter, X } from "lucide-react"
import RenterItemCalendar from "@/components/renter-item-calendar"
import RenterBottomNavbar from "@/components/renter-bottom-navbar"
import OwnerPublicProfile from "@/components/owner-public-profile"
import Navbar from "@/components/navbar" 
import ProfileView from "@/components/profile-view" 
import WishlistView from "@/components/wishlist-view" 
import RentalHistory from "@/components/rental-history" 
import { toast } from "sonner"
import useEmblaCarousel from 'embla-carousel-react'


// Interface ajustada para a UI
interface RentalItem {
  id: string
  name: string
  category: string
  price: number
  imageUrls: string[] 
  location: string
  ownerId: string
  owner: string
  ownerAvatar?: string
  ownerJoined?: string
  rating: number
  reviews: number
  description?: string
  features?: string[]
}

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

// Interface para a lista de reviews
interface ReviewRecord {
    id: number;
    reviewerName: string;
    rating: number;
    comment: string;
    createdAt: string;
    itemName?: string;
}

interface AvailabilityPeriod {
  startDate: string
  endDate: string
}

const API_HOST = process.env.NEXT_PUBLIC_API_URL;
const API_ENDPOINT = `${API_HOST}/api` 

// --- COMPONENTE CARROSSEL (SIMPLES) ---
interface ImageCarouselProps {
    urls: string[];
    name: string;
}

const ItemImageCarousel: React.FC<ImageCarouselProps> = ({ urls, name }) => {
    const [emblaRef] = useEmblaCarousel({ loop: true, dragFree: true })

    const validUrls = urls.filter(url => url && url.length > 0);
    const imagesToDisplay = validUrls.length > 0 ? validUrls : ["/placeholder.svg"];

    return (
        <div className="relative h-80 bg-muted rounded-lg overflow-hidden shadow-inner border border-border">
            <div className="embla h-full" ref={emblaRef}>
                <div className="embla__container h-full flex">
                    {imagesToDisplay.map((url, index) => (
                        <div key={index} className="embla__slide flex-[0_0_100%] relative h-full">
                            <Image 
                                src={url}
                                alt={`${name} image ${index + 1}`} 
                                fill 
                                className="object-cover" 
                                priority={index === 0} 
                                onError={(e) => { 
                                    (e.target as HTMLImageElement).src = "/placeholder.svg";
                                }}
                            />
                        </div>
                    ))}
                </div>
            </div>
        </div>
    )
}
// --- FIM COMPONENTE CARROSSEL ---


export default function ItemDetailPage() {
  const router = useRouter()
  const params = useParams()
  const searchParams = useSearchParams() 
  
  // Estados
  const [item, setItem] = useState<RentalItem | null>(null)
  const [availablePeriods, setAvailablePeriods] = useState<AvailabilityPeriod[]>([])
  const [itemReviews, setItemReviews] = useState<ReviewRecord[]>([])
  const [starFilter, setStarFilter] = useState<number | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState(false)
  const [isFavorite, setIsFavorite] = useState(false) // ESTADO DO FAVORITO
  const [showCalendar, setShowCalendar] = useState(false)
  const [showOwnerProfile, setShowOwnerProfile] = useState(false)
  
  // ESTADOS DE MODAIS (URL Sync)
  const viewParam = searchParams.get("view") as "details" | "profile" | "wishlist" | "reviews" | null
  const [activeView, setActiveView] = useState<"details" | "profile" | "wishlist" | "reviews">(
      viewParam === "details" || !viewParam ? "details" : (viewParam as any)
  )
  const [wishlistItems, setWishlistItems] = useState<WishlistItemDto[]>([]) 

  // ESTADO DO UTILIZADOR ATUAL PARA A NAVBAR
  const [currentUser, setCurrentUser] = useState<any>(null);

  const itemId = String(params.id); 

  const filteredReviews = starFilter === null 
    ? itemReviews 
    : itemReviews.filter(review => review.rating === starFilter);
  
  const getImageUrl = (imagePath: any): string => {
    if (!imagePath) return "/placeholder.svg";
    
    let url = imagePath;
    if (typeof imagePath === 'object' && imagePath.url) {
        url = imagePath.url;
    }
    
    if (typeof url === 'string') {
        url = url.trim();
        if (url.startsWith("http")) {
            return url;
        }
        if (url.startsWith("/")) {
            return `${API_HOST}${url}`;
        }
        return "/placeholder.svg";
    }
    return "/placeholder.svg"; 
  }

  // --- SYNC VIEW COM URL ---
  useEffect(() => {
    const view = searchParams.get("view")
    if (view && ["profile", "wishlist", "reviews"].includes(view)) {
      setActiveView(view as any)
    } else {
      setActiveView("details")
    }
  }, [searchParams])
  
  // --- FETCH WISHLIST DATA (Lazy Load) ---
  const fetchWishlistData = useCallback(async () => {
    if (activeView !== 'wishlist' || !currentUser?.id) return;
    // ... (lógica de fetch da Wishlist mantida)
    try {
        const wishRes = await fetch(`${API_ENDPOINT}/wishlist/${currentUser.id}`, {
            headers: { 'X-User-Id': String(currentUser.id) }
        })
        if (!wishRes.ok) return;
        
        const wishData = await wishRes.json()
        const ids: string[] = wishData.itemIds || wishData

        if (ids.length > 0) {
             const itemsRes = await fetch(`${API_ENDPOINT}/search/items`)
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
  }, [activeView, currentUser])

  useEffect(() => {
      fetchWishlistData();
  }, [fetchWishlistData]);

  // --- FUNÇÃO PARA VERIFICAR O ESTADO DE FAVORITO ---
  // Lógica similar a fetchWishlist, mas checa um ID único
  const fetchFavoriteStatus = useCallback(async (userId: string) => {
    if (!itemId) return;
    try {
        // Assume que este endpoint devolve a lista de IDs de favoritos do utilizador
        const favoriteRes = await fetch(`${API_ENDPOINT}/wishlist/${userId}`, {
            headers: { 'X-User-Id': userId }
        });
        
        if (favoriteRes.ok) {
            const data = await favoriteRes.json();
            const favoriteIds: string[] = data.itemIds || data;
            setIsFavorite(favoriteIds.includes(itemId));
        }
    } catch (e) {
        console.warn("Could not check favorite status", e);
    }
  }, [itemId]);

  // --- TOGGLE FAVORITO (POST/DELETE) ---
  const toggleFavorite = async () => {
      const userId = localStorage.getItem('userId');
      if (!userId) {
          toast.error("Please login to manage your wishlist.");
          return;
      }
      
      const isCurrentlyFavorite = isFavorite;
      const method = isCurrentlyFavorite ? 'DELETE' : 'POST';
      const successMsg = isCurrentlyFavorite ? "Removed from favorites" : "Added to favorites";
      
      // Otimista: Atualiza a UI imediatamente
      setIsFavorite(prev => !prev);
      
      try {
          // Endpoint: /wishlist/{userId}/{itemId}
          const res = await fetch(`${API_ENDPOINT}/wishlist/${userId}/${itemId}`, {
              method: method,
              headers: { 'X-User-Id': userId }
          });

          if (!res.ok) {
              throw new Error("API call failed");
          }
          toast.success(successMsg);

      } catch (error) {
          console.error("Wishlist API error:", error);
          // Reverte o estado em caso de falha
          setIsFavorite(prev => !prev);
          toast.error(`Failed to ${method === 'POST' ? 'add' : 'remove'} item from wishlist.`);
      }
  };


  // --- FETCH DE DADOS INICIAIS ---
  useEffect(() => {
    // Carrega o currentUser
    const userName = localStorage.getItem('userName');
    const userEmail = localStorage.getItem('userEmail');
    const userId = localStorage.getItem('userId');

    if (userName && userEmail && userId) {
      setCurrentUser({ id: userId, name: userName, email: userEmail, avatar: localStorage.getItem('userAvatar') });
      // Adicionado: Verifica o estado de favorito ao carregar
      fetchFavoriteStatus(userId); 
    }

    const fetchData = async () => {
      if (!params.id) return
      
      setIsLoading(true)
      
      try {
        const [itemRes, reviewsRes] = await Promise.all([
          fetch(`${API_ENDPOINT}/items/${itemId}`),
          fetch(`${API_ENDPOINT}/reviews/item/${itemId}`)
        ]);

        if (!itemRes.ok) throw new Error("Item not found");
        
        const data = await itemRes.json();
        
        let periods: AvailabilityPeriod[] = []
        try {
            const availabilityRes = await fetch(`${API_ENDPOINT}/items/${itemId}/availability`)
            if (availabilityRes.ok) {
                periods = await availabilityRes.json()
            }
        } catch (e) { console.warn("Could not fetch availability periods", e) }
        setAvailablePeriods(periods)

        const rawImageUrls: any[] = Array.isArray(data.imageUrls) 
                                   ? data.imageUrls 
                                   : (data.imageUrl ? [data.imageUrl] : []);
        
        const cleanImageUrls = rawImageUrls
                                .map(url => (typeof url === 'object' && url.url) ? url.url : url)
                                .filter(url => typeof url === 'string' && (url.startsWith('http') || url.startsWith('/')));

        const mappedItem: RentalItem = {
          id: data.id.toString(),
          name: data.name,
          category: data.category || "General",
          price: data.pricePerDay ? Number(data.pricePerDay) : 0,
          imageUrls: cleanImageUrls.length > 0 ? cleanImageUrls : ["/placeholder.svg"], 
          location: data.location || "Location not specified",
          ownerId: data.ownerId?.toString() || "0",
          owner: data.ownerName || "Unknown Owner",
          ownerJoined: "Active Member", 
          rating: data.avgRating ? Number(data.avgRating) : 0,
          reviews: data.ratingCount ? Number(data.ratingCount) : 0,
          description: data.description || "No description provided.",
          features: [] 
        }

        setItem(mappedItem)
        if(reviewsRes.ok) setItemReviews(await reviewsRes.json());

      } catch (err) {
        console.error(err)
        setError(true)
      } finally {
        setIsLoading(false)
      }
    }

    fetchData()
  }, [params.id, fetchFavoriteStatus]) // Dependência adicionada para que o estado do favorito seja carregado

  const handleMessageOwner = () => {
    if (!item) return;
    
    const messageUrl = `/rentals/messages?ownerId=${item.ownerId}&ownerName=${encodeURIComponent(item.owner)}&itemId=${item.id}&itemName=${encodeURIComponent(item.name)}`;
    
    toast.info(`A iniciar conversa sobre ${item.name}...`);

    router.push(messageUrl);
  };
  
  const handleNavigate = (section: string) => {
    const currentPath = router.pathname || `/rentals/item/${params.id}`; 
    
    switch (section) {
        case "home":
            router.push("/rentals");
            break;
        case "search":
            router.push("/rentals/search");
            break;
        case "messages":
            router.push("/rentals/messages");
            break;
        case "bookings":
            router.push("/rentals/my-rentals"); 
            break;
        case "profile":
            router.push(`${currentPath}?view=profile`); 
            break;
        case "wishlist":
            router.push(`${currentPath}?view=wishlist`); 
            break;
        case "reviews":
            router.push(`${currentPath}?view=reviews`); 
            break;
        default: break;
    }
  };
  
  const closeOverlay = () => {
    router.push(`/rentals/item/${params.id}`) 
  }


  if (isLoading) {
    return (
      <div className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 flex items-center justify-center">
        <Loader2 className="h-10 w-10 animate-spin text-primary" />
      </div>
    )
  }

  if (error || !item) {
    return (
      <div className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 flex items-center justify-center">
        <div className="text-center p-6 bg-card rounded-lg border border-border">
          <h2 className="text-2xl font-bold mb-2">Item Not Found</h2>
          <button onClick={() => router.back()} className="px-4 py-2 bg-primary text-primary-foreground rounded-lg">Go Back</button>
        </div>
      </div>
    )
  }

  return (
    <>
      {/* 1. TOP NAVBAR PADRÃO */}
      <Navbar 
        onNavigate={handleNavigate} 
        currentUser={currentUser} 
      />
      
      {/* --- MODAIS CENTRAIS (OVERLAYS) --- */}
      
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
      
      {/* FIM DOS MODAIS */}


      <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 pt-10 pb-24">
        
        <div className="container mx-auto px-4 py-6 max-w-4xl mt-2">

          {/* 2. BARRA DE AÇÕES (VOLTAR E FAVORITOS) */}
          <div className="flex items-center justify-between mb-6">
            <button
              onClick={() => router.back()}
              className="flex items-center gap-2 p-2 hover:bg-muted rounded-lg transition-colors text-foreground"
            >
              <ArrowLeft size={20} />
              <span className="font-medium text-sm">Back</span>
            </button>
            
            {/* BOTÃO FAVORITOS CORRIGIDO */}
            <button
              onClick={toggleFavorite} // Chama a nova função
              className={`p-2 rounded-full transition-colors border ${isFavorite ? "bg-red-50 text-red-600 border-red-300" : "text-muted-foreground border-border hover:bg-muted"}`}
            >
              <Heart size={20} className={isFavorite ? "fill-red-500" : ""} />
            </button>
            {/* FIM BOTÃO FAVORITOS */}

          </div>
          
          {/* CARROSSEL DE IMAGENS */}
          <ItemImageCarousel urls={item.imageUrls} name={item.name} />

          {/* Detalhes */}
          <div  className="bg-card border border-border rounded-lg p-6 mb-6 shadow-sm mt-6">
            <div className="flex flex-col md:flex-row md:items-start justify-between mb-4 gap-4">
              <div>
                <h1 className="text-3xl font-bold text-foreground mb-2 leading-tight">{item.name}</h1>
                <p className="inline-block bg-accent/10 text-accent px-3 py-1 rounded-full text-sm font-medium">
                    {item.category}
                </p>
              </div>
              <div className="text-left md:text-right">
                <div className="flex items-center md:justify-end gap-1 text-primary font-bold text-3xl">
                  <Euro size={28} />
                  {item.price.toFixed(2)} 
                  <span className="text-base font-normal text-muted-foreground">/day</span>
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2 mb-4 pb-4 border-b border-border">
              {item.reviews > 0 ? (
                <>
                  <div className="flex">
                    {[...Array(5)].map((_, i) => (
                      <Star
                        key={i}
                        size={20}
                        className={i < Math.floor(item.rating) ? "fill-accent text-accent" : "text-muted"}
                      />
                    ))}
                  </div>
                  <span className="font-semibold text-foreground">{item.rating.toFixed(1)}</span>
                  <span className="text-muted-foreground">({item.reviews} reviews)</span>
                </>
              ) : (
                <div className="flex items-center gap-2 text-muted-foreground">
                    <Star size={20} className="text-muted" />
                    <span>No reviews yet</span>
                </div>
              )}
            </div>

            <div className="flex items-center gap-2 text-foreground mb-6 bg-muted/50 p-3 rounded-lg">
              <MapPin size={20} className="text-primary" />
              <span className="font-medium">{item.location}</span>
            </div>

            <div className="mb-6">
              <h3 className="text-lg font-bold text-foreground mb-2">Description</h3>
              <p className="text-foreground/80 leading-relaxed whitespace-pre-wrap">{item.description}</p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 pt-4 border-t border-border mt-6">
              <div className="flex items-center gap-3 p-2">
                <Shield className="text-primary" size={24} />
                <div><p className="text-sm font-medium text-foreground">Verified Item</p></div>
              </div>
              <div className="flex items-center gap-3 p-2">
                <Clock className="text-primary" size={24} />
                <div><p className="text-sm font-medium text-foreground">Instant Booking</p></div>
              </div>
              <div className="flex items-center gap-3 p-2">
                <Calendar className="text-primary" size={24} />
                <div><p className="text-sm font-medium text-foreground">Flexible Dates</p></div>
              </div>
            </div>
          </div>

          {/* Secção de Reviews */}
          <div className="bg-card border border-border rounded-lg p-6 mb-6 shadow-sm">
             <h3 className="text-xl font-bold text-foreground mb-4 flex items-center gap-2">
                User Reviews ({itemReviews.length})
             </h3>
             {itemReviews.length > 0 && (
                <div className="mb-6">
                    <h4 className="text-sm font-bold text-muted-foreground mb-3 flex items-center gap-2">
                        <Filter size={16} /> Filter by Rating
                    </h4>
                    <div className="flex gap-2 flex-wrap">
                        {/* Botão ALL */}
                        <button 
                            onClick={() => setStarFilter(null)}
                            className={`px-3 py-1 rounded-full text-sm font-medium transition-colors ${
                                starFilter === null ? 'bg-primary text-primary-foreground' : 'bg-muted hover:bg-accent'
                            }`}
                        >
                            All ({itemReviews.length})
                        </button>

                        {/* Botões 1 a 5 estrelas */}
                        {[5, 4, 3, 2, 1].map(star => (
                            <button
                                key={star}
                                onClick={() => setStarFilter(star)}
                                className={`px-3 py-1 rounded-full text-sm font-medium flex items-center gap-1 transition-colors ${
                                    starFilter === star ? 'bg-accent text-foreground' : 'bg-muted hover:bg-accent'
                                }`}
                            >
                                {star} <Star size={14} className="text-yellow-500 fill-yellow-500" /> 
                                <span className="text-muted-foreground ml-1">
                                    ({itemReviews.filter(r => r.rating === star).length})
                                </span>
                            </button>
                        ))}
                    </div>
                </div>
             )}

             <div className="space-y-4">
                {filteredReviews.length === 0 && itemReviews.length > 0 && starFilter !== null ? (
                    <p className="text-muted-foreground text-center py-6 border rounded-lg">No reviews match the selected filter.</p>
                ) : itemReviews.length === 0 ? (
                    <p className="text-muted-foreground text-center py-6 border rounded-lg">Be the first to review this item!</p>
                ) : (
                    filteredReviews.map(review => (
                        <div key={review.id} className="p-4 border border-border rounded-lg bg-muted/20">
                            <div className="flex items-start justify-between mb-2">
                                <div>
                                    <p className="font-semibold text-foreground">{review.reviewerName}</p>
                                    <p className="text-xs text-muted-foreground">Reviewed on {new Date(review.createdAt).toLocaleDateString()}</p>
                                </div>
                                <div className="flex gap-0.5">
                                    {[...Array(5)].map((_, i) => (
                                        <Star
                                            key={i}
                                            size={16}
                                            className={i < review.rating ? "fill-yellow-500 text-yellow-500" : "text-muted"}
                                        />
                                    ))}
                                </div>
                            </div>
                            <p className="text-sm text-foreground/80 mt-2 whitespace-pre-wrap">{review.comment}</p>
                        </div>
                    ))
                )}
             </div>
          </div>

          {/* Secção Owner/Mensagem */}
          <div className="bg-card border border-border rounded-lg p-6 mb-6 shadow-sm">
            <h3 className="text-lg font-bold text-foreground mb-4">Listed by</h3>
            
            {/* SECÇÃO CLICÁVEL PARA VER O PERFIL DO OWNER */}
            <div 
                className="flex items-center gap-4 mb-6 cursor-pointer hover:opacity-80 transition-opacity"
                onClick={() => setShowOwnerProfile(true)} // ABRIR O MODAL
            >
              <div className="w-16 h-16 bg-primary rounded-full flex items-center justify-center text-primary-foreground text-2xl font-bold uppercase ring-4 ring-background shadow-md">
                {item.owner.charAt(0)}
              </div>
              <div>
                <h4 className="font-bold text-foreground text-lg">{item.owner}</h4>
                <p className="text-sm text-muted-foreground">{item.ownerJoined}</p>
              </div>
            </div>
            
            <button
              className="w-full flex items-center justify-center gap-2 py-3 px-4 rounded-lg border border-primary text-primary font-medium hover:bg-primary/10 transition-colors"
              onClick={handleMessageOwner}
            >
              <MessageSquare size={20} />
              Message Owner
            </button>
          </div>

          {/* Botão Check Availability */}
          <div className="sticky bottom-4 md:static z-20">
             <button
                onClick={() => setShowCalendar(true)}
                className="w-full py-4 px-6 rounded-lg bg-primary text-primary-foreground font-bold text-lg hover:opacity-90 transition-all shadow-lg hover:shadow-xl transform hover:-translate-y-0.5 active:translate-y-0"
            >
                Check Availability & Rent
            </button>
          </div>
        </div>

        {/* MODAL DO CALENDÁRIO */}
        {showCalendar && item && (
          <RenterItemCalendar
            itemId={item.id}
            itemName={item.name}
            availablePeriods={availablePeriods}
            pricePerDay={item.price}
            onClose={() => setShowCalendar(false)}
          />
        )}
      </main>

      {/* MODAL DO PERFIL DO OWNER */}
      {showOwnerProfile && item && (
          <OwnerPublicProfile
              ownerId={item.ownerId}
              ownerName={item.owner}
              onClose={() => setShowOwnerProfile(false)}
          />
      )}

      <RenterBottomNavbar
        onNavigate={handleNavigate}
        currentSection="home" 
      />
    </>
  )
}