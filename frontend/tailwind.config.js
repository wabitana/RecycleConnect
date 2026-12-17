/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        forest: {
          50: '#eef7f1',
          100: '#d5ebdd',
          200: '#add7be',
          300: '#7bbd98',
          400: '#4a9e71',
          500: '#277f52',
          600: '#1a6640',
          700: '#165235',
          800: '#13422b',
          900: '#0f3624',
        },
        emeraldBrand: {
          500: '#10b981',
          600: '#059669',
          700: '#047857',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
