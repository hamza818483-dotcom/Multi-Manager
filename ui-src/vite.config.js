import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
// IMPORTANT: dashboard file:///android_asset theke chole. ES module script
// (type=module + crossorigin) file:// e CORS block hoye sada screen hoy.
// Build er por JS+CSS assets/ui/index.html e INLINE kore classic script
// hishebe bosate hobe (v2.0.1 fix). External font link o rakha jabe na.
export default defineConfig({ plugins:[react(), tailwindcss()], base:'./',
  build:{ outDir:'dist', assetsDir:'assets', cssCodeSplit:false,
    rollupOptions:{ output:{ format:'iife' } } } })
