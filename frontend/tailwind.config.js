/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./src/**/*.{html,ts}'],
  theme: {
    extend: {
      colors: {
        ink: '#172c29',
        forest: '#245e4c',
        paper: '#f5f6f2',
        line: '#e5e9e3',
        muted: '#718078'
      },
      fontFamily: {
        sans: ['ui-sans-serif', 'system-ui', 'sans-serif'],
        display: ['Georgia', 'serif']
      },
      boxShadow: {
        soft: '0 12px 32px rgb(23 44 41 / 7%)'
      }
    }
  },
  plugins: []
};
