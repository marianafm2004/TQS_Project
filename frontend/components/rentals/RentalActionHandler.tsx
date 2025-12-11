"use client"

import React, { useState } from 'react'
import { Package, Truck, Undo2, CheckCircle, Star, ChevronDown, ChevronUp, Calendar, User, Euro } from 'lucide-react'
import { toast } from "sonner"

import DropOffModal from './DropOffModal'
import PickupModal from './PickupModal'
import ReturnModal from './ReturnModal'
import ReviewModal from './ReviewModal'

const API_URL = "http://localhost:8080/api/rentals"

interface RentalActionHandlerProps {
    rental: {
        id: number
        itemName: string
        status: string
        ownerId: number
        renterId: number
        renterName?: string
        startDate?: Date
        endDate?: Date
        totalPrice?: number
    }
    currentUserId: number
    onUpdate: () => void
}

export default function RentalActionHandler({ rental, currentUserId, onUpdate }: RentalActionHandlerProps) {
    const [modal, setModal] = useState<'DROP_OFF' | 'PICKUP' | 'RETURN' | 'REVIEW' | null>(null)
    const [isExpanded, setIsExpanded] = useState(false)

    const handleSuccess = (newStatus: string) => {
        toast.success(`Status updated to: ${newStatus}`)
        onUpdate()
        setModal(null)
    }

    const handleComplete = async () => {
        if (!confirm("Confirm rental completion?")) return
        try {
            const res = await fetch(`${API_URL}/${rental.id}/complete`, {
                method: 'POST',
                headers: { 'X-User-Id': String(currentUserId) }
            })
            if (res.ok) handleSuccess('COMPLETED')
            else toast.error("Failed to complete rental")
        } catch (e) { 
            console.error(e)
            toast.error("Error completing rental") 
        }
    }

    // Lógica de Ação Principal
    const isOwner = rental.ownerId === currentUserId
    const isRenter = rental.renterId === currentUserId
    let btn = null

    if (isOwner) {
        if (rental.status === 'CONFIRMED') 
            btn = { label: 'Drop Off Item', icon: Package, color: 'bg-primary', action: () => setModal('DROP_OFF') }
        else if (rental.status === 'RETURNED') 
            btn = { label: 'Complete Rental', icon: CheckCircle, color: 'bg-green-600', action: handleComplete }
    } 
    else if (isRenter) {
        if (rental.status === 'READY_FOR_PICKUP') 
            btn = { label: 'Pickup Item', icon: Truck, color: 'bg-primary', action: () => setModal('PICKUP') }
        else if (rental.status === 'ACTIVE') 
            btn = { label: 'Return Item', icon: Undo2, color: 'bg-orange-500', action: () => setModal('RETURN') }
        else if (rental.status === 'COMPLETED') 
            btn = { label: 'Leave Review', icon: Star, color: 'bg-yellow-500', action: () => setModal('REVIEW') }
    }

    // Status Badge Color
    const getStatusColor = (s: string) => {
        switch(s) {
            case 'CONFIRMED': return 'bg-green-100 text-green-800 border-green-200'
            case 'READY_FOR_PICKUP': return 'bg-blue-100 text-blue-800 border-blue-200'
            case 'ACTIVE': return 'bg-indigo-100 text-indigo-800 border-indigo-200'
            case 'RETURNED': return 'bg-orange-100 text-orange-800 border-orange-200'
            case 'COMPLETED': return 'bg-gray-100 text-gray-800 border-gray-200'
            default: return 'bg-muted text-muted-foreground border-border'
        }
    }

    return (
        <div className="border border-border rounded-lg bg-card overflow-hidden transition-all hover:shadow-md">
            {/* Header (Sempre visível) */}
            <div 
                className="p-4 flex items-center justify-between cursor-pointer hover:bg-muted/50 transition-colors"
                onClick={() => setIsExpanded(!isExpanded)}
            >
                <div className="flex items-center gap-3 overflow-hidden">
                    <div className={`w-2 h-12 rounded-full ${getStatusColor(rental.status).split(' ')[0]}`}></div>
                    <div>
                        <h3 className="font-bold text-foreground truncate">{rental.itemName}</h3>
                        <span className={`text-[10px] font-bold uppercase px-2 py-0.5 rounded border ${getStatusColor(rental.status)}`}>
                            {rental.status.replace(/_/g, ' ')}
                        </span>
                    </div>
                </div>
                <div className="flex items-center gap-2">
                    {/* Botão de Ação Rápida (se existir) */}
                    {btn && !isExpanded && (
                        <button 
                            onClick={(e) => { e.stopPropagation(); btn.action(); }} 
                            className={`hidden sm:flex items-center gap-1 px-3 py-1.5 rounded text-xs font-bold text-white shadow-sm hover:opacity-90 transition-opacity ${btn.color}`}
                        >
                            <btn.icon size={14} /> {btn.label}
                        </button>
                    )}
                    <button className="text-muted-foreground hover:text-foreground transition-colors">
                        {isExpanded ? <ChevronUp size={20} /> : <ChevronDown size={20} />}
                    </button>
                </div>
            </div>

            {/* Detalhes Expansíveis */}
            {isExpanded && (
                <div className="px-4 pb-4 pt-0 border-t border-border bg-muted/10 animate-in slide-in-from-top-2 duration-200">
                    <div className="grid grid-cols-2 gap-4 py-4 text-sm">
                        <div className="flex flex-col gap-1">
                            <span className="text-muted-foreground flex items-center gap-1 text-xs">
                                <User size={12}/> {isOwner ? 'Renter' : 'Owner'}
                            </span>
                            <span className="font-medium text-foreground">
                                {rental.renterName || `User ${rental.renterId}`}
                            </span>
                        </div>
                        <div className="flex flex-col gap-1">
                            <span className="text-muted-foreground flex items-center gap-1 text-xs">
                                <Euro size={12}/> Total Price
                            </span>
                            <span className="font-medium text-foreground">
                                €{rental.totalPrice?.toFixed(2) || '0.00'}
                            </span>
                        </div>
                        <div className="col-span-2 flex flex-col gap-1">
                            <span className="text-muted-foreground flex items-center gap-1 text-xs">
                                <Calendar size={12}/> Rental Period
                            </span>
                            <span className="font-medium text-foreground">
                                {rental.startDate ? new Date(rental.startDate).toLocaleDateString() : 'N/A'} - {rental.endDate ? new Date(rental.endDate).toLocaleDateString() : 'N/A'}
                            </span>
                        </div>
                    </div>

                    {/* Botão de Ação Principal (Expandido) */}
                    {btn ? (
                        <button 
                            onClick={btn.action} 
                            className={`w-full py-2.5 rounded-md font-bold text-white shadow-md hover:opacity-90 transition-all flex items-center justify-center gap-2 ${btn.color}`}
                        >
                            <btn.icon size={18} /> {btn.label}
                        </button>
                    ) : (
                        <div className="text-center text-xs text-muted-foreground py-2 italic bg-muted rounded">
                            No actions currently available
                        </div>
                    )}
                </div>
            )}

            {/* Modais */}
            {modal === 'DROP_OFF' && (
                <DropOffModal 
                    rentalId={rental.id} 
                    ownerId={currentUserId} 
                    itemName={rental.itemName} 
                    onSuccess={handleSuccess} 
                    onClose={() => setModal(null)} 
                />
            )}
            {modal === 'PICKUP' && (
                <PickupModal 
                    rentalId={rental.id} 
                    renterId={currentUserId} 
                    itemName={rental.itemName} 
                    onSuccess={handleSuccess} 
                    onClose={() => setModal(null)} 
                />
            )}
            {modal === 'RETURN' && (
                <ReturnModal 
                    rentalId={rental.id} 
                    renterId={currentUserId} 
                    itemName={rental.itemName} 
                    onSuccess={handleSuccess} 
                    onClose={() => setModal(null)} 
                />
            )}
            {modal === 'REVIEW' && (
                <ReviewModal 
                    rentalId={rental.id} 
                    renterId={currentUserId} 
                    itemName={rental.itemName} 
                    onSuccess={handleSuccess} 
                    onClose={() => setModal(null)} 
                />
            )}
        </div>
    )
}