"use client"

import { useState, useEffect } from "react"
import { X, User, MapPin, Star, Loader2, Euro, ShoppingBag } from "lucide-react"
import Image from "next/image"
import { useRouter } from "next/navigation";

interface ItemSummary {
    id: string;
    name: string;
    pricePerDay: number;
    image: string;
}

interface PublicOwnerData {
    id: number;
    fullName: string;
    location: string;
    memberSince: string;
    avgRating: number;
    ratingCount: number;
    verifiedOwner: boolean;
}

interface OwnerPublicProfileProps {
    ownerId: string;
    ownerName: string;
    onClose: () => void;
}

const API_BASE_URL = `${process.env.NEXT_PUBLIC_API_URL}/api`;

export default function OwnerPublicProfile({ ownerId, ownerName, onClose }: OwnerPublicProfileProps) {
    const router = useRouter();
    const [ownerData, setOwnerData] = useState<PublicOwnerData | null>(null);
    const [ownerItems, setOwnerItems] = useState<ItemSummary[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchPublicData = async () => {
            setIsLoading(true);
            setError(null);
            
            const viewerId = localStorage.getItem('userId');
            const headers = { 'X-User-Id': viewerId || '' }; 

            try {
                const [userRes, itemsRes] = await Promise.all([
                    fetch(`${API_BASE_URL}/users/${ownerId}`, { headers }),
                    
                    // CORREÇÃO: Usar o endpoint de Path Variable correto, como definido no ItemController.java
                    fetch(`${API_BASE_URL}/owners/${ownerId}/items`, { headers }) 
                ]);

                if (userRes.ok) {
                    const userData = await userRes.json();
                    setOwnerData({
                        id: userData.id,
                        fullName: userData.fullName,
                        location: userData.location || 'Location not provided',
                        memberSince: userData.createdAt, 
                        avgRating: userData.avgRating || 0,
                        ratingCount: userData.ratingCount || 0,
                        verifiedOwner: userData.verifiedOwner || false,
                    });
                } else {
                    setError("Failed to load owner profile details.");
                }

                if (itemsRes.ok) {
                    const itemsData = await itemsRes.json();
                    
                    // REMOVIDO O FILTRO MANUAL: O Backend já está a filtrar!
                    const mappedItems: ItemSummary[] = itemsData.map((item: any) => ({
                        id: item.id.toString(),
                        name: item.name,
                        pricePerDay: item.pricePerDay || 0,
                        image: item.imageUrls?.[0] || "/placeholder.svg",
                    })).filter((item: ItemSummary) => item.pricePerDay > 0); 
                    setOwnerItems(mappedItems);
                } else {
                    console.warn(`Failed to load owner items list. Response Status: ${itemsRes.status}`);
                }

            } catch (err) {
                console.error("Owner Profile Load Error:", err);
                setError("An unexpected error occurred during data fetching.");
            } finally {
                setIsLoading(false);
            }
        };

        fetchPublicData();
    }, [ownerId]);

    const formatDate = (dateString: string) => {
        if (!dateString) return 'N/A';
        const date = new Date(dateString);
        return date.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
    };
    
    const handleClose = (e: React.MouseEvent) => {
        e.stopPropagation();
        onClose();
    };
    
    const handleItemClick = (itemId: string) => {
        onClose();
        router.push(`/rentals/item/${itemId}`); 
    };


    if (isLoading) {
        return (
            <div className="fixed inset-0 bg-black/80 flex items-center justify-center z-[99999]">
                <Loader2 className="h-10 w-10 animate-spin text-primary" />
            </div>
        );
    }
    
    if (error && !ownerData) {
        return (
            <div className="fixed inset-0 bg-black/80 flex items-center justify-center z-[99999]" onClick={handleClose}>
                <div className="bg-card p-8 rounded-lg max-w-md w-full text-center">
                    <p className="text-destructive font-bold">{error}</p>
                    <button onClick={handleClose} className="mt-4 px-4 py-2 bg-primary text-primary-foreground rounded-lg">Close</button>
                </div>
            </div>
        );
    }

    const profile = ownerData || {
        fullName: ownerName, location: 'Unknown', memberSince: '', avgRating: 0, ratingCount: 0, verifiedOwner: false
    };


    return (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center z-[99999] p-4" onClick={handleClose}>
            <div 
                className="bg-card border border-border rounded-xl max-w-3xl w-full shadow-2xl max-h-[90vh] overflow-hidden flex flex-col"
                onClick={(e) => e.stopPropagation()}
            >
                {/* Header */}
                <div className="p-6 border-b border-border flex justify-between items-start bg-muted/30 sticky top-0 z-10">
                    <div>
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-primary rounded-full flex items-center justify-center text-primary-foreground text-xl font-bold uppercase">
                                {profile.fullName.charAt(0)}
                            </div>
                            <div>
                                <h2 className="text-2xl font-bold text-foreground">{profile.fullName}</h2>
                                <p className="text-sm text-muted-foreground flex items-center gap-1">
                                    <MapPin size={14} /> {profile.location}
                                </p>
                            </div>
                        </div>
                    </div>
                    <button onClick={handleClose} className="p-2 hover:bg-muted rounded-full transition-colors"><X size={20}/></button>
                </div>

                <div className="flex-1 overflow-y-auto p-6 space-y-8">
                    
                    {/* Owner Stats */}
                    <div className="grid grid-cols-3 gap-4 text-center border-b border-border pb-6">
                        <div>
                            <p className="text-3xl font-bold text-accent">{profile.avgRating.toFixed(1)}</p>
                            <p className="text-sm text-muted-foreground flex items-center justify-center gap-1"><Star size={14}/> Rating</p>
                        </div>
                        <div>
                            <p className="text-3xl font-bold text-foreground">{profile.ratingCount}</p>
                            <p className="text-sm text-muted-foreground">Reviews</p>
                        </div>
                        <div>
                            <p className="text-sm text-muted-foreground mt-3">Member Since</p>
                            <p className="font-bold text-foreground">{formatDate(profile.memberSince)}</p>
                        </div>
                    </div>

                    {/* Owner's Items List */}
                    <div className="space-y-4">
                        <h3 className="text-xl font-bold text-foreground flex items-center gap-2"><ShoppingBag size={20}/> All Listings ({ownerItems.length})</h3>
                        
                        {ownerItems.length === 0 ? (
                            <div className="p-6 text-center bg-muted/30 rounded-lg text-muted-foreground">
                                This owner currently has no other items listed.
                            </div>
                        ) : (
                            <div className="grid grid-cols-1 gap-4">
                                {ownerItems.map(item => (
                                    <div 
                                        key={item.id} 
                                        className="flex gap-4 p-3 border border-border rounded-lg bg-card hover:shadow-md transition-shadow cursor-pointer"
                                        onClick={() => handleItemClick(item.id)}
                                    >
                                        <div className="relative h-20 w-20 flex-shrink-0 rounded-md overflow-hidden bg-muted">
                                            <Image src={item.image} alt={item.name} fill className="object-cover" />
                                        </div>
                                        <div className="flex-1">
                                            <h4 className="font-bold text-foreground">{item.name}</h4>
                                            <p className="text-sm text-muted-foreground">
                                                <Euro size={14} className="inline"/> {item.pricePerDay.toFixed(2)} / day
                                            </p>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>

            </div>
        </div>
    );
}