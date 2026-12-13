/*
 * Estrutura das páginas internas
 * Data última atualização: 12/12/2026
 */

import Box from '@mui/material/Box'
import Container from '@mui/material/Container'
import AppHeader from './AppHeader.jsx'

function PageWrapper({ title, maxWidth = 'lg', children }) {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', pb: 6 }}>
      <AppHeader title={title} />
      <Container maxWidth={maxWidth} sx={{ mt: { xs: 3, sm: 4 } }}>
        {children}
      </Container>
    </Box>
  )
}

export default PageWrapper
