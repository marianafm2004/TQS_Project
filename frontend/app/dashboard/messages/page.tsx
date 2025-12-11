"use client"

import { useState, useEffect } from "react"
import { useRouter, useSearchParams } from "next/navigation"
import OwnerNavbar from "@/components/owner-navbar"
import MessagingSystem from "@/components/messaging-system"
import OwnerProfileView from "@/components/owner-profile-view" // IMPORTADO O COMPONENTE DE PERFIL

export default function OwnerMessagesPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  
  const [currentUser, setCurrentUser] = useState<any>(null)
  const [isProfileOpen, setIsProfileOpen] = useState(false) // NOVO ESTADO PARA A MODAL DE PERFIL
  
  // Auto-open conversation if passed via URL
  const conversationId = searchParams.get("conversationId")

  useEffect(() => {
    const userId = localStorage.getItem('userId')
    const userName = localStorage.getItem('userName')
    
    if (userId) {
        setCurrentUser({ name: userName || 'Owner', email: '' })
    } else {
        router.push('/login')
    }
  }, [router])

  if (!currentUser) return null

  return (
    <div className="flex flex-col h-screen bg-background">
      <OwnerNavbar 
        onNavigate={(section) => {
            if (section === "home") router.push("/dashboard")
            else if (section === "profile") setIsProfileOpen(true) // LOGICA PARA ABRIR O PERFIL
        }} 
        currentUser={currentUser} 
      />
      
      <main className="flex-1 container mx-auto p-4 pt-22 pb-24 h-full relative z-0">
        <div className="h-full rounded-lg overflow-hidden border border-border shadow-sm">
            <MessagingSystem initialConversationId={conversationId} />
        </div>
      </main>

      {/* RENDERIZAR O MODAL DE PERFIL */}
      {isProfileOpen && (
          <OwnerProfileView 
              onClose={() => setIsProfileOpen(false)} // FECHA A MODAL
          />
      )}
    </div>
  )
}