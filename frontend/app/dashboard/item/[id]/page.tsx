"use client"

import { useState, useEffect } from "react"
import Image from "next/image"
import { useParams, useRouter } from "next/navigation"
import { ArrowLeft, Star, Calendar, Edit2, History, MessageSquare, ChevronDown, Check, Euro, ChevronLeft, ChevronRight, Loader2, Plus, Trash2, Clock, AlertTriangle } from "lucide-react"
import OwnerNavbar from "@/components/owner-navbar"
import { toast } from "sonner"

// IMPORTAÇÕES CRÍTICAS
// Se estas modais estiverem em um local diferente, ajuste os caminhos
import ItemCalendar from "@/components/item-calendar" 
import AvailabilityManager from '@/components/availability-manager' 


interface ItemDetails {
  id: string
  name: string
  category: string
  description: string
  pricePerDay: number
  status: "available" | "occupied"
  image: string
  imageUrls?: string[]
  rating: number
  reviews: number
  totalRentals: number
  revenue: number
  condition: string // Condição deve ser uma string fixa (ex: "Good", "New")
  location: string
}

interface RentalRecord {
  id: number
  renterName: string
  startDate: string
  endDate: string
  totalPrice: number
  status: string
}

interface ReviewRecord {
  id: number
  reviewerName: string
  rating: number
  comment: string
  createdAt: string
}

interface User {
  id: number
  fullName: string
  email: string
}

export default function ItemDetailPage() {
  const params = useParams()
  const router = useRouter()
  const itemId = String(params.id)

  const [item, setItem] = useState<ItemDetails | null>(null)
  
  // Dados das Listas
  const [rentals, setRentals] = useState<RentalRecord[]>([])
  const [reviewsList, setReviewsList] = useState<ReviewRecord[]>([])
  
  // Paginação
  const [visibleRentals, setVisibleRentals] = useState(3)
  const [visibleReviews, setVisibleReviews] = useState(3)

  const [isEditing, setIsEditing] = useState(false)
  const [editData, setEditData] = useState<Partial<ItemDetails>>({})
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [currentUser, setCurrentUser] = useState<User | null>(null)
  const [error, setError] = useState<string | null>(null)
  
  // Imagem/Carrossel States
  const [currentImageIndex, setCurrentImageIndex] = useState(0)
  const [imageUrlsArray, setImageUrlsArray] = useState<string[]>([]) 
  const [newImageUrl, setNewImageUrl] = useState("") 
  const [imageErrors, setImageErrors] = useState<string | null>(null)

  // ESTADOS DE MODAIS (INCLUÍDOS)
  const [isCalendarOpen, setIsCalendarOpen] = useState(false)
  const [calendarItem, setCalendarItem] = useState<ItemDetails | null>(null)
  const [isAvailabilityModalOpen, setIsAvailabilityModalOpen] = useState(false)
  const [availabilityItem, setAvailabilityItem] = useState<ItemDetails | null>(null)
  const [availabilityPeriods, setAvailabilityPeriods] = useState<any[]>([]) 
  
  const [isDeleting, setIsDeleting] = useState(false)
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false)

  const CATEGORY_NAMES = ["Shelter","Bags","Bedding","Cooking","Footwear","Clothing","Other"];
  const CONDITION_OPTIONS = ["New","Good","Fair","Heavily Used"]; // Lista fixa de condições
  const FALLBACK_IMAGE_URL = "/placeholder.svg";

  const getCategoryName = (categoryId: number): string => {
    const categoryMap: Record<number, string> = { 1: "Shelter", 2: "Bags", 3: "Bedding", 4: "Cooking", 5: "Footwear", 6: "Clothing", 7: "Other" }
    return categoryMap[categoryId] || "Other"
  }

  const getCategoryId = (categoryName: string): number => {
    const categoryMap: Record<string, number> = { "Shelter": 1, "Bags": 2, "Bedding": 3, "Cooking": 4, "Footwear": 5, "Clothing": 6, "Other": 7 }
    return categoryMap[categoryName] || 7
  }

  useEffect(() => {
    const userId = localStorage.getItem('userId')
    const userName = localStorage.getItem('userName')
    const userEmail = localStorage.getItem('userEmail')

    if (!userId) { router.push('/login'); return; }

    setCurrentUser({ id: Number(userId), fullName: userName || 'User', email: userEmail || '' })

    const loadAllData = async () => {
        setIsLoading(true)
        try {
            const itemData = await fetchItemDetails(itemId);
            if (itemData) {
                setImageUrlsArray(itemData.imageUrls || []);
            }
            await Promise.all([
                fetchItemRentals(userId, itemId),
                fetchItemReviews(itemId)
            ])
        } catch (e) { console.error(e) } 
        finally { setIsLoading(false) }
    }
    loadAllData()
    
    setCurrentImageIndex(0); 

  }, [itemId, router])

  const fetchItemDetails = async (id: string): Promise<ItemDetails | null> => {
    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${id}`)
      if (!response.ok) throw new Error('Failed to fetch item')
      const data = await response.json()
      
      const transformed: ItemDetails = {
        id: String(data.id),
        name: data.name,
        category: data.category || getCategoryName(data.categoryId), 
        description: data.description,
        pricePerDay: data.pricePerDay,
        status: data.visible ? "available" : "occupied",
        image: data.imageUrls?.[0] || FALLBACK_IMAGE_URL,
        imageUrls: data.imageUrls || [],
        rating: data.avgRating || 0,
        reviews: data.ratingCount || 0,
        totalRentals: data.totalRentals || 0,
        revenue: 0, 
        // Garante que a condição é sempre uma string válida
        condition: data.condition || CONDITION_OPTIONS[0],
        location: data.location
      }
      setItem(transformed)
      setEditData(transformed) 
      return transformed;

    } catch (e) { 
        setError('Item not found')
        return null;
    }
  }

  const fetchItemRentals = async (userId: string, itemId: string) => {
      try {
          const res = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/rentals/owner`, {
              headers: { 'X-User-Id': userId }
          })
          if (res.ok) {
              const data = await res.json()
              const itemRentals = data.filter((r: any) => String(r.itemId) === itemId)
              setRentals(itemRentals.map((r:any) => ({
                  id: r.id,
                  renterName: r.renterName || `User ${r.renterId}`,
                  startDate: new Date(r.startDate).toLocaleDateString(),
                  endDate: new Date(r.endDate).toLocaleDateString(),
                  totalPrice: r.totalPrice,
                  status: r.status
              })))
          }
      } catch (e) { console.error(e) }
  }

  const fetchItemReviews = async (itemId: string) => {
      try {
          const res = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/reviews/item/${itemId}`)
          if (res.ok) {
              const data = await res.json()
              setReviewsList(data)
          }
      } catch (e) { console.error(e) }
  }

  const handleNavigate = (s:string) => { if(s==="home") router.push("/dashboard"); else if(s==="messages") router.push("/dashboard/messages") }
  
  // --- FUNÇÕES DE ABRIR MODAIS (CORRIGIDAS) ---
  const handleOpenCalendar = () => { 
    if (item) {
        setCalendarItem(item);
        setIsCalendarOpen(true);
    }
  };
  
  const handleOpenAvailability = async () => { 
    if (!item) return;

    setAvailabilityItem(item);
    try {
        const res = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${item.id}/availability`);
        if (res.ok) setAvailabilityPeriods(await res.json());
        else setAvailabilityPeriods([]);
    } catch (e) { 
        console.error("Error fetching availability:", e);
        setAvailabilityPeriods([]); 
    }
    setIsAvailabilityModalOpen(true);
  };
  
  // --- Lógica de Edição de Imagens e Save (Mantida) ---
  const handleAddImage = () => {
    const url = newImageUrl.trim()
    if (!url || !url.startsWith('http')) {
        setImageErrors("Invalid URL (must start with http/https).");
        return;
    }
    if (imageUrlsArray.includes(url)) {
        setImageErrors("URL already exists.");
        return;
    }
    
    setImageUrlsArray(prev => [...prev, url])
    setNewImageUrl("")
    setImageErrors(null)
  }

  const handleRemoveImage = (index: number) => {
    setImageUrlsArray(prev => prev.filter((_, i) => i !== index))
    if (currentImageIndex === index) {
        setCurrentImageIndex(0);
    } else if (currentImageIndex > index) {
        setCurrentImageIndex(prev => prev - 1);
    }
  }

  const handleSaveAvailability = async (periods: any[]) => {
      if (!item || !currentUser) return;
      try {
          const res = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${item.id}/availability`, {
              method: 'POST', 
              headers: { 'X-User-Id': String(currentUser.id), 'Content-Type': 'application/json' }, 
              body: JSON.stringify(periods)
          });
          if (!res.ok) throw new Error('Failed to save availability');
          
          toast.success("Availability updated!");
          setIsAvailabilityModalOpen(false);
          fetchItemDetails(item.id); 
      } catch (e) {
          toast.error("Failed to save availability.");
      }
  }

  const handleDeleteItem = async () => {
    if (!item || !currentUser) return
    
    setIsDeleting(true)
    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${item.id}`, {
        method: 'DELETE',
        headers: { 'X-User-Id': String(currentUser.id) }
      })
      
      if (!response.ok) {
        // Lógica para capturar o erro 409 (Conflito de reservas ativas)
        const errorText = await response.text();
        let errorMessage = "Failed to delete item. Check for active or pending bookings.";
        if (response.status === 409) {
          errorMessage = "Cannot delete item: There are active or pending bookings.";
        } else {
            try {
                const errorJson = JSON.parse(errorText);
                errorMessage = errorJson.message || errorMessage;
            } catch (e) {/* ignore */}
        }
        throw new Error(errorMessage)
      }
      
      toast.success("Item deleted successfully")
      // Pequeno delay para o toast ser visível antes do redirecionamento
      setTimeout(() => {
        router.push('/dashboard')
      }, 1000)
      
    } catch (e) {
      console.error("Delete error:", e)
      toast.error(`Delete failed: ${e instanceof Error ? e.message : 'Unknown error'}`)
    } finally {
      setIsDeleting(false)
      setShowDeleteConfirm(false)
    }
  }

  const handleSaveChanges = async () => {
    if (!item || !currentUser) return
    
    // --- 1. Definição Segura de Dados e Validação ---
    const nameToSave = editData.name?.trim() || item.name;
    const priceToSave = editData.pricePerDay || item.pricePerDay;
    const categoryName = editData.category || item.category;
    const conditionToSave = editData.condition || item.condition; // Condição

    if (priceToSave <= 0) {
        toast.error("O preço por dia deve ser positivo.");
        return;
    }
    if (!nameToSave) {
        toast.error("O nome do item é obrigatório.");
        return;
    }
    if (imageUrlsArray.length === 0) {
        toast.error("Pelo menos uma imagem é obrigatória.");
        return;
    }
    // VALIDAÇÃO CRÍTICA DE CONDIÇÃO: Deve ter um valor selecionado
    if (!conditionToSave || !CONDITION_OPTIONS.includes(conditionToSave)) {
      toast.error("A condição do item deve ser selecionada.");
      return;
    }
    
    const categoryId = getCategoryId(categoryName);
    
    setIsSaving(true)
    try {
      
      const payload = {
        name: nameToSave,
        description: editData.description || item.description,
        pricePerDay: priceToSave,
        categoryId: categoryId, // Envia o ID Numérico
        location: editData.location || item.location,
        condition: conditionToSave, // Envia a string da condição
        imageUrls: imageUrlsArray, // Lista atualizada de URLs de imagem
        visible: (editData.status || item.status) === "available"
      }
      
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/items/${item.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', 'X-User-Id': String(currentUser.id) },
        body: JSON.stringify(payload),
      })
      
      if (!response.ok) {
        const errorText = await response.text();
        let errorMessage = "Falha ao guardar alterações. Tente novamente.";
        try {
            const errorJson = JSON.parse(errorText);
            if (errorJson && errorJson.message) {
                 errorMessage = errorJson.message;
            }
        } catch (e) {
             // ...
        }
        throw new Error(errorMessage);
      }
      
      // --- 2. Sucesso: Re-fetch e Resetar Estado ---
      const updatedItemData = await fetchItemDetails(item.id) 
      if (updatedItemData) {
          setImageUrlsArray(updatedItemData.imageUrls || []);
      }
      setIsEditing(false)
      toast.success("Item atualizado com sucesso!")

    } catch (e) { 
        console.error("Save error:", e);
        toast.error(`Falha ao guardar alterações: ${e instanceof Error ? e.message : 'Erro desconhecido.'}`)
    } finally { 
        setIsSaving(false) 
    }
}

  // Lógica do Carrossel
  const nextImage = () => {
    if (!item || !item.imageUrls) return;
    setCurrentImageIndex(prev => (prev === item.imageUrls!.length - 1 ? 0 : prev + 1));
  };

  const prevImage = () => {
    if (!item || !item.imageUrls) return;
    setCurrentImageIndex(prev => (prev === 0 ? item.imageUrls!.length - 1 : prev - 1));
  };
  
  const currentImageUrl = item?.imageUrls?.[currentImageIndex] || item?.image || FALLBACK_IMAGE_URL;

  // Renderização
  if (isLoading) return <div className="min-h-screen flex items-center justify-center"><Loader2 className="animate-spin w-8 h-8 text-primary"/></div>
  if (error || !item) return <div className="p-8 text-center text-red-500 font-medium">{error}</div>

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      <div className="z-50 shadow-sm sticky top-0">
          <OwnerNavbar onNavigate={handleNavigate} currentUser={{ name: currentUser?.fullName||'', email: currentUser?.email||'' }} />
      </div>

      <main className="flex-1 container mx-auto px-4 py-8 pb-20 pt-28">
        
        {/* Back Button & Title */}
        <div className="mb-6 space-y-4">
            <button onClick={() => router.push("/dashboard")} className="flex items-center gap-2 text-muted-foreground hover:text-primary transition-colors font-medium">
                <ArrowLeft size={20} /> Back to Inventory
            </button>
            {!isEditing && (
                <div>
                    <h1 className="text-3xl font-bold text-foreground">{item.name}</h1>
                    <p className="text-muted-foreground">{item.category}</p>
                </div>
            )}
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-8 items-start">
            
            {/* LEFT COLUMN: Image Carousel & Quick Stats */}
            <div className="lg:col-span-1 space-y-6">
              <div className="bg-card border border-border rounded-lg overflow-hidden shadow-sm sticky top-32">
                
                {/* Image Carousel */}
                <div className="relative h-64 bg-muted">
                    <Image 
                        key={currentImageUrl} 
                        src={currentImageUrl} 
                        alt={`${item.name} Photo ${currentImageIndex + 1}`} 
                        fill 
                        className="object-cover transition-opacity duration-300" 
                        onError={(e) => { (e.target as HTMLImageElement).src = FALLBACK_IMAGE_URL }}
                    />
                    
                    {/* Controles de Navegação (se houver mais de 1 imagem) */}
                    {item.imageUrls && item.imageUrls.length > 1 && (
                        <>
                            <button 
                                type="button" 
                                onClick={prevImage}
                                className="absolute left-2 top-1/2 transform -translate-y-1/2 p-2 bg-black/50 text-white rounded-full hover:bg-black/70 transition-colors z-10"
                            >
                                <ChevronLeft size={24} />
                            </button>
                            <button 
                                type="button" 
                                onClick={nextImage}
                                className="absolute right-2 top-1/2 transform -translate-y-1/2 p-2 bg-black/50 text-white rounded-full hover:bg-black/70 transition-colors z-10"
                            >
                                <ChevronRight size={24} />
                            </button>
                            
                            <div className="absolute bottom-2 left-1/2 transform -translate-x-1/2 bg-black/50 text-white text-xs px-2 py-1 rounded-full">
                                {currentImageIndex + 1} / {item.imageUrls.length}
                            </div>
                        </>
                    )}
                </div>
                
                <div className="p-6">
                   {/* Status Badges */}
                   <div className="flex items-center justify-between mb-4">
                      <span className={`px-3 py-1 rounded-full text-xs font-bold uppercase ${item.status==='available'?'bg-green-100 text-green-700':'bg-yellow-100 text-yellow-700'}`}>
                        {item.status}
                      </span>
                      <span className="px-3 py-1 rounded-full text-xs font-bold bg-blue-50 text-blue-700">
                        {item.condition || "Condition N/A"}
                      </span>
                   </div>

                   <div className="space-y-4 pt-2">
                        {/* Stats */}
                        <div>
                            <p className="text-muted-foreground text-sm font-medium">Price per Day</p>
                            <p className="text-2xl font-bold text-primary">€{item.pricePerDay.toFixed(2)}</p>
                        </div>
                        <div className="flex items-center gap-2">
                            <Star size={20} className="text-yellow-500 fill-yellow-500" />
                            <span className="font-bold text-foreground">{item.rating.toFixed(1)}</span>
                            <span className="text-muted-foreground text-sm">({item.reviews} reviews)</span>
                        </div>
                        <div className="grid grid-cols-2 gap-4 text-sm">
                            <div>
                                <p className="text-muted-foreground font-medium">Total Rentals</p>
                                <p className="text-xl font-bold text-foreground">{item.totalRentals}</p>
                            </div>
                            <div>
                                <p className="text-muted-foreground font-medium">Revenue</p>
                                <p className="text-xl font-bold text-primary">€{item.revenue}</p>
                            </div>
                        </div>
                   </div>

                    {/* Botões de Ação Rápida (Visíveis quando NÃO está a editar) */}
                    {!isEditing && (
                        <div className="flex flex-col gap-2 mt-4">
                            <button 
                                onClick={handleOpenCalendar}
                                className="w-full py-2.5 px-4 bg-muted text-foreground rounded-lg font-medium hover:bg-muted/80 transition-colors flex items-center justify-center gap-2 border border-border"
                            >
                                <Calendar size={18} /> View Rental Calendar
                            </button>
                            <button 
                                onClick={handleOpenAvailability}
                                className="w-full py-2.5 px-4 bg-muted text-foreground rounded-lg font-medium hover:bg-muted/80 transition-colors flex items-center justify-center gap-2 border border-border"
                            >
                                <Clock size={18} /> Manage Availability
                            </button>
                        </div>
                    )}

                    <div className="space-y-2">
                      <button 
                        onClick={() => {
                          setIsEditing(!isEditing); 
                          setEditData(item); 
                          setImageUrlsArray(item.imageUrls || [])
                        }} 
                        className="w-full mt-6 py-3 px-4 bg-primary text-primary-foreground rounded-lg font-medium hover:opacity-90 transition-opacity flex items-center justify-center gap-2"
                      >
                        <Edit2 size={18} /> {isEditing ? "Cancel Edit" : "Edit Item"}
                      </button>
                      
                      {/* BOTÃO DELETE DISCRETO */}
                      {!isEditing && (
                        <button 
                          onClick={() => setShowDeleteConfirm(true)}
                          className="w-full py-2 px-4 text-xs text-muted-foreground hover:text-destructive hover:bg-destructive/10 rounded-lg transition-colors flex items-center justify-center gap-1.5 border border-transparent hover:border-destructive/20"
                        >
                          <Trash2 size={14} /> Delete Item
                        </button>
                      )}
                    </div>
                </div>
              </div>
            </div>

            {/* --- CENTER & RIGHT COLUMNS: Details & History --- */}
            <div className="lg:col-span-2 space-y-8 mb-6 ">

                {/* 1. Item Details & Edit Form */}
                <div className="bg-card border border-border rounded-lg p-6 shadow-sm">
                    {isEditing ? (
                        <div className="space-y-4">
                            <div className="flex justify-between items-center mb-6 pb-2 border-b border-border">
                                <h2 className="text-xl font-bold">Edit Item Details</h2>
                                
                                {/* BOTÃO DELETE (VISÍVEL APENAS NA EDIÇÃO) */}
                                <button 
                                    onClick={() => setShowDeleteConfirm(true)}
                                    disabled={isSaving}
                                    className="py-1 px-3 text-sm text-destructive bg-destructive/10 rounded-lg font-medium hover:bg-destructive/20 transition-colors flex items-center gap-1 disabled:opacity-50"
                                >
                                    <Trash2 size={16} /> Delete
                                </button>
                            </div>
                            
                            {/* IMAGEM GALLERY EDITOR */}
                            <div className="space-y-3 p-4 bg-muted/20 rounded-lg border border-border">
                                <label className="block text-sm font-bold text-foreground">Image Gallery ({imageUrlsArray.length} URLs)</label>
                                
                                <div className="flex flex-wrap gap-3 min-h-[50px] items-start">
                                    {imageUrlsArray.map((url: string, index: number) => (
                                        <div 
                                            key={index} 
                                            className={`relative w-16 h-16 rounded-lg overflow-hidden border-2 ${
                                                index === 0 ? 'border-primary' : 'border-border'
                                            } group transition-all duration-150 shadow-sm flex-shrink-0`}
                                        >
                                            <Image 
                                                src={url && url.trim().length > 0 ? url : FALLBACK_IMAGE_URL} 
                                                alt={`Photo ${index + 1}`} 
                                                layout="fill" 
                                                objectFit="cover" 
                                                onError={(e) => { (e.target as HTMLImageElement).src = FALLBACK_IMAGE_URL }}
                                            />
                                            {index === 0 && (
                                                <span className="absolute top-0 left-0 bg-primary text-primary-foreground text-[8px] font-bold px-1 py-0.5 rounded-br-md z-10">MAIN</span>
                                            )}
                                            
                                            <button
                                                type="button"
                                                onClick={() => handleRemoveImage(index)}
                                                className="absolute inset-0 flex items-center justify-center bg-black/50 text-white opacity-0 group-hover:opacity-100 transition-opacity z-20"
                                                aria-label="Remove image"
                                            >
                                                <Trash2 size={14} />
                                            </button>
                                        </div>
                                    ))}
                                    
                                    {imageUrlsArray.length === 0 && (
                                        <div className="text-muted-foreground text-sm w-full py-2 text-center">No images yet.</div>
                                    )}
                                </div>

                                <div className="flex gap-2">
                                    <input
                                        type="url"
                                        value={newImageUrl}
                                        onChange={(e) => {setNewImageUrl(e.target.value); setImageErrors(null)}}
                                        onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); handleAddImage(); } }}
                                        className="flex-1 px-4 py-2 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary text-sm"
                                        placeholder="Paste new image URL here..."
                                    />
                                    <button
                                        type="button"
                                        onClick={handleAddImage}
                                        className="p-2.5 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity flex items-center gap-1"
                                        disabled={!newImageUrl.trim()}
                                    >
                                        <Plus size={18} />
                                    </button>
                                </div>
                                {imageErrors && <p className="text-sm text-destructive mt-1">{imageErrors}</p>}
                            </div>
                            {/* FIM IMAGEM GALLERY EDITOR */}


                            {/* LINHA 1: Name & Category */}
                            <div className="grid grid-cols-2 gap-4">
                                <div>
                                    <label className="text-sm font-medium text-foreground">Name</label>
                                    <input 
                                        className="w-full bg-background border border-input p-2.5 rounded-lg mt-1 focus:ring-2 focus:ring-primary outline-none" 
                                        value={editData.name || ''} 
                                        onChange={e=>setEditData({...editData, name:e.target.value})}
                                    />
                                </div>
                                <div>
                                    <label className="text-sm font-medium text-foreground">Category</label>
                                    <select 
                                        className="w-full bg-background border border-input p-2.5 rounded-lg mt-1 focus:ring-2 focus:ring-primary outline-none" 
                                        value={editData.category || ''} 
                                        onChange={e=>setEditData({...editData, category:e.target.value})}
                                    >
                                        {CATEGORY_NAMES.map(c=><option key={c} value={c}>{c}</option>)}
                                    </select>
                                </div>
                            </div>
                            
                            {/* LINHA 2: Description */}
                            <div>
                                <label className="text-sm font-medium text-foreground">Description</label>
                                <textarea 
                                    className="w-full bg-background border border-input p-2.5 rounded-lg mt-1 focus:ring-2 focus:ring-primary outline-none" 
                                    rows={4} 
                                    value={editData.description || ''} 
                                    onChange={e=>setEditData({...editData, description:e.target.value})}
                                />
                            </div>

                            {/* LINHA 3: Price, Location, Condition */}
                            <div className="grid grid-cols-3 gap-4">
                                
                                {/* Price */}
                                <div>
                                    <label className="text-sm font-medium text-foreground flex items-center gap-1">Price (€) <span className="text-xs text-muted-foreground font-normal">/day</span></label>
                                    <div className="relative mt-1">
                                        <Euro size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground"/>
                                        <input 
                                            type="number" 
                                            step="0.01" 
                                            min="0"
                                            className="w-full bg-background border border-input pl-9 p-2.5 rounded-lg focus:ring-2 focus:ring-primary outline-none" 
                                            value={editData.pricePerDay || ''} 
                                            onChange={e => {
                                                const val = parseFloat(e.target.value);
                                                if (!isNaN(val) && val >= 0) setEditData({...editData, pricePerDay: val});
                                                else if (e.target.value === '') setEditData({...editData, pricePerDay: 0});
                                            }}
                                        />
                                    </div>
                                </div>
                                
                                {/* Location */}
                                <div>
                                    <label className="text-sm font-medium text-foreground">Location</label>
                                    <input 
                                        className="w-full bg-background border border-input p-2.5 rounded-lg mt-1 focus:ring-2 focus:ring-primary outline-none" 
                                        value={editData.location || ''} 
                                        onChange={e=>setEditData({...editData, location:e.target.value})}
                                    />
                                </div>
                                
                                {/* Condition (CRÍTICO) */}
                                <div>
                                    <label className="text-sm font-medium text-foreground">Condition</label>
                                    <select 
                                        className="w-full bg-background border border-input p-2.5 rounded-lg mt-1 focus:ring-2 focus:ring-primary outline-none" 
                                        // O valor é garantido ser uma das CONDITION_OPTIONS
                                        value={editData.condition || ''} 
                                        onChange={e=>setEditData({...editData, condition:e.target.value})}
                                    >
                                        <option value="" disabled>Select Condition</option> {/* Opção vazia forçando seleção */}
                                        {CONDITION_OPTIONS.map(c=><option key={c} value={c}>{c}</option>)}
                                    </select>
                                </div>
                            </div>
                            
                            <div className="pt-4 flex justify-end gap-3">
                                <button onClick={()=>{setIsEditing(false); setEditData(item)}} className="px-6 py-2.5 border border-border bg-background rounded-lg hover:bg-muted transition-colors font-medium">Cancel</button>
                                
                                {/* BOTÃO SAVE ATUALIZADO (VERDE SUAVE) */}
                                <button 
                                    onClick={handleSaveChanges} 
                                    disabled={isSaving} 
                                    className="px-6 py-2.5 bg-green-500 text-white rounded-lg font-bold hover:bg-green-600 transition-colors shadow-sm flex items-center gap-2 disabled:opacity-50"
                                >
                                    {isSaving ? <><Loader2 size={18} className="animate-spin mr-1"/> Saving...</> : <><Check size={18}/> Save Changes</>}
                                </button>
                                {/* ----------------------------------- */}
                            </div>
                        </div>
                    ) : (
                        // ... Visualização normal (Mantida) ...
                        <>
                            <h2 className="text-lg font-bold text-foreground mb-4 border-b border-border pb-2">Description & Details</h2>
                            
                            <div className="space-y-6">
                                <div>
                                    <p className="text-foreground text-sm leading-relaxed whitespace-pre-wrap">{item.description || "No description defined."}</p>
                                </div>
                                <div className="grid grid-cols-2 gap-6 pt-2">
                                    <div>
                                        <h3 className="text-xs font-bold uppercase text-muted-foreground mb-1">Location</h3>
                                        <p className="text-foreground text-sm font-medium">{item.location || "Not defined"}</p>
                                    </div>
                                    <div>
                                        <h3 className="text-xs font-bold uppercase text-muted-foreground mb-1">Condition</h3>
                                        <p className="text-foreground text-sm font-medium">{item.condition || "Not defined"}</p>
                                    </div>
                                </div>
                            </div>
                        </>
                    )}
                </div>

                {/* 2. Rental History (Mantido) */}
                <div className="bg-card border border-border rounded-lg p-6 shadow-sm">
                    <div className="flex justify-between items-center mb-6">
                        <h2 className="text-xl font-bold flex items-center gap-2 text-foreground"><History className="text-primary"/> Rental History</h2>
                        <span className="text-xs bg-muted px-2 py-1 rounded text-muted-foreground font-medium">{rentals.length} Total</span>
                    </div>
                    
                    {rentals.length === 0 ? (
                        <div className="text-muted-foreground text-center py-10 bg-muted/10 rounded-lg border-2 border-dashed border-border text-sm">
                            <History className="w-8 h-8 mx-auto mb-2 opacity-50"/>
                            No rental history yet.
                        </div>
                    ) : (
                        <div className="space-y-3">
                            {rentals.slice(0, visibleRentals).map(rental => (
                                <div key={rental.id} className="flex justify-between items-center p-4 border border-border rounded-lg hover:bg-muted/30 transition-colors bg-background">
                                    <div>
                                        <p className="font-bold text-foreground">{rental.renterName}</p>
                                        <p className="text-xs text-muted-foreground flex items-center gap-1 mt-1">
                                            <Calendar size={12}/> {rental.startDate} - {rental.endDate}
                                        </p>
                                    </div>
                                    <div className="text-right">
                                        <p className="font-bold text-primary">€{rental.totalPrice.toFixed(2)}</p>
                                        <span className="text-[10px] uppercase font-bold bg-muted px-2 py-1 rounded text-muted-foreground">{rental.status}</span>
                                    </div>
                                </div>
                            ))}
                            {visibleRentals < rentals.length && (
                                <button onClick={() => setVisibleRentals(prev => prev + 3)} className="w-full py-2 mt-4 text-sm font-medium text-primary hover:bg-primary/5 rounded-lg border border-dashed border-primary/30 flex items-center justify-center gap-1 transition-colors">Load More <ChevronDown size={14}/></button>
                            )}
                        </div>
                    )}
                </div>

                {/* 3. Reviews (Mantido) */}
                <div className="bg-card border border-border rounded-lg p-6 shadow-sm">
                    <div className="flex justify-between items-center mb-6">
                        <h2 className="text-xl font-bold flex items-center gap-2 text-foreground"><Star className="text-yellow-500 fill-yellow-500"/> Reviews</h2>
                        <span className="text-xs bg-muted px-2 py-1 rounded text-muted-foreground font-medium">{reviewsList.length} Total</span>
                    </div>
                    
                    {reviewsList.length === 0 ? (
                        <div className="text-muted-foreground text-center py-10 bg-muted/10 rounded-lg border-2 border-dashed border-border text-sm">
                            <Star className="w-8 h-8 mx-auto mb-2 opacity-50"/>
                            No reviews yet.
                        </div>
                    ) : (
                        <div className="space-y-6">
                            {reviewsList.slice(0, visibleReviews).map(review => (
                                <div key={review.id} className="border-b border-border pb-4 last:border-0 last:pb-0">
                                    <div className="flex justify-between items-start mb-2">
                                        <div className="flex items-center gap-2">
                                            <div className="w-8 h-8 bg-primary/10 rounded-full flex items-center justify-center font-bold text-primary text-xs">{review.reviewerName.charAt(0)}</div>
                                            <div>
                                                <p className="font-semibold text-sm text-foreground">{review.reviewerName}</p>
                                                <p className="text-[10px] text-muted-foreground">{new Date(review.createdAt).toLocaleDateString()}</p>
                                            </div>
                                        </div>
                                        <div className="flex text-yellow-500">
                                            {[...Array(5)].map((_, i) => (
                                                <Star key={i} size={14} fill={i < review.rating ? "currentColor" : "none"} className={i < review.rating ? "" : "text-gray-300"} />
                                            ))}
                                        </div>
                                    </div>
                                    <p className="text-sm text-foreground/80 mt-2 pl-10 italic">"{review.comment}"</p>
                                </div>
                            ))}
                            {visibleReviews < reviewsList.length && (
                                <button onClick={() => setVisibleReviews(prev => prev + 3)} className="w-full py-2 mt-4 text-sm font-medium text-primary hover:bg-primary/5 rounded-lg border border-dashed border-primary/30 flex items-center justify-center gap-1 transition-colors">Load More <ChevronDown size={14}/></button>
                            )}
                        </div>
                    )}
                </div>

            </div>
        </div>
      </main>
      
      {/* --- MODAIS DE GESTÃO (RENDERIZADAS) --- */}
      
      {/* 1. Item Calendar Modal */}
      {isCalendarOpen && calendarItem && (
        <ItemCalendar 
            itemId={calendarItem.id} 
            itemName={calendarItem.name} 
            pricePerDay={calendarItem.pricePerDay} 
            onClose={() => setIsCalendarOpen(false)} 
        />
      )}
      
      {/* 2. Availability Manager Modal */}
      {isAvailabilityModalOpen && availabilityItem && (
        <AvailabilityManager 
            itemId={availabilityItem.id} 
            itemName={availabilityItem.name} 
            currentPeriods={availabilityPeriods} 
            onClose={() => setIsAvailabilityModalOpen(false)} 
            // handleSaveAvailability é o callback que vai chamar a API POST
            onSave={handleSaveAvailability} 
        />
      )}

      {/* 3. MODAL DE CONFIRMAÇÃO DE DELETE */}
      {showDeleteConfirm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-[100] p-4">
          <div className="bg-card border-2 border-destructive rounded-lg max-w-md w-full p-6 shadow-xl">
            <div className="flex items-start gap-4 mb-6">
              <div className="w-12 h-12 rounded-full bg-destructive/10 flex items-center justify-center flex-shrink-0">
                <AlertTriangle size={24} className="text-destructive" />
              </div>
              <div>
                <h3 className="text-xl font-bold text-foreground mb-2">Delete Item?</h3>
                <p className="text-sm text-muted-foreground">
                  Are you sure you want to delete <strong className="text-foreground">"{item.name}"</strong>? 
                  This action cannot be undone.
                </p>
              </div>
            </div>
            
            <div className="bg-muted/50 rounded-lg p-4 mb-6 border border-border">
              <div className="flex justify-between text-sm mb-2">
                <span className="text-muted-foreground">Total Rentals:</span>
                <span className="font-bold text-foreground">{item.totalRentals}</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Reviews:</span>
                <span className="font-bold text-foreground">{item.reviews}</span>
              </div>
            </div>
            
            <div className="flex gap-3">
              <button 
                onClick={() => setShowDeleteConfirm(false)}
                disabled={isDeleting}
                className="flex-1 py-2.5 px-4 border border-border bg-background rounded-lg font-medium hover:bg-muted transition-colors disabled:opacity-50"
              >
                Cancel
              </button>
              <button 
                onClick={handleDeleteItem}
                disabled={isDeleting}
                className="flex-1 py-2.5 px-4 bg-destructive text-destructive-foreground rounded-lg font-bold hover:bg-destructive/90 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
              >
                {isDeleting ? (
                  <>
                    <Loader2 size={18} className="animate-spin" />
                    Deleting...
                  </>
                ) : (
                  <>
                    <Trash2 size={18} />
                    Delete Permanently
                  </>
                )}
              </button>
            </div>
          </div>
        </div>
      )}
      
    </div>
  )
}