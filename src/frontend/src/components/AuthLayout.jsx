/*
 * Moldura das telas de login e cadastro: fundo, logo e cartão.
 * Criado em: 10/12/2026
 */
import Box from '@mui/material/Box'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import Logo from './Logo.jsx'

// Fundo em degradê compartilhado pelas telas iniciais.
export const gradientBackground = 'linear-gradient(135deg, #b5401f 0%, #5a140a 100%)'

// Moldura das telas de login e cadastro: fundo, logo e um cartão central
// com título e subtítulo. O formulário de cada tela entra como children.
function AuthLayout({ title, subtitle, children }) {
  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        p: 2,
        background: gradientBackground,
      }}
    >
      <Container maxWidth="xs" disableGutters>
        <Box sx={{ mb: 4 }}>
          <Logo />
        </Box>

        <Paper
          elevation={0}
          sx={{
            p: { xs: 3, sm: 4 },
            borderRadius: 2,
            boxShadow: '0 20px 50px rgba(0, 0, 0, 0.25)',
          }}
        >
          <Typography variant="h5" component="h1">
            {title}
          </Typography>
          <Typography sx={{ color: 'text.secondary', mb: 3 }}>
            {subtitle}
          </Typography>

          {children}
        </Paper>
      </Container>
    </Box>
  )
}

export default AuthLayout
