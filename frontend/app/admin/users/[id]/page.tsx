"use client"

import { useState, useEffect } from "react"
import { useParams, useRouter } from "next/navigation"
import Image from "next/image"
import { ArrowLeft, Mail, Phone, MapPin, Calendar, Shield, Ban, CheckCircle, Package, History, Euro, Star, Loader2 } from "lucide-react"
import AdminNavbar from "@/components/admin-navbar"
import { toast } from "sonner"

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`

export default function UserDetailsPage() {
  const params = useParams()
  const router = useRouter()
  // Garantir que userId é string
  const userId = Array.isArray(params.id) ? params.id[0] : params.id
  
  const [user, setUser] = useState<any>(null)
  const [activityData, setActivityData] = useState<any[]>([]) // Items ou Rentals
  const [loading, setLoading] = useState(true)
  const [isProcessing, setIsProcessing] = useState(false)
  const [currentAdmin, setCurrentAdmin] = useState<any>(null)

  useEffect(() => {
    const adminId = localStorage.getItem('userId')
    const role = localStorage.getItem('userRole')
    const email = localStorage.getItem('userEmail')

    if (!adminId || role !== 'ADMIN') {
        router.push('/login')
        return
    }

    setCurrentAdmin({ 
        id: adminId, 
        name: localStorage.getItem('userName') || 'Admin',
        email: email || ''
    })
    
    fetchUserDetails(adminId)
  }, [userId, router])

  const fetchUserDetails = async (adminId: string) => {
    setLoading(true)
    try {
        // 1. Buscar Detalhes do User
        const userRes = await fetch(`${API_BASE_URL}/admin/users/${userId}`, {
            headers: { 'X-User-Id': adminId }
        })
        
        if (!userRes.ok) throw new Error("User not found")
        const userData = await userRes.json()
        setUser(userData)

        // 2. Buscar Dados baseados no Role (Inventory ou Rentals)
        let activityRes;
        
        if (userData.role === 'OWNER') {
            activityRes = await fetch(`${API_BASE_URL}/admin/users/${userId}/inventory`, {
                headers: { 'X-User-Id': adminId }
            })
        } else {
            activityRes = await fetch(`${API_BASE_URL}/admin/users/${userId}/rentals`, {
                headers: { 'X-User-Id': adminId }
            })
        }

        if (activityRes.ok) {
            setActivityData(await activityRes.json())
        }

    } catch (e) {
        console.error(e)
        toast.error("Error loading user data")
    } finally {
        setLoading(false)
    }
  }

  const toggleStatus = async () => {
    if (!currentAdmin?.id || !user) return
    const newStatus = !user.active
    const actionText = newStatus ? "activate" : "suspend"

    if (!confirm(`Are you sure you want to ${actionText} this account?`)) return
    
    setIsProcessing(true)
    try {
        const res = await fetch(`${API_BASE_URL}/admin/users/${userId}/status`, {
            method: 'POST',
            headers: { 
                'Content-Type': 'application/json',
                'X-User-Id': currentAdmin.id 
            },
            body: JSON.stringify({ setActive: newStatus })
        })
        if (res.ok) {
            setUser({ ...user, active: newStatus })
            toast.success(`User ${actionText}d successfully`)
        } else {
            throw new Error("Failed")
        }
    } catch (e) { 
        toast.error("Error updating status") 
    } finally {
        setIsProcessing(false)
    }
  }

  if (loading) {
    return (
        <div className="min-h-screen flex items-center justify-center bg-background">
            <Loader2 className="animate-spin text-primary w-8 h-8" />
        </div>
    )
  }

  if (!user) return null

  return (
    <div className="min-h-screen bg-background pb-20">
      <AdminNavbar currentUser={currentAdmin} />
      
      <main className="container mx-auto p-6 pt-10">
        {/* Botão de Voltar */}
        <button 
            onClick={() => router.back()} 
            className="flex items-center gap-2 text-muted-foreground hover:text-foreground mb-8 transition-colors text-sm font-medium"
        >
            <ArrowLeft size={18} /> Back to Dashboard
        </button>

        {/* LAYOUT GRID: Sidebar (1/3) + Conteúdo (2/3) */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-8 items-start">
            
            {/* 1. CARTÃO DE PERFIL (Esquerda) - DESIGN CORRIGIDO */}
            <div className="lg:col-span-1 bg-card border border-border rounded-xl shadow-sm overflow-hidden sticky top-24">
                
                {/* REMOVIDO: O banner <div className="h-24..."></div> */}
                
                {/* Container principal com padding uniforme */}
                <div className="p-6">
                    
                    {/* Avatar (Bola) - Agora no fluxo normal, sem absolute positioning */}
                    <div className="w-20 h-20 bg-primary/10 rounded-full flex items-center justify-center text-3xl font-bold text-primary mb-4">
                        {user.fullName.charAt(0)}
                    </div>
                    
                    {/* Nome e Roles - Sem margem superior excessiva (mt-12 removido) */}
                    <div>
                        <h1 className="text-2xl font-bold text-foreground">{user.fullName}</h1>
                        <div className="flex flex-wrap items-center gap-2 mt-2">
                            {/* Role Badge */}
                            <span className={`text-xs px-2.5 py-0.5 rounded-full font-bold uppercase tracking-wide border ${
                                user.role === 'OWNER' ? 'bg-blue-50 text-blue-700 border-blue-200' : 
                                user.role === 'ADMIN' ? 'bg-purple-50 text-purple-700 border-purple-200' : 
                                'bg-orange-50 text-orange-700 border-orange-200'
                            }`}>
                                {user.role}
                            </span>
                            {/* Rating Badge */}
                            {user.avgRating > 0 && (
                                <span className="text-xs font-bold text-yellow-700 bg-yellow-50 border border-yellow-200 px-2 py-0.5 rounded-full flex items-center gap-1">
                                    <Star size={12} className="fill-yellow-500 text-yellow-500"/> {user.avgRating.toFixed(1)}
                                </span>
                            )}
                        </div>
                    </div>

                    {/* Detalhes de Contacto */}
                    <div className="mt-8 space-y-4 text-sm">
                        <div className="flex items-center gap-3 group">
                            <div className="p-2 bg-muted rounded-md group-hover:text-primary transition-colors"><Mail size={16} /></div>
                            <span className="text-foreground font-medium break-all">{user.email}</span>
                        </div>
                        <div className="flex items-center gap-3 group">
                            <div className="p-2 bg-muted rounded-md group-hover:text-primary transition-colors"><Phone size={16} /></div>
                            <span className="text-foreground">{user.phone || "No phone provided"}</span>
                        </div>
                        <div className="flex items-center gap-3 group">
                            <div className="p-2 bg-muted rounded-md group-hover:text-primary transition-colors"><MapPin size={16} /></div>
                            <span className="text-foreground">{user.location || "No location set"}</span>
                        </div>
                        <div className="flex items-center gap-3 group">
                            <div className="p-2 bg-muted rounded-md group-hover:text-primary transition-colors"><Calendar size={16} /></div>
                            <span>Member since {new Date(user.memberSince).toLocaleDateString()}</span>
                        </div>
                    </div>

                    {/* Rodapé com Ações */}
                    <div className="mt-8 pt-6 border-t border-border">
                        <div className="flex justify-between items-center mb-4 bg-muted/30 p-3 rounded-lg">
                            <span className="text-sm font-medium text-muted-foreground">Account Status</span>
                            {user.active ? (
                                <span className="flex items-center gap-1.5 text-xs bg-green-100 text-green-700 px-2.5 py-0.5 rounded-full font-bold border border-green-200">
                                    <div className="w-1.5 h-1.5 rounded-full bg-green-600 animate-pulse"/> Active
                                </span>
                            ) : (
                                <span className="text-xs bg-red-100 text-red-700 px-2.5 py-0.5 rounded-full font-bold border border-red-200">Suspended</span>
                            )}
                        </div>
                        
                        {user.role !== 'ADMIN' && (
                            <button 
                                onClick={toggleStatus}
                                disabled={isProcessing}
                                className={`w-full py-2.5 rounded-lg font-bold flex items-center justify-center gap-2 transition-all shadow-sm text-sm ${
                                    user.active 
                                    ? "bg-destructive text-destructive-foreground hover:bg-destructive/90"
                                    : "bg-green-600 text-white hover:bg-green-700"
                                }`}
                            >
                                {isProcessing ? <Loader2 className="animate-spin w-4 h-4"/> : user.active ? <Ban size={16}/> : <CheckCircle size={16}/>}
                                {user.active ? "Suspend Account" : "Activate Account"}
                            </button>
                        )}
                    </div>
                </div>
            </div>

            {/* 2. ÁREA DE ATIVIDADE (Direita) - Mantém-se igual ao que tinhas... */}
            <div className="lg:col-span-2 space-y-6">

                <div className="flex items-center justify-between">
                    <h2 className="text-xl font-bold flex items-center gap-2 text-foreground">
                        {user.role === 'OWNER' ? <><Package className="text-primary"/> Inventory Items</> : <><History className="text-primary"/> Rental History</>}
                    </h2>
                    <span className="text-xs font-medium text-muted-foreground bg-muted px-2 py-1 rounded">
                        {activityData.length} records
                    </span>
                </div>

                {activityData.length === 0 ? (
                    <div className="bg-muted/10 border-2 border-dashed border-border rounded-xl p-12 text-center flex flex-col items-center">
                        <div className="bg-muted/20 p-4 rounded-full mb-3">
                            {user.role === 'OWNER' ? <Package className="w-8 h-8 text-muted-foreground/50"/> : <History className="w-8 h-8 text-muted-foreground/50"/>}
                        </div>
                        <p className="text-muted-foreground font-medium">No activity records found for this user.</p>
                    </div>
                ) : (
                    <div className="grid gap-4">
                        {activityData.map((item: any) => (
                            <div key={item.id} className="bg-card border border-border p-4 rounded-lg shadow-sm hover:shadow-md transition-shadow flex gap-4 items-start">
                                {/* Imagem */}
                                <div className="w-24 h-24 bg-muted rounded-md relative overflow-hidden flex-shrink-0 border border-border/50">
                                    <Image 
                                        src={user.role === 'OWNER' ? (item.mainImageUrl || "/placeholder.svg") : (item.itemImageUrl || "/placeholder.svg")} 
                                        alt="Item" 
                                        fill 
                                        className="object-cover"
                                        onError={(e) => { (e.target as HTMLImageElement).src = "/placeholder.svg" }}
                                    />
                                </div>

                                {/* Detalhes */}
                                <div className="flex-1 min-w-0 flex flex-col justify-between h-24 py-1">
                                    <div>
                                        <div className="flex justify-between items-start mb-1">
                                            <h3 className="font-bold text-foreground truncate text-lg">
                                                {user.role === 'OWNER' ? item.name : item.itemName}
                                            </h3>
                                            
                                            {/* Badges de Status */}
                                            {user.role === 'RENTER' && (
                                                <span className={`text-[10px] px-2 py-0.5 rounded font-bold uppercase tracking-wide border ${
                                                    item.status === 'CONFIRMED' ? 'bg-green-50 text-green-700 border-green-200' :
                                                    item.status === 'RETURNED' ? 'bg-yellow-50 text-yellow-700 border-yellow-200' :
                                                    'bg-gray-50 text-gray-600 border-gray-200'
                                                }`}>
                                                    {item.status}
                                                </span>
                                            )}
                                            {user.role === 'OWNER' && (
                                                <span className={`text-[10px] px-2 py-0.5 rounded font-bold uppercase tracking-wide border ${
                                                    item.isAvailable ? 'bg-green-50 text-green-700 border-green-200' : 'bg-red-50 text-red-700 border-red-200'
                                                }`}>
                                                    {item.isAvailable ? 'Available' : 'Unavailable'}
                                                </span>
                                            )}
                                        </div>

                                        {/* Info Extra */}
                                        <p className="text-sm text-muted-foreground truncate">
                                            {user.role === 'OWNER' ? item.category : `Owner: ${item.ownerName}`}
                                        </p>
                                    </div>

                                    <div className="flex items-center gap-4 text-sm mt-auto">
                                        {user.role === 'RENTER' ? (
                                            <>
                                                <span className="flex items-center gap-1.5 bg-muted/40 px-2 py-1 rounded text-muted-foreground">
                                                    <Calendar size={14}/> {new Date(item.startDate).toLocaleDateString()}
                                                </span>
                                                <span className="flex items-center gap-1 font-bold text-primary">
                                                    <Euro size={14}/> {item.totalPrice?.toFixed(2)}
                                                </span>
                                            </>
                                        ) : (
                                            <>
                                                <span className="flex items-center gap-1 font-bold text-foreground">
                                                    <Euro size={14} className="text-primary"/> {item.pricePerDay}/day
                                                </span>
                                                <span className="flex items-center gap-1 text-yellow-600 font-medium ml-auto">
                                                    <Star size={14} className="fill-yellow-600"/> {item.avgRating?.toFixed(1)} ({item.ratingCount})
                                                </span>
                                            </>
                                        )}
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                )}
            </div>

        </div>
      </main>
    </div>
  )
}