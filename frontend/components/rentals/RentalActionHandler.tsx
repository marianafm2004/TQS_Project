"use client"

import React, { useState } from 'react'
import { Package, Truck, Undo2, CheckCircle, Star, ChevronDown, ChevronUp, Calendar, User, Euro, Ban, Loader2 } from 'lucide-react'
import { toast } from "sonner"

import DropOffModal from './DropOffModal'
import PickupModal from './PickupModal'
import ReturnModal from './ReturnModal'
import ReviewModal from './ReviewModal'

const API_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/rentals`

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
    const [isCancelling, setIsCancelling] = useState(false)

    // --- LÓGICA PARTILHADA ---
    const isOwner = rental.ownerId === currentUserId
    const isRenter = rental.renterId === currentUserId
    
    // Regra: Botão de Cancelar só aparece se o status for PENDING ou CONFIRMED
    const canCancel = ['PENDING', 'CONFIRMED'].includes(rental.status)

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

    const handleCancel = async () => {
        if (!confirm("Tem a certeza que deseja cancelar este aluguer? Esta ação não pode ser desfeita.")) return

        setIsCancelling(true)
        try {
            const res = await fetch(`${API_URL}/${rental.id}/cancel`, {
                method: 'POST',
                headers: { 'X-User-Id': String(currentUserId) }
            })
            
            if (res.ok) {
                toast.success("Aluguer cancelado com sucesso")
                onUpdate()
            } else {
                const data = await res.json()
                toast.error(data.error || "Erro ao cancelar o aluguer")
            }
        } catch (e) {
            console.error(e)
            toast.error("Erro de comunicação ao cancelar")
        } finally {
            setIsCancelling(false)
        }
    }

    // Configuração do Botão de Ação Principal (Workflow)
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

    // Status Badge Color (Usado na versão Owner)
    const getStatusColor = (s: string) => {
        switch(s) {
            case 'CONFIRMED': return 'bg-green-100 text-green-800 border-green-200'
            case 'READY_FOR_PICKUP': return 'bg-blue-100 text-blue-800 border-blue-200'
            case 'ACTIVE': return 'bg-indigo-100 text-indigo-800 border-indigo-200'
            case 'RETURNED': return 'bg-orange-100 text-orange-800 border-orange-200'
            case 'COMPLETED': return 'bg-gray-100 text-gray-800 border-gray-200'
            case 'CANCELLED': return 'bg-red-100 text-red-800 border-red-200'
            default: return 'bg-muted text-muted-foreground border-border'
        }
    }

    // --- RENDERIZAÇÃO ---

    return (
        <>
            {/* ========================================================= */}
            {/* VISÃO DO OWNER (Layout Card Expansível Detalhado)          */}
            {/* ========================================================= */}
            {isOwner && (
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
                            {/* Botão de Ação Rápida (se existir e não estiver expandido) */}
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
                                        <User size={12}/> Renter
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

                            <div className="flex flex-col gap-2">
                                {/* Botão de Ação Principal (Expandido) */}
                                {btn && (
                                    <button 
                                        onClick={btn.action} 
                                        className={`w-full py-2.5 rounded-md font-bold text-white shadow-md hover:opacity-90 transition-all flex items-center justify-center gap-2 ${btn.color}`}
                                    >
                                        <btn.icon size={18} /> {btn.label}
                                    </button>
                                )}


                                {/* Botão de Cancelar (Secundário) */}
                                {canCancel && (
                                    <button 
                                        onClick={handleCancel}
                                        disabled={isCancelling}
                                        className="w-full py-2 rounded-md font-semibold text-red-600 border border-red-200 hover:bg-red-50 transition-all flex items-center justify-center gap-2 text-sm mt-1"
                                    >
                                        {isCancelling ? <Loader2 size={16} className="animate-spin"/> : <Ban size={16} />} 
                                        {isCancelling ? "Cancelling..." : "Cancel Rental"}
                                    </button>
                                )}
                            </div>
                        </div>
                    )}
                </div>
            )}

            {/* ========================================================= */}
            {/* VISÃO DO RENTER (Layout Minimalista, Só Botões)            */}
            {/* ========================================================= */}
            {isRenter && (
                <>
                    {/* Se não houver botões nem cancelar, não renderiza nada (layout limpo no histórico) */}
                    {(canCancel || btn) ? (
                        <div className="flex flex-wrap items-center gap-2 justify-end mt-2 sm:mt-0">
                            
                            {/* Botão de Cancelar (Apenas se permitido) */}
                            {canCancel && (
                                <button 
                                    onClick={handleCancel}
                                    disabled={isCancelling}
                                    className="px-6 py-3 rounded-md text-s font-semibold text-red-600 border border-red-200 hover:bg-red-50 transition-colors flex items-center gap-1.5 disabled:opacity-50"
                                >
                                    {isCancelling ? <Loader2 size={18} className="animate-spin"/> : <Ban size={18} />}
                                    Cancel
                                </button>
                            )}

                            {/* Botão de Workflow Principal (Pickup, Return, Review) */}
                            {btn && (
                                <button 
                                    onClick={btn.action} 
                                    className={`px-8 py-3 rounded-md text-xs font-bold text-white shadow-sm transition-opacity flex items-center gap- ${btn.color}`}
    >
                                    <btn.icon size={18} /> 
                                    {btn.label}
                                </button>
                            )}
                        </div>
                    ) : null}
                </>
            )}

            {/* Modais (Partilhados) */}
            {modal === 'DROP_OFF' && (
                <DropOffModal rentalId={rental.id} ownerId={currentUserId} itemName={rental.itemName} onSuccess={handleSuccess} onClose={() => setModal(null)} />
            )}
            {modal === 'PICKUP' && (
                <PickupModal rentalId={rental.id} renterId={currentUserId} itemName={rental.itemName} onSuccess={handleSuccess} onClose={() => setModal(null)} />
            )}
            {modal === 'RETURN' && (
                <ReturnModal rentalId={rental.id} renterId={currentUserId} itemName={rental.itemName} onSuccess={handleSuccess} onClose={() => setModal(null)} />
            )}
            {modal === 'REVIEW' && (
                <ReviewModal rentalId={rental.id} renterId={currentUserId} itemName={rental.itemName} onSuccess={handleSuccess} onClose={() => setModal(null)} />
            )}
        </>
    )
}