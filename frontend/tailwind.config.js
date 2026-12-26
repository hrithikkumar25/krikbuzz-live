/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        stadium: {
          950: '#050811',
          900: '#0B1120',
          800: '#111A2E',
          700: '#18243E',
          600: '#243456',
        },
        limepulse: {
          400: '#A3E635',
          500: '#84CC16',
        },
        pitch: {
          400: '#34D399',
          500: '#10B981',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
    },
  },
  plugins: [],
};
