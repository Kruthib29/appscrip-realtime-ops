/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: { sans: ['Inter', 'Segoe UI', 'Arial', 'sans-serif'] },
      boxShadow: { panel: '0 2px 5px rgba(16, 36, 58, 0.035)' }
    }
  },
  plugins: []
}
