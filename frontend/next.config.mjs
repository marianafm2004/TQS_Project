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
      hostname: 'omeuj.b-cdn.net', // Exemplo do seu domínio de teste anterior
    },
    {
      protocol: 'https',
      hostname: 'encrypted-tbn0.gstatic.com', // Exemplo do seu domínio de teste anterior
    },
    {
      protocol: 'http', // Se usar http
      hostname: 'localhost', // Se o backend for localhost:8080 (verifique a porta)
      port: '8080',
    },
    // ADICIONE AQUI O DOMÍNIO ONDE AS SUAS IMAGENS ESTÃO HOSTED
  ],
}

export default nextConfig