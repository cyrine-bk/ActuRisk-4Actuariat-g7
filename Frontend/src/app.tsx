import { useState, useEffect } from 'react';
import { useMutation } from '@tanstack/react-query';
import { accountName } from './customers';
import { Link, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import {
  Alert,
  Avatar,
  Box,
  Button,
  Card,
  Divider,
  Drawer,
  IconButton,
  ListItemButton,
  Stack,
  Typography,
} from '@mui/material';
import { useTheme } from '@mui/material/styles';
import {
  ArrowRight,
  FolderCheck,
  ClipboardList,
  FileText,
  Layers,
  LogOut,
  Menu,
  ShieldCheck,
  SlidersHorizontal,
  UsersRound,
} from 'lucide-react';
import { auth, permissions, navigation } from './access';
import { LayoutSection } from './layouts/core/layout-section';
import { MainSection } from './layouts/core/main-section';
import { DashboardContent } from './layouts/dashboard/content';
import { dashboardLayoutVars } from './layouts/dashboard/css-vars';
import {
  api,
  currentPage,
  parameters,
  profiles,
  contracts,
  claims,
  formulas,
  useRecords,
  useList,
  type Claim,
  type Contract,
  type Parameter,
  type Profile,
  type Formula,
} from './api';
import { Formulas } from './formulas';
import { Profiles } from './profiles';
import { Parameters } from './parameters';
import { Evaluation } from './evaluation';
import { Contracts } from './contracts';
import { Claims, isPending } from './claims';
import { Billing } from './billing';
import { row, State } from './ui';

function Dashboard() {
  const { personal, insurance, approveClaims, manageParameters, manageFormulas } = permissions();
  const people = useRecords<Profile>(profiles);
  const factors = useList<Parameter>(parameters, manageParameters);
  const plans = useList<Formula>(formulas, manageFormulas);
  const policies = useRecords<Contract>(contracts, insurance);
  const incidents = useRecords<Claim>(claims, insurance);
  const pending = incidents.data?.filter(isPending).length;
  const createProfile = personal && people.data?.length === 0;
  const hero = personal
    ? {
        title: 'Mon assurance santé',
        text: createProfile
          ? 'Complétez votre profil pour obtenir votre première évaluation du risque.'
          : 'Consultez votre score et votre prime ajustée à partir de votre profil et de vos sinistres.',
        path: createProfile ? '/profils' : '/evaluation',
        button: createProfile ? 'Créer mon profil' : 'Évaluer mon risque',
      }
    : approveClaims
      ? {
          title: 'Suivi des assurés',
          text: 'Consultez les dossiers des assurés, activez les contrats et examinez les sinistres déclarés.',
          path: '/sinistres',
          button: 'Consulter les sinistres',
        }
      : {
          title: 'Analyse du risque',
          text: 'Évaluez les profils des assurés et consultez les facteurs de risque et les garanties des formules.',
          path: '/evaluation',
          button: 'Évaluer un profil',
        };
  const metrics = [
    {
      label: personal ? 'Mes contrats actifs' : 'Profils de risque',
      value: personal
        ? policies.data?.filter((c) => c.statut === 'ACTIF').length
        : people.data?.length,
      icon: personal ? FileText : UsersRound,
      bg: '#d9f6ec',
      color: '#107864',
    },
    {
      label: insurance ? 'Sinistres en attente' : 'Formules d’assurance',
      value: insurance ? pending : plans.data?.length,
      icon: insurance ? ClipboardList : Layers,
      bg: '#e5efff',
      color: '#3168bc',
    },
    {
      label: personal
        ? 'Sinistres approuvés'
        : approveClaims
          ? 'Contrats à activer'
          : 'Paramètres actifs',
      value: personal
        ? people.data?.[0]?.nombreSinistres
        : approveClaims
          ? policies.data?.filter((c) => c.statut === 'BROUILLON').length
          : factors.data?.filter((p) => p.actif).length,
      icon: personal ? FolderCheck : approveClaims ? FileText : SlidersHorizontal,
      bg: '#fff1d9',
      color: '#aa6413',
    },
  ];
  return (
    <>
      <Card
        sx={{
          p: { xs: 3, md: 4 },
          background: 'linear-gradient(112deg,#112e44,#105961)',
          color: 'white',
        }}
      >
        <Box
          sx={{
            position: 'absolute',
            right: '10%',
            top: '50%',
            transform: 'translateY(-50%)',
            display: { xs: 'none', md: 'grid' },
            placeItems: 'center',
            width: 148,
            height: 148,
            borderRadius: '50%',
            color: '#a7f4df',
            bgcolor: '#ffffff0d',
            boxShadow:
              '0 0 0 28px #ffffff08, 0 0 0 60px #ffffff08, 0 0 0 96px #ffffff08, 0 0 0 136px #ffffff08',
          }}
        >
          <ShieldCheck size={86} strokeWidth={1.4} />
        </Box>
        <Stack alignItems="flex-start" spacing={2} sx={{ position: 'relative' }}>
          <Typography variant="overline" sx={{ color: '#a7f4df', letterSpacing: 2 }}>
            Assurance santé
          </Typography>
          <Typography variant="h3">{hero.title}</Typography>
          <Typography sx={{ maxWidth: 420, color: '#deedef' }}>{hero.text}</Typography>
          <Button
            component={Link}
            to={hero.path}
            variant="contained"
            endIcon={<ArrowRight size={17} />}
            sx={{ bgcolor: '#aff4db', color: '#12443f', '&:hover': { bgcolor: '#93e4c7' } }}
          >
            {hero.button}
          </Button>
        </Stack>
      </Card>
      {[people, factors, plans, policies, incidents].map(
        (query, i) => query.isError && <State key={i} query={query} />
      )}
      <Box
        sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3,1fr)' }, gap: 2 }}
      >
        {metrics.map((m) => (
          <Card key={m.label} sx={{ ...row, p: 2.5 }}>
            <Avatar variant="rounded" sx={{ width: 48, height: 48, bgcolor: m.bg, color: m.color }}>
              <m.icon size={23} />
            </Avatar>
            <Box>
              <Typography variant="body2" color="text.secondary">
                {m.label}
              </Typography>
              <Typography variant="h4">{m.value ?? '—'}</Typography>
            </Box>
          </Card>
        ))}
      </Box>
      {!!people.data?.length && <Profiles recent />}
    </>
  );
}

export function App() {
  const theme = useTheme();
  const [open, setOpen] = useState(false);
  const { pathname } = useLocation();
  const rights = permissions();
  const name = accountName();
  const { mutate: syncIdentity, isError: syncError } = useMutation({
    mutationFn: () => api.put(profiles + '/identities/me'),
  });
  useEffect(() => {
    if (rights.insured) syncIdentity();
  }, [rights.insured, rights.subject, syncIdentity]);
  const sections = navigation(rights);
  const routes = sections.flatMap((section) => [...section.items]);
  const pages = {
    '/': rights.risk ? (
      <Dashboard />
    ) : (
      <Alert severity="info">
        Ce compte ne dispose pas de rôle métier pour le service de risque.
      </Alert>
    ),
    '/profils': <Profiles />,
    '/parametres': <Parameters />,
    '/evaluation': <Evaluation />,
    '/contrats': <Contracts />,
    '/sinistres': <Claims />,
    '/cotisations': <Billing />,
    '/formules': <Formulas />,
  };
  const nav = (
    <Box component="nav" sx={{ p: 2 }}>
      <Box sx={{ ...row, px: 1, py: 1, mb: 4, color: 'primary.main' }}>
        <ShieldCheck size={34} strokeWidth={2.3} />
        <Typography variant="h4" sx={{ color: '#15334a' }}>
          Actu
          <Box component="span" color="primary.main">
            Risk
          </Box>
        </Typography>
      </Box>
      {sections.map(
        (section) =>
          section.items.some((item) => item.allowed) && (
            <Box key={section.title} sx={{ mt: 3 }}>
              <Typography
                variant="overline"
                sx={{ pl: 1.75, letterSpacing: 1.5, color: 'text.secondary' }}
              >
                {section.title}
              </Typography>
              {section.items.map(
                (r) =>
                  r.allowed && (
                    <ListItemButton
                      component={Link}
                      key={r.path}
                      to={r.path}
                      selected={r.path === pathname}
                      onClick={() => setOpen(false)}
                      sx={{
                        gap: 1.6,
                        mt: 0.75,
                        py: 1.6,
                        px: 1.75,
                        borderRadius: 1.25,
                        color: 'text.secondary',
                        '&.Mui-selected': { color: 'primary.dark', bgcolor: '#def4ef' },
                      }}
                    >
                      <r.icon size={20} style={{ flexShrink: 0 }} />
                      <Typography variant="subtitle2">{r.title}</Typography>
                    </ListItemButton>
                  )
              )}
            </Box>
          )
      )}
    </Box>
  );
  return (
    <LayoutSection
      cssVars={dashboardLayoutVars(theme)}
      sx={{ bgcolor: '#f5f8fa' }}
      sidebarSection={
        <>
          <Drawer
            variant="permanent"
            sx={{
              display: { xs: 'none', lg: 'block' },
              '& .MuiDrawer-paper': { width: 'var(--layout-nav-vertical-width)' },
            }}
          >
            {nav}
          </Drawer>
          <Drawer
            open={open}
            onClose={() => setOpen(false)}
            sx={{ '& .MuiDrawer-paper': { width: 270 } }}
          >
            {nav}
          </Drawer>
        </>
      }
    >
      <MainSection sx={{ ml: { lg: 'var(--layout-nav-vertical-width)' }, minWidth: 0 }}>
        <Box component="header" sx={{ ...row, px: { xs: 2, lg: 5 }, py: 2, mb: 2 }}>
          <IconButton
            aria-label="Menu"
            onClick={() => setOpen(true)}
            sx={{ display: { lg: 'none' } }}
          >
            <Menu />
          </IconButton>
          <Avatar
            sx={{
              ml: 'auto',
              bgcolor: '#daeae9',
              color: 'primary.dark',
              fontSize: 16,
              fontWeight: 700,
            }}
          >
            {name[0]?.toUpperCase()}
          </Avatar>
          <Box>
            <Typography variant="subtitle2">{name}</Typography>
            <Typography variant="body2" color="text.secondary">
              {rights.roles}
            </Typography>
          </Box>
          <Divider orientation="vertical" flexItem />
          <Button
            color="inherit"
            aria-label="Déconnexion"
            title="Déconnexion"
            sx={{ minWidth: 0, gap: 1 }}
            onClick={() => auth.logout({ redirectUri: currentPage() })}
          >
            <LogOut size={18} />
            <Box component="span" sx={{ display: { xs: 'none', sm: 'inline' } }}>
              Déconnexion
            </Box>
          </Button>
        </Box>
        <DashboardContent sx={{ gap: 3 }}>
          <Typography component="h1" variant="h3">
            {routes.find((r) => r.allowed && r.path === pathname)?.title}
          </Typography>
          {syncError && (
            <Alert
              severity="warning"
              action={<Button onClick={() => syncIdentity()}>Réessayer</Button>}
            >
              Votre nom n’a pas pu être actualisé dans votre dossier.
            </Alert>
          )}
          <Routes>
            {routes.map((r) => (
              <Route
                key={r.path}
                path={r.path}
                element={r.allowed ? pages[r.path] : <Navigate to="/" replace />}
              />
            ))}
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </DashboardContent>
      </MainSection>
    </LayoutSection>
  );
}
