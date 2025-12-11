"use client"

import { useState } from "react"
import { Registration } from "@/components/auth/registration"
import { Login } from "@/components/auth/login"
import Image from "next/image"

export default function Home() {
  const [currentView, setCurrentView] = useState<"login" | "register">("login")

  return (
    <main className="min-h-screen bg-gradient-to-br from-background via-secondary to-accent/20 flex flex-col items-center justify-center p-4">
      <div className="flex justify-center ">
        <Image src="/logo.png" alt="Scout&Scouts Logo" width={200} height={120} priority className="h-auto w-auto" />
      </div>

      <div className="w-full">
        {currentView === "login" ? (
          <Login
            onCreateAccountClick={() => setCurrentView("register")}
            onSuccess={(data) => {
              console.log("Login successful:", data)
            }}
          />
        ) : (
          <Registration
            onSignInClick={() => setCurrentView("login")}
            onSuccess={(data) => {
              console.log("Registration successful:", data)
            }}
          />
        )}
      </div>
    </main>
  )
}
