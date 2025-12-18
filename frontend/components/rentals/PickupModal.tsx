"use client"

import React, { useState, useEffect } from 'react';
import { createPortal } from 'react-dom';
import { Loader2, Truck, X } from 'lucide-react';
import { toast } from "sonner";

const API_URL = `${process.env.NEXT_PUBLIC_API_URL}/api/rentals`;

interface PickupModalProps {
    rentalId: number;
    renterId: number;
    itemName: string;
    onSuccess: (newStatus: string) => void;
    onClose: () => void;
}

export default function PickupModal({ rentalId, renterId, itemName, onSuccess, onClose }: PickupModalProps) {
    const [confirm, setConfirm] = useState(false);
    const [loading, setLoading] = useState(false);
    const [mounted, setMounted] = useState(false);

    useEffect(() => {
        setMounted(true);
        document.body.style.overflow = 'hidden';
        return () => { document.body.style.overflow = 'unset'; };
    }, []);

    const handleSubmit = async () => {
        if (!confirm) {
            toast.error("Please confirm item condition.");
            return;
        }
        setLoading(true);
        try {
            const res = await fetch(`${API_URL}/${rentalId}/pickup`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'X-User-Id': String(renterId) },
                body: JSON.stringify({ confirmCondition: true, reportIssueNotes: null }),
            });

            if (!res.ok) throw new Error("Pickup failed");
            
            toast.success("Item picked up successfully!");
            onSuccess("ACTIVE");
            onClose();
        } catch (err) {
            toast.error("Error confirming pickup.");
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
                        <Truck className="text-primary"/> Pickup Item
                    </h2>
                    <button onClick={onClose} className="text-muted-foreground hover:text-foreground transition-colors">
                        <X size={20}/>
                    </button>
                </div>
                
                <p className="text-muted-foreground mb-6">
                    Confirm that you have picked up <strong>{itemName}</strong> and verified its condition against the drop-off photos?
                </p>
                
                <label className="flex items-center gap-3 p-4 border border-input rounded-lg cursor-pointer hover:bg-accent/50 transition-colors mb-6 bg-background">
                    <input 
                        type="checkbox" 
                        className="w-5 h-5 accent-primary cursor-pointer" 
                        checked={confirm} 
                        onChange={e => setConfirm(e.target.checked)} 
                    />
                    <span className="font-medium text-foreground">Yes, I confirm the item condition.</span>
                </label>

                <button 
                    onClick={handleSubmit} 
                    disabled={loading || !confirm} 
                    className="w-full py-3 bg-primary text-primary-foreground rounded-lg font-bold flex justify-center gap-2 hover:opacity-90 transition-opacity disabled:opacity-50"
                >
                    {loading ? <Loader2 className="animate-spin"/> : "Confirm Pickup"}
                </button>
            </div>
        </div>,
        document.body
    );
}