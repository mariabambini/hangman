/*
 * Tema do MUI: cores, fonte e estilos padrão dos componentes.
 * Data última atualização: 10/12/2026
 */
import { createTheme } from '@mui/material/styles'

const theme = createTheme({
  palette: {
    primary: { main: '#a8321c' }, // vermelho alaranjado (tijolo)
    secondary: { main: '#d4a017' }, // mostarda
    background: { default: '#faf6f3' },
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
