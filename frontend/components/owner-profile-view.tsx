"use client"

import { useState, useEffect } from "react"
import { useRouter } from "next/navigation"
import { User, Mail, Phone, MapPin, Shield, Save, Edit2, X, Loader2, Star } from "lucide-react"

interface OwnerProfileData {
  id: number
  fullName: string
  email: string
  phone: string
  location: string
  bio: string
  memberSince: string
  avgRating: number
  ratingCount: number
  role: string
  verifiedOwner: boolean
  notificationsEnabled: boolean
}

interface OwnerProfileViewProps {
  onClose: () => void
}

export default function OwnerProfileView({ onClose }: OwnerProfileViewProps) {
  const router = useRouter()
  
  const [profile, setProfile] = useState<OwnerProfileData | null>(null)
  const [isEditing, setIsEditing] = useState(false)
  const [isSaving, setIsSaving] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  
  const [editData, setEditData] = useState({
    fullName: "",
    phone: "",
    location: "",
    bio: "",
    notificationsEnabled: false
  })
  
  const [activeTab, setActiveTab] = useState<"profile" | "settings">("profile")

  useEffect(() => {
    fetchProfile()
  }, [])

  const fetchProfile = async () => {
    const userId = localStorage.getItem('userId')
    if (!userId) {
      setError('User not logged in')
      setIsLoading(false)
      return
    }

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/users/${userId}`)
      
      if (!response.ok) {
        throw new Error('Failed to fetch profile')
      }

      const data = await response.json()
      setProfile(data)
      setEditData({
        fullName: data.fullName || '',
        phone: data.phone || '',
        location: data.location || '',
        bio: data.bio || '',
        notificationsEnabled: data.notificationsEnabled || false
      })
    } catch (err: any) {
      console.error('Error fetching profile:', err)
      setError(err.message || 'Failed to load profile')
    } finally {
      setIsLoading(false)
    }
  }

  const handleSaveChanges = async () => {
    if (!profile) return

    setIsSaving(true)
    setError(null)

    try {
      const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/users/${profile.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'X-User-Id': profile.id.toString()
        },
        body: JSON.stringify(editData)
      })

      if (!response.ok) {
        const errorText = await response.text()
        throw new Error(errorText || 'Failed to update profile')
      }

      const updatedProfile = await response.json()
      setProfile(updatedProfile)
      
      localStorage.setItem('userName', updatedProfile.fullName)
      
      setIsEditing(false)
      alert('Profile updated successfully!')
    } catch (err: any) {
      console.error('Error updating profile:', err)
      setError(err.message || 'Failed to update profile')
    } finally {
      setIsSaving(false)
    }
  }

  const handleEditChange = (field: string, value: any) => {
    setEditData({ ...editData, [field]: value })
  }

  const formatDate = (dateString: string) => {
    const date = new Date(dateString)
    return date.toLocaleDateString('en-US', { 
      month: 'long', 
      year: 'numeric' 
    })
  }

  if (isLoading) {
    return (
      <div className="fixed inset-0 bg-black/80 backdrop-blur-sm flex items-center justify-center z-[99999]"> 
        <div className="bg-card rounded-lg p-8 flex items-center gap-3 animate-in fade-in zoom-in-95">
          <Loader2 className="animate-spin text-primary" size={24} />
          <span className="text-foreground font-medium">Loading profile...</span>
        </div>
      </div>
    )
  }

  if (error && !profile) {
    return (
      <div className="fixed inset-0 bg-black/80 backdrop-blur-sm flex items-center justify-center z-[99999] p-4">
        <div className="bg-card rounded-lg p-8 max-w-md w-full text-center shadow-2xl animate-in fade-in zoom-in-95 border border-border">
          <div className="text-destructive mb-4">
            <X size={48} className="mx-auto mb-2" />
            <p className="font-semibold">{error}</p>
          </div>
          <button
            onClick={onClose}
            className="px-6 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 transition-opacity font-medium"
          >
            Close
          </button>
        </div>
      </div>
    )
  }

  if (!profile) return null

  return (
    // Fundo com backdrop-blur para "compor a cena"
    <div 
      className="fixed inset-0 bg-black/80 backdrop-blur-sm flex items-center justify-center z-[99999] p-4 animate-in fade-in duration-200" 
      onClick={onClose}
    >
      <div 
        className="bg-card border border-border rounded-xl max-w-3xl w-full shadow-2xl max-h-[90vh] overflow-y-auto animate-in zoom-in-95 duration-200"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header com X melhorado */}
        <div className="sticky top-0 bg-gradient-to-r from-primary to-accent p-6 flex items-center justify-between z-10 shadow-md">
          <div className="text-white">
            <h2 className="text-3xl font-bold tracking-tight">Owner Profile</h2>
            <p className="text-primary-foreground/90 font-medium">Manage your profile and settings</p>
          </div>
          <button
            onClick={onClose}
            className="p-2 bg-white/10 hover:bg-white/20 active:scale-95 rounded-full transition-all duration-200 text-white shadow-sm border border-white/10"
            aria-label="Close"
          >
            <X size={24} strokeWidth={2.5} />
          </button>
        </div>

        {/* Tabs */}
        <div className="flex border-b border-border bg-secondary/30">
          <button
            type="button"
            onClick={() => setActiveTab("profile")}
            className={`flex-1 py-4 px-6 font-medium transition-all ${
              activeTab === "profile"
                ? "text-primary border-b-2 border-primary bg-background/50"
                : "text-muted-foreground hover:text-foreground hover:bg-secondary/50"
            }`}
          >
            Profile
          </button>
          
          <button
            type="button"
            onClick={() => setActiveTab("settings")}
            className={`flex-1 py-4 px-6 font-medium transition-all ${
              activeTab === "settings"
                ? "text-primary border-b-2 border-primary bg-background/50"
                : "text-muted-foreground hover:text-foreground hover:bg-secondary/50"
            }`}
          >
            Settings
          </button>
        </div>

        <div className="p-8">
          {error && (
            <div className="mb-6 p-4 bg-destructive/10 border border-destructive/20 rounded-lg text-destructive text-sm font-medium flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-destructive flex-shrink-0" />
              {error}
            </div>
          )}

          {/* Profile Tab */}
          {activeTab === "profile" && (
            <div className="space-y-6 animate-in slide-in-from-left-2 duration-300">
              <div className="flex items-start justify-between p-6 bg-secondary/30 rounded-xl border border-border">
                <div>
                  <h3 className="text-2xl font-bold text-foreground mb-2">{profile.fullName}</h3>
                  {profile.ratingCount > 0 ? (
                    <div className="flex items-center gap-2 mb-3">
                      <span className="text-2xl font-bold text-accent flex items-center">
                        {profile.avgRating.toFixed(1)}
                        <Star size={20} className="ml-1 fill-accent text-accent" />
                      </span>
                      <span className="text-muted-foreground text-sm font-medium">({profile.ratingCount} reviews)</span>
                    </div>
                  ) : (
                    <p className="text-muted-foreground mb-3 italic">No reviews yet</p>
                  )}
                  {profile.verifiedOwner && (
                    <div className="flex items-center gap-2 text-green-600 bg-green-50 dark:bg-green-900/20 px-3 py-1 rounded-full w-fit">
                      <Shield size={16} />
                      <span className="text-sm font-bold">Verified Owner</span>
                    </div>
                  )}
                </div>
                {!isEditing && (
                  <button
                    type="button"
                    onClick={() => setIsEditing(true)}
                    className="px-4 py-2 bg-primary text-primary-foreground rounded-lg hover:opacity-90 active:scale-95 transition-all flex items-center gap-2 shadow-sm font-medium"
                  >
                    <Edit2 size={18} />
                    Edit Profile
                  </button>
                )}
              </div>

              {isEditing ? (
                <div className="space-y-5 animate-in fade-in duration-300">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                    <div>
                        <label className="block text-sm font-medium text-foreground mb-2">Full Name</label>
                        <input
                        type="text"
                        value={editData.fullName}
                        onChange={(e) => handleEditChange("fullName", e.target.value)}
                        className="w-full px-4 py-2.5 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary/50 transition-shadow"
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium text-foreground mb-2">
                        Email
                        <span className="text-xs text-muted-foreground ml-2">(read-only)</span>
                        </label>
                        <input
                        type="email"
                        value={profile.email}
                        disabled
                        className="w-full px-4 py-2.5 rounded-lg border border-border bg-muted/50 text-muted-foreground cursor-not-allowed"
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium text-foreground mb-2">Phone</label>
                        <input
                        type="tel"
                        value={editData.phone}
                        onChange={(e) => handleEditChange("phone", e.target.value)}
                        className="w-full px-4 py-2.5 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary/50 transition-shadow"
                        placeholder="+1 (555) 123-4567"
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium text-foreground mb-2">Location</label>
                        <input
                        type="text"
                        value={editData.location}
                        onChange={(e) => handleEditChange("location", e.target.value)}
                        className="w-full px-4 py-2.5 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary/50 transition-shadow"
                        placeholder="City, Country"
                        />
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-foreground mb-2">Bio</label>
                    <textarea
                      value={editData.bio}
                      onChange={(e) => handleEditChange("bio", e.target.value)}
                      className="w-full px-4 py-2.5 rounded-lg border border-border bg-background text-foreground focus:outline-none focus:ring-2 focus:ring-primary/50 resize-none transition-shadow"
                      rows={4}
                      placeholder="Tell us about yourself and your items..."
                    />
                  </div>
                  <div className="flex gap-3 pt-4 border-t border-border">
                    <button
                      type="button"
                      onClick={() => {
                        setEditData({
                          fullName: profile.fullName || '',
                          phone: profile.phone || '',
                          location: profile.location || '',
                          bio: profile.bio || '',
                          notificationsEnabled: profile.notificationsEnabled
                        })
                        setIsEditing(false)
                        setError(null)
                      }}
                      disabled={isSaving}
                      className="flex-1 py-2.5 px-4 border border-border text-foreground rounded-lg hover:bg-muted active:scale-95 transition-all disabled:opacity-50 font-medium"
                    >
                      Cancel
                    </button>
                    <button
                      type="button"
                      onClick={handleSaveChanges}
                      disabled={isSaving}
                      className="flex-1 py-2.5 px-4 bg-primary text-primary-foreground rounded-lg hover:opacity-90 active:scale-95 transition-all flex items-center justify-center gap-2 disabled:opacity-50 font-medium shadow-sm"
                    >
                      {isSaving ? (
                        <>
                          <Loader2 size={18} className="animate-spin" />
                          Saving...
                        </>
                      ) : (
                        <>
                          <Save size={18} />
                          Save Changes
                        </>
                      )}
                    </button>
                  </div>
                </div>
              ) : (
                <div className="animate-in fade-in duration-300">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div className="flex items-start gap-4 p-4 rounded-lg hover:bg-secondary/30 transition-colors">
                      <div className="p-2 bg-primary/10 rounded-full text-primary">
                        <Mail size={20} />
                      </div>
                      <div>
                        <p className="text-sm font-medium text-muted-foreground">Email</p>
                        <p className="text-foreground font-semibold">{profile.email}</p>
                      </div>
                    </div>
                    <div className="flex items-start gap-4 p-4 rounded-lg hover:bg-secondary/30 transition-colors">
                      <div className="p-2 bg-primary/10 rounded-full text-primary">
                        <Phone size={20} />
                      </div>
                      <div>
                        <p className="text-sm font-medium text-muted-foreground">Phone</p>
                        <p className="text-foreground font-semibold">{profile.phone || 'Not provided'}</p>
                      </div>
                    </div>
                    <div className="flex items-start gap-4 p-4 rounded-lg hover:bg-secondary/30 transition-colors">
                      <div className="p-2 bg-primary/10 rounded-full text-primary">
                        <MapPin size={20} />
                      </div>
                      <div>
                        <p className="text-sm font-medium text-muted-foreground">Location</p>
                        <p className="text-foreground font-semibold">{profile.location || 'Not provided'}</p>
                      </div>
                    </div>
                    <div className="flex items-start gap-4 p-4 rounded-lg hover:bg-secondary/30 transition-colors">
                      <div className="p-2 bg-primary/10 rounded-full text-primary">
                         <User size={20} />
                      </div>
                      <div>
                        <p className="text-sm font-medium text-muted-foreground">Member Since</p>
                        <p className="text-foreground font-semibold">{formatDate(profile.memberSince)}</p>
                      </div>
                    </div>
                  </div>

                  {profile.bio && (
                    <div className="mt-6 pt-6 border-t border-border">
                      <p className="text-sm font-medium text-muted-foreground mb-3">About</p>
                      <p className="text-foreground leading-relaxed bg-muted/30 p-4 rounded-lg border border-border/50">
                        {profile.bio}
                      </p>
                    </div>
                  )}
                </div>
              )}
            </div>
          )}

          {/* Settings Tab */}
          {activeTab === "settings" && (
            <div className="space-y-8 animate-in slide-in-from-right-2 duration-300">
              <div>
                <h3 className="text-lg font-bold text-foreground mb-4 flex items-center gap-2">
                    <span>Notifications</span>
                    <div className="h-px flex-1 bg-border"></div>
                </h3>
                <div className="space-y-3">
                  <label className="flex items-start gap-4 p-4 rounded-xl border border-border hover:bg-muted/30 transition-all cursor-pointer group">
                    <div className="pt-1">
                        <input
                        type="checkbox"
                        checked={editData.notificationsEnabled}
                        onChange={(e) => handleEditChange("notificationsEnabled", e.target.checked)}
                        className="w-5 h-5 rounded border-input text-primary focus:ring-primary cursor-pointer accent-primary"
                        />
                    </div>
                    <div>
                      <p className="font-semibold text-foreground group-hover:text-primary transition-colors">Enable Email Notifications</p>
                      <p className="text-sm text-muted-foreground mt-1">Receive alerts for new rental requests, messages, and system updates.</p>
                    </div>
                  </label>
                </div>
              </div>

              <div>
                <h3 className="text-lg font-bold text-foreground mb-4 flex items-center gap-2">
                    <span>Verification</span>
                    <div className="h-px flex-1 bg-border"></div>
                </h3>
                <div
                  className={`p-5 rounded-xl border ${
                    profile.verifiedOwner
                      ? "border-green-200 bg-green-50/50 dark:bg-green-900/10 dark:border-green-800"
                      : "border-orange-200 bg-orange-50/50 dark:bg-orange-900/10 dark:border-orange-800"
                  }`}
                >
                  <div className="flex items-center gap-3 mb-3">
                    <div className={`p-2 rounded-full ${
                        profile.verifiedOwner ? "bg-green-100 dark:bg-green-900/30" : "bg-orange-100 dark:bg-orange-900/30"
                    }`}>
                        <Shield
                        size={24}
                        className={profile.verifiedOwner ? "text-green-600 dark:text-green-400" : "text-orange-600 dark:text-orange-400"}
                        />
                    </div>
                    <p
                      className={`font-bold text-lg ${
                        profile.verifiedOwner
                          ? "text-green-800 dark:text-green-200"
                          : "text-orange-800 dark:text-orange-200"
                      }`}
                    >
                      {profile.verifiedOwner ? "Verified Owner Status" : "Account Unverified"}
                    </p>
                  </div>
                  <p
                    className={`text-sm leading-relaxed ${
                      profile.verifiedOwner
                        ? "text-green-700 dark:text-green-300"
                        : "text-orange-700 dark:text-orange-300"
                    }`}
                  >
                    {profile.verifiedOwner
                      ? "Your identity has been verified. You have the 'Verified Owner' badge on your profile, which increases trust with potential renters."
                      : "Your account is currently unverified. Complete the identity verification process to build trust with renters and unlock premium features."}
                  </p>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}