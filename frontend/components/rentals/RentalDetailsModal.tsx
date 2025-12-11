"use client"

import { useState, useEffect } from "react"
import { X, Calendar, User, CreditCard, Package, Undo2, MapPin, Loader2, Clock, CheckCircle } from "lucide-react"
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
        const res = await fetch(`http://localhost:8080/api/rentals/${rentalId}`, {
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

  // Helper to format timestamps to a readable date/time string
  const formatTime = (isoString: string | undefined | null) => {
      if (!isoString) return null;
      // Use client-side formatting (Portugal locale assumed)
      return new Date(isoString).toLocaleString('pt-PT', { 
          year: 'numeric', month: 'short', day: '2-digit', hour: '2-digit', minute: '2-digit' 
      });
  }

  // Define the stages for the timeline
  const timelineStages = [
      { 
          label: "Request Created", 
          time: details?.createdAt, 
          icon: Clock, 
          color: 'text-gray-500' 
      },
      { 
          label: "Owner Dropped Off", 
          time: details?.droppedOffAt, 
          icon: MapPin, 
          color: 'text-blue-600' 
      },
      { 
          label: "Renter Picked Up", 
          time: details?.pickedUpAt, 
          icon: Package, 
          color: 'text-green-600' 
      },
      { 
          label: "Renter Returned", 
          time: details?.returnedAt, 
          icon: Undo2, 
          color: 'text-orange-600' 
      },
      { 
          label: "Rental Completed", 
          time: details?.status === 'COMPLETED' ? details?.updatedAt : null, // Use updatedAt or final status date
          icon: CheckCircle, 
          color: 'text-gray-800' 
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
            <p className="text-muted-foreground text-sm mt-1">Status: <span className="font-bold text-primary uppercase">{details?.status}</span></p>
          </div>
          <button onClick={onClose} className="p-2 hover:bg-muted rounded-full transition-colors"><X size={20}/></button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-8">
          {loading ? (
             <div className="flex justify-center py-10"><Loader2 className="animate-spin text-primary w-8 h-8"/></div>
          ) : (
            <>
              {/* --- NEW: CUSTODY TIMELINE --- */}
              <div className="space-y-4">
                  <h3 className="text-sm font-bold text-muted-foreground uppercase flex items-center gap-2">
                    <Clock size={14}/> Custody Timeline
                  </h3>
                  <div className="relative pl-2">
                      <div className="absolute left-3 top-0 bottom-0 w-0.5 bg-border"></div>
                      
                      {timelineStages.map((stage, index) => {
                          const time = stage.time;
                          const isActive = !!time;
                          
                          return (
                              <div key={index} className="flex gap-4 mb-4 relative items-start">
                                  {/* DOT */}
                                  <div className={`w-3 h-3 rounded-full absolute -left-1.5 mt-1.5 ${isActive ? 'bg-primary border-4 border-white shadow-md' : 'bg-gray-300'}`}></div>
                                  
                                  {/* ICON & TEXT */}
                                  <div className="ml-4 pt-1">
                                      <div className="flex items-center gap-2">
                                          <stage.icon size={16} className={stage.color} />
                                          <p className={`font-medium text-sm ${isActive ? 'text-foreground' : 'text-muted-foreground'}`}>{stage.label}</p>
                                      </div>
                                      
                                      {time ? (
                                          <p className="text-xs text-muted-foreground">{formatTime(time)}</p>
                                      ) : (
                                          <p className="text-xs text-muted-foreground italic">Pending action...</p>
                                      )}
                                  </div>
                              </div>
                          );
                      })}
                  </div>
              </div>
              
              <div className="border-t border-border pt-6 space-y-8">
                
                {/* Item & Renter Info */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div classNamespace-y-3>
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
                      <p className="font-medium text-foreground">{details.startDate} <span className="text-muted-foreground">to</span> {details.endDate}</p>
                      <p className="text-xs text-muted-foreground mt-1">({details.daysRented} days)</p>
                   </div>
                   <div className="text-right">
                      <p className="text-xs text-muted-foreground mb-1 flex items-center gap-1 justify-end"><CreditCard size={12}/> Total Price</p>
                      <p className="text-2xl font-bold text-primary">€{details.totalPrice?.toFixed(2)}</p>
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