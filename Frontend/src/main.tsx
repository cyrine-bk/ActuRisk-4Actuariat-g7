import './global.css';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Alert, Button, LinearProgress, Stack } from '@mui/material';
import { ThemeProvider } from './theme';
import { cache, currentPage } from './api';
import { auth, permissions } from './access';
import { App } from './app';

const root = createRoot(document.getElementById('root')!);
function render(content: React.ReactNode) {
  root.render(
    <ThemeProvider>
      <QueryClientProvider client={cache}>
        <BrowserRouter>{content}</BrowserRouter>
      </QueryClientProvider>
    </ThemeProvider>
  );
}

function reconnect(text: string) {
  cache.clear();
  render(
    <Stack spacing={2} sx={{ m: 'auto', p: 3 }}>
      <Alert severity="warning">{text}</Alert>
      <Button variant="contained" onClick={() => location.replace(currentPage())}>
        Se reconnecter
      </Button>
    </Stack>
  );
}

render(<LinearProgress aria-label="Connexion à Keycloak" />);
auth.onAuthLogout = () => reconnect('Votre session a expiré. Reconnectez-vous pour continuer.');
let session = '';
function showApp() {
  const { subject, roles } = permissions();
  const identity = JSON.stringify([subject, roles]);
  if (identity !== session) {
    cache.clear();
    session = identity;
    render(<App key={identity} />);
  }
}
auth.onAuthRefreshSuccess = showApp;
auth
  .init({
    flow: 'standard',
    pkceMethod: 'S256',
    checkLoginIframe: false,
    redirectUri: currentPage(),
  })
  .then((ok) => {
    if (ok) showApp();
    else return auth.login({ locale: 'fr' });
  })
  .catch(() =>
    reconnect(
      'Connexion à Keycloak impossible. Vérifiez le serveur et le client acturisk-frontend.'
    )
  );
