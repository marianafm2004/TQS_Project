/** @type {import('next').NextConfig} */
const nextConfig = {
  typescript: {
    ignoreBuildErrors: true,
  },
  images: {
    unoptimized: true,
  },
  remotePatterns: [
    {
      protocol: 'https',
      hostname: 'omeuj.b-cdn.net', 
    },
    {
      protocol: 'https',
      hostname: 'encrypted-tbn0.gstatic.com', 
    },
    {
      protocol: 'http', 
      hostname: 'localhost', 
      port: '8080',
    },
  ],
}

export default nextConfig