"use client"

import { useState, useEffect } from "react"
import { X, Calendar, User, CreditCard, Package, Undo2, MapPin, Loader2, Clock, CheckCircle, XCircle, AlertCircle } from "lucide-react"
import Image from "next/image"

interface RentalDetailsModalProps {
  rentalId: string | number
  onClose: () => void
}

export default function RentalDetailsModal({ rentalId, onClose }: RentalDetailsModalProps) {
  const [details, setDetails] = useState<any>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const fetchDetails = async () => {
      const userId = localStorage.getItem('userId')
      try {
        const res = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/rentals/${rentalId}`, {
          headers: { 'X-User-Id': String(userId) }
        })
        if (res.ok) {
          setDetails(await res.json())
        }
      } catch (e) { console.error(e) } 
      finally { setLoading(false) }
    }
    fetchDetails()
  }, [rentalId])

  if (!details && !loading) return null

  // Helper to format timestamps
  const formatTime = (isoString: string | undefined | null) => {
      if (!isoString) return null;
      return new Date(isoString).toLocaleString('pt-PT', { 
          year: 'numeric', month: 'short', day: '2-digit', hour: '2-digit', minute: '2-digit' 
      });
  }

  // --- LÓGICA DA TIMELINE (CORRIGIDA) ---
  const isCancelled = details?.status === 'CANCELLED';
  const isCompleted = details?.status === 'COMPLETED';

  const timelineStages = [
      { 
          label: "Request Created", 
          time: details?.createdAt, 
          icon: Clock, 
          color: 'text-indigo-600',
          // CORREÇÃO: Sempre ativo se o objeto details existe
          isActive: true 
      },
      { 
          label: "Owner Dropped Off", 
          time: details?.droppedOffAt, 
          icon: MapPin, 
          color: 'text-blue-600',
          // CORREÇÃO: Ativo se tiver data OU se o status já passou desta fase
          isActive: !!details?.droppedOffAt || ['PickedUp', 'Active', 'Returned', 'Completed'].includes(details?.status) 
      },
      { 
          label: "Renter Picked Up", 
          time: details?.pickedUpAt, 
          icon: Package, 
          color: 'text-green-600',
           // CORREÇÃO: Ativo se tiver data OU se status avançado
          isActive: !!details?.pickedUpAt || ['Active', 'Returned', 'Completed'].includes(details?.status)
      },
      { 
          label: "Renter Returned", 
          time: details?.returnedAt, 
          icon: Undo2, 
          color: 'text-orange-600',
          isActive: !!details?.returnedAt || ['Completed'].includes(details?.status)
      },
      { 
          label: isCancelled ? "Rental Cancelled" : "Rental Completed", 
          time: isCancelled 
                ? (details?.cancelledAt || details?.updatedAt) 
                : (isCompleted ? (details?.completedAt || details?.updatedAt) : null), 
          icon: isCancelled ? XCircle : CheckCircle, 
          color: isCancelled ? 'text-red-600' : 'text-emerald-700',
          // CORREÇÃO: Usa diretamente a variável boleana calculada em cima
          isActive: isCancelled || isCompleted
      },
  ];

  return (
    <div className="fixed inset-0 bg-background/80 backdrop-blur-sm flex items-center justify-center z-[99999] p-4 animate-in fade-in duration-200">
      <div className="bg-card border border-border rounded-xl shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-hidden flex flex-col">
        
        {/* Header */}
        <div className="p-6 border-b border-border flex justify-between items-start bg-muted/30">
          <div>
            <h2 className="text-2xl font-bold text-foreground flex items-center gap-2">
              Rental #{rentalId}
            </h2>
            <div className="flex items-center gap-2 mt-1">
                <span className="text-muted-foreground text-sm">Status:</span>
                <span className={`font-bold uppercase px-2 py-0.5 rounded text-xs border ${
                    isCancelled ? 'bg-red-50 text-red-600 border-red-200' : 
                    isCompleted ? 'bg-green-50 text-green-600 border-green-200' :
                    'bg-muted text-foreground border-border'
                }`}>
                    {details?.status}
                </span>
            </div>
          </div>
          <button onClick={onClose} className="p-2 hover:bg-muted rounded-full transition-colors"><X size={20}/></button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-8">
          {loading ? (
             <div className="flex justify-center py-10"><Loader2 className="animate-spin text-primary w-8 h-8"/></div>
          ) : (
            <>
              {/* --- CUSTODY TIMELINE --- */}
              <div className="space-y-4">
                  <h3 className="text-sm font-bold text-muted-foreground uppercase flex items-center gap-2">
                    <Clock size={14}/> Custody Timeline
                  </h3>
                  <div className="relative pl-2">
                      <div className="absolute left-3 top-0 bottom-0 w-0.5 bg-border"></div>
                      
                      {timelineStages.map((stage, index) => {
                          const time = stage.time;
                          // AQUI ESTA O TRUQUE: Usamos a lógica explicita do estágio
                          const isActive = stage.isActive; 
                          const isCancellationStep = stage.label === "Rental Cancelled";

                          return (
                              <div key={index} className="flex gap-4 mb-4 relative items-start">
                                  {/* DOT */}
                                  <div className={`w-3 h-3 rounded-full absolute -left-1.5 mt-1.5 
                                      ${isActive 
                                          ? (isCancellationStep ? 'bg-red-500 border-4 border-white shadow-md' : 'bg-primary border-4 border-white shadow-md') 
                                          : 'bg-gray-300'
                                      }`}>
                                  </div>
                                  
                                  {/* ICON & TEXT */}
                                  <div className="ml-4 pt-1">
                                      <div className="flex items-center gap-2">
                                          <stage.icon size={16} className={isActive ? stage.color : 'text-gray-300'} />
                                          <p className={`font-medium text-sm ${isActive ? (isCancellationStep ? 'text-red-600' : 'text-foreground') : 'text-muted-foreground'}`}>
                                              {stage.label}
                                          </p>
                                      </div>
                                      
                                      {/* DATA ou MENSAGEM */}
                                      {time ? (
                                          <p className="text-xs text-muted-foreground">{formatTime(time)}</p>
                                      ) : (
                                          <p className="text-xs text-muted-foreground italic opacity-50">
                                              {/* Se estiver Ativo mas sem Data (culpa do backend), mostramos "-" em vez de pending */}
                                              {isActive ? (isCancelled ? 'Skipped' : '-') : 'Pending action...'}
                                          </p>
                                      )}
                                  </div>
                              </div>
                          );
                      })}
                  </div>
              </div>

              {/* --- Cancelled Warning --- */}
              {isCancelled && (
                    <div className="mt-4 bg-red-50 border border-red-100 p-4 rounded-lg flex items-start gap-3 animate-in slide-in-from-left-2">
                        <AlertCircle className="text-red-600 shrink-0 mt-0.5" size={18} />
                        <div>
                            <p className="text-sm font-bold text-red-800">Rental was cancelled</p>
                            <p className="text-xs text-red-600 mt-1">
                                This rental process was terminated before completion. 
                                {details.cancelledBy ? ` Cancelled by user ID: ${details.cancelledBy}` : ''}
                            </p>
                        </div>
                    </div>
              )}
              
              <div className="border-t border-border pt-6 space-y-8">
                
                {/* Item & Renter Info */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div className="space-y-3">
                      <h3 className="text-sm font-bold text-muted-foreground uppercase flex items-center gap-2"><Package size={14}/> Item Details</h3>
                      <div className="bg-muted/30 p-3 rounded-lg border border-border">
                          <p className="font-bold text-foreground">{details.itemName}</p>
                          <p className="text-xs text-muted-foreground line-clamp-2">{details.itemDescription}</p>
                      </div>
                  </div>
                  <div className="space-y-3">
                      <h3 className="text-sm font-bold text-muted-foreground uppercase flex items-center gap-2"><User size={14}/> Renter Info</h3>
                      <div className="bg-muted/30 p-3 rounded-lg border border-border">
                          <p className="font-bold text-foreground">{details.renterName}</p>
                          <p className="text-xs text-muted-foreground">{details.renterEmail || "Email not public"}</p>
                      </div>
                  </div>
                </div>

                {/* Dates & Price */}
                <div className="grid grid-cols-2 gap-4 border-b border-border pb-4">
                   <div>
                      <p className="text-xs text-muted-foreground mb-1 flex items-center gap-1"><Calendar size={12}/> Dates Reserved</p>
                      <p className="font-medium text-foreground">{formatTime(details.startDate)} <span className="text-muted-foreground">to</span> {formatTime(details.endDate)}</p>
                   </div>
                   <div className="text-right">
                      <p className="text-xs text-muted-foreground mb-1 flex items-center gap-1 justify-end"><CreditCard size={12}/> Total Price</p>
                      <p className={`text-2xl font-bold ${isCancelled ? 'text-muted-foreground line-through decoration-red-500/50' : 'text-primary'}`}>
                        €{details.totalPrice?.toFixed(2)}
                      </p>
                   </div>
                </div>

                {/* LOGISTICS: Drop-off Info */}
                {(details.pickupInstructions || (details.ownerHandoverProofImages && details.ownerHandoverProofImages.length > 0)) && (
                    <div className="space-y-3">
                        <h3 className="text-sm font-bold text-blue-600 uppercase flex items-center gap-2">
                          <MapPin size={14}/> Drop-off Details (Owner)
                        </h3>
                        <div className="bg-blue-50/50 p-4 rounded-lg border border-blue-100 space-y-3">
                            {details.pickupInstructions && (
                                <div>
                                    <p className="text-xs font-bold text-blue-800 uppercase mb-1">Instructions</p>
                                    <p className="text-sm text-foreground whitespace-pre-wrap">{details.pickupInstructions}</p>
                                </div>
                            )}
                            
                            {details.ownerHandoverProofImages?.length > 0 && (
                                <div>
                                    <p className="text-xs font-bold text-blue-800 uppercase mb-2">Proof Photos</p>
                                    <div className="flex gap-2 overflow-x-auto">
                                        {details.ownerHandoverProofImages.map((url: string, i: number) => (
                                            <div key={i} className="relative h-20 w-20 flex-shrink-0 rounded-md overflow-hidden border border-blue-200">
                                                <Image src={url} alt="Drop-off proof" fill className="object-cover" />
                                            </div>
                                        ))}
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                )}

                {/* LOGISTICS: Return Info */}
                {(details.returnNotes || (details.renterReturnProofImages && details.renterReturnProofImages.length > 0)) && (
                    <div className="space-y-3">
                        <h3 className="text-sm font-bold text-orange-600 uppercase flex items-center gap-2">
                          <Undo2 size={14}/> Return Details (Renter)
                        </h3>
                        <div className="bg-orange-50/50 p-4 rounded-lg border border-orange-100 space-y-3">
                            {details.returnNotes && (
                                <div>
                                    <p className="text-xs font-bold text-orange-800 uppercase mb-1">Notes</p>
                                    <p className="text-sm text-foreground whitespace-pre-wrap">{details.returnNotes}</p>
                                </div>
                            )}
                            
                            {details.renterReturnProofImages?.length > 0 && (
                                <div>
                                    <p className="text-xs font-bold text-orange-800 uppercase mb-2">Proof Photos</p>
                                    <div className="flex gap-2 overflow-x-auto">
                                        {details.renterReturnProofImages.map((url: string, i: number) => (
                                            <div key={i} className="relative h-20 w-20 flex-shrink-0 rounded-md overflow-hidden border border-orange-200">
                                                <Image src={url} alt="Return proof" fill className="object-cover" />
                                            </div>
                                        ))}
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                )}
              </div>
              
            </>
          )}
        </div>
      </div>
    </div>
  )
}