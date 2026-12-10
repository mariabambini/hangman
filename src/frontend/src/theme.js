/*
 * Tema do MUI: cores, fonte e estilos padrão dos componentes.
 * Criado em: 10/12/2026
 */
import { createTheme } from '@mui/material/styles'

const theme = createTheme({
  palette: {
    primary: { main: '#4f46e5' },   // índigo
    secondary: { main: '#f59e0b' }, // âmbar
    background: { default: '#f5f5fb' },
  },
  shape: {
    borderRadius: 10,
  },
  typography: {
    fontFamily: "'Nunito Variable', system-ui, sans-serif",
    h3: { fontWeight: 800 },
    h4: { fontWeight: 800 },
    h5: { fontWeight: 800 },
    button: { textTransform: 'none', fontWeight: 700 },
  },
  components: {
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: {
        sizeLarge: { paddingTop: 12, paddingBottom: 12 },
      },
    },
  },
})

export default theme
