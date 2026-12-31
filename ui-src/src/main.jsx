import React from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.jsx'
import './index.css'
createRoot(document.getElementById('root')).render(<React.StrictMode><App/></React.StrictMode>)
// Native fallback bondho korar ready signal (MainActivity 3s wait kore)
requestAnimationFrame(() => { try { window.Android && Android.uiReady && Android.uiReady() } catch (e) {} })
