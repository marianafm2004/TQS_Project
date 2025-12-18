"use client"

import React, { useState, useEffect } from 'react';
import { createPortal } from 'react-dom';
import { Loader2, Package, X, Plus, Trash2, Image as ImageIcon } from 'lucide-react';
import { toast } from "sonner";

const API_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/rentals`;

interface DropOffModalProps {
    rentalId: number;
    ownerId: number;
    itemName: string;
    onSuccess: (newStatus: string) => void;
    onClose: () => void;
}

export default function DropOffModal({ rentalId, ownerId, itemName, onSuccess, onClose }: DropOffModalProps) {
    const [instructions, setInstructions] = useState('');
    const [photoUrlInput, setPhotoUrlInput] = useState('');
    const [photos, setPhotos] = useState<string[]>([]);
    const [loading, setLoading] = useState(false);
    const [mounted, setMounted] = useState(false);

    useEffect(() => {
        setMounted(true);
        document.body.style.overflow = 'hidden';
        return () => { document.body.style.overflow = 'unset'; };
    }, []);

    const handleAddPhoto = (e?: React.MouseEvent | React.KeyboardEvent) => {
        if (e) e.preventDefault(); // IMPEDE RELOAD DA PÁGINA

        if (!photoUrlInput.trim()) {
            toast.error("Please enter an image URL.");
            return;
        }
        if (!photoUrlInput.startsWith('http')) {
            toast.error("URL must start with http:// or https://");
            return;
        }
        
        // Adiciona à lista
        setPhotos(prev => [...prev, photoUrlInput]);
        setPhotoUrlInput(''); // Limpa o input
    };

    const handleRemovePhoto = (idx: number) => {
        setPhotos(photos.filter((_, i) => i !== idx));
    };

    const handleSubmit = async () => {
        if (!instructions.trim()) {
            toast.error("Pickup instructions are required.");
            return;
        }
        if (photos.length === 0) {
            toast.error("At least one proof photo is required.");
            return;
        }

        setLoading(true);
        try {
            const res = await fetch(`${API_URL}/${rentalId}/drop-off`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'X-User-Id': String(ownerId) },
                body: JSON.stringify({
                    pickupInstructions: instructions,
                    proofImageUrls: photos
                }),
            });

            if (!res.ok) throw new Error("Drop-off failed");
            
            toast.success("Item dropped off successfully!");
            onSuccess("READY_FOR_PICKUP");
            onClose();
        } catch (err) {
            toast.error("Error processing drop-off.");
        } finally {
            setLoading(false);
        }
    };

    if (!mounted) return null;

    return createPortal(
        <div className="fixed inset-0 bg-background/80 backdrop-blur-sm flex justify-center items-center z-[99999] p-4 animate-in fade-in duration-200">
            <div className="bg-card border border-border p-6 rounded-lg shadow-2xl w-full max-w-md relative">
                <div className="flex justify-between items-center mb-4 border-b border-border pb-3">
                    <h2 className="text-xl font-bold flex gap-2 text-foreground">
                        <Package className="text-primary"/> Drop-off Item
                    </h2>
                    <button onClick={onClose} className="text-muted-foreground hover:text-foreground transition-colors">
                        <X size={20}/>
                    </button>
                </div>
                
                <div className="space-y-4">
                    <div>
                        <label className="text-sm font-medium text-foreground">Pickup Instructions for Renter</label>
                        <textarea 
                            className="w-full bg-background border border-input p-2 rounded mt-1 text-foreground focus:ring-2 focus:ring-primary outline-none placeholder:text-muted-foreground" 
                            rows={3} 
                            placeholder="Ex: Left in Locker #3, code 1234..." 
                            value={instructions} 
                            onChange={e => setInstructions(e.target.value)} 
                        />
                    </div>

                    {/* PHOTO INPUT SECTION */}
                    <div>
                        <label className="text-sm font-medium text-foreground block mb-2">Proof Photos</label>
                        <div className="flex gap-2 mb-2">
                            <input 
                                type="text" 
                                className="flex-1 bg-background border border-input p-2 rounded text-sm focus:ring-2 focus:ring-primary outline-none text-foreground placeholder:text-muted-foreground" 
                                placeholder="Paste image URL (http://...)" 
                                value={photoUrlInput} 
                                onChange={e => setPhotoUrlInput(e.target.value)}
                                onKeyDown={(e) => {
                                    if (e.key === 'Enter') {
                                        e.preventDefault(); // Impede submit do form
                                        handleAddPhoto();
                                    }
                                }}
                            />
                            <button 
                                type="button" // IMPORTANTE: Tipo botão para não submeter form
                                onClick={handleAddPhoto} 
                                className="bg-secondary text-secondary-foreground p-2 rounded hover:bg-secondary/80 transition-colors border border-border"
                            >
                                <Plus size={18}/>
                            </button>
                        </div>

                        {/* Lista de Fotos */}
                        {photos.length > 0 ? (
                            <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-hide">
                                {photos.map((url, idx) => (
                                    <div key={idx} className="relative w-20 h-20 flex-shrink-0 group border border-border rounded-md overflow-hidden bg-muted">
                                        <img src={url} alt={`Proof ${idx}`} className="w-full h-full object-cover"/>
                                        <button 
                                            type="button"
                                            onClick={() => handleRemovePhoto(idx)} 
                                            className="absolute top-1 right-1 bg-destructive text-destructive-foreground rounded-full p-1 opacity-0 group-hover:opacity-100 transition-opacity"
                                        >
                                            <Trash2 size={12}/>
                                        </button>
                                    </div>
                                ))}
                            </div>
                        ) : (
                            <div className="text-center p-6 border-2 border-dashed border-border rounded-lg text-muted-foreground text-xs flex flex-col items-center justify-center bg-muted/20">
                                <ImageIcon className="w-8 h-8 mb-2 opacity-50"/>
                                <p>No photos added</p>
                                <p className="opacity-70">Add at least one proof photo</p>
                            </div>
                        )}
                    </div>

                    <button 
                        onClick={handleSubmit} 
                        disabled={loading} 
                        className="w-full py-3 bg-primary text-primary-foreground rounded-lg font-bold flex justify-center gap-2 hover:opacity-90 transition-opacity disabled:opacity-50"
                    >
                        {loading ? <Loader2 className="animate-spin"/> : "Confirm Drop-off"}
                    </button>
                </div>
            </div>
        </div>,
        document.body
    );
}