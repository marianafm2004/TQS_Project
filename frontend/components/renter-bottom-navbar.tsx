"use client"

import { Home, Search, MessageSquare, Calendar } from "lucide-react" // Importar Calendar

interface RenterBottomNavbarProps {
  onNavigate: (section: string) => void
  currentSection?: string
}

export default function RenterBottomNavbar({ onNavigate, currentSection }: RenterBottomNavbarProps) {
  const isActive = (section: string) => currentSection === section;

  return (
    <nav className="fixed bottom-0 left-0 right-0 bg-primary text-primary-foreground shadow-lg border-t border-primary-foreground/20 z-40">
      <div className="container mx-auto px-4 py-3">
        <div className="flex items-center justify-around gap-4">
          
          {/* Home */}
          <button
            onClick={() => onNavigate("home")}
            className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
              isActive("home") ? "bg-primary-foreground/30" : "hover:bg-primary-foreground/20"
            }`}
            title="Main page"
          >
            <Home size={24} />
            <span className="text-xs font-medium">Home</span>
          </button>

          {/* Search */}
          <button
            onClick={() => onNavigate("search")}
            className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
              isActive("search") ? "bg-primary-foreground/30" : "hover:bg-primary-foreground/20"
            }`}
            title="Search items"
          >
            <Search size={24} />
            <span className="text-xs font-medium">Search</span>
          </button>

          {/* BOOKINGS (NOVO) */}
          <button
            onClick={() => onNavigate("bookings")}
            className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
              isActive("bookings") ? "bg-primary-foreground/30" : "hover:bg-primary-foreground/20"
            }`}
            title="My Bookings"
          >
            <Calendar size={24} />
            <span className="text-xs font-medium">Bookings</span>
          </button>

          {/* Messages */}
          <button
            onClick={() => onNavigate("messages")}
            className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
              isActive("messages") ? "bg-primary-foreground/30" : "hover:bg-primary-foreground/20"
            }`}
            title="View messages"
          >
            <MessageSquare size={24} />
            <span className="text-xs font-medium">Messages</span>
          </button>
        </div>
      </div>
    </nav>
  )
}