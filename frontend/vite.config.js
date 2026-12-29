import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 백엔드 주소를 바꾸려면: BACKEND_URL=http://localhost:9090 npm run dev
const backend = process.env.BACKEND_URL || 'http://localhost:8080'

// 백엔드 API 주소(/customer, /seller, /admin)가 화면 주소와 겹쳐서 API는 /api를 붙여 부르고 여기서 뗀다.
// /ws는 같은 출처만 허용하므로 changeOrigin을 끈 채로 둔다.
const proxy = {
  '/api': { target: backend, changeOrigin: false, rewrite: (path) => path.replace(/^\/api/, '') },
  '/ws': { target: backend, ws: true, changeOrigin: false },
}

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy },
  preview: { port: 4173, proxy },
})
