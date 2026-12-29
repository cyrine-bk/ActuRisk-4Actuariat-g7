import Keycloak from 'keycloak-js';
import {
  LayoutDashboard,
  UsersRound,
  SlidersHorizontal,
  Gauge,
  FileText,
  ClipboardList,
  Layers,
  Wallet,
} from 'lucide-react';

export const auth = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: 'acturisk',
  clientId: 'acturisk-frontend',
});

export function permissions() {
  const manager = auth.hasRealmRole('GESTIONNAIRE');
  const actuary = auth.hasRealmRole('ACTUAIRE');
  const insured = auth.hasRealmRole('ASSURE');
  // Les services donnent une portée globale aux rôles métier internes.
  const personal = insured && !manager && !actuary;
  const risk = personal || manager || actuary;
  const insurance = personal || manager;
  const roles = [
    insured && 'Assuré',
    manager && 'Gestionnaire',
    actuary && 'Actuaire',
    auth.hasRealmRole('ADMIN') && 'Administrateur',
  ]
    .filter(Boolean)
    .join(' · ');
  return {
    subject: auth.subject!,
    insured,
    roles,
    personal,
    risk,
    insurance,
    manageProfiles: manager,
    manageParameters: actuary,
    manageFormulas: actuary,
    activateContracts: manager,
    declareClaims: personal,
    approveClaims: manager,
    payPremiums: personal,
    detectOverdue: manager,
  };
}

// La navigation et les gardes de routes partagent les mêmes règles.
export function navigation(rights: ReturnType<typeof permissions>) {
  const { personal, risk, insurance, manageProfiles, manageParameters, manageFormulas } = rights;
  return [
    {
      title: personal ? 'Espace personnel' : 'Espace risque',
      items: [
        {
          path: '/',
          title: personal ? 'Mon espace' : 'Tableau de bord',
          icon: LayoutDashboard,
          allowed: true,
        },
        {
          path: '/profils',
          title: personal
            ? 'Mon profil'
            : manageProfiles
              ? 'Profils des assurés'
              : 'Profils de risque',
          icon: UsersRound,
          allowed: risk,
        },
        {
          path: '/parametres',
          title: 'Paramètres de risque',
          icon: SlidersHorizontal,
          allowed: manageParameters,
        },
        {
          path: '/evaluation',
          title: personal ? 'Mon évaluation' : 'Évaluation du risque',
          icon: Gauge,
          allowed: risk,
        },
      ],
    },
    {
      title: personal ? 'Mon assurance' : 'Gestion assurance',
      items: [
        {
          path: '/contrats',
          title: personal ? 'Mes contrats' : 'Gestion des contrats',
          icon: FileText,
          allowed: insurance,
        },
        {
          path: '/sinistres',
          title: personal ? 'Mes sinistres' : 'Gestion des sinistres',
          icon: ClipboardList,
          allowed: insurance,
        },
        {
          path: '/cotisations',
          title: personal ? 'Mes cotisations' : 'Cotisations et paiements',
          icon: Wallet,
          allowed: insurance,
        },
        { path: '/formules', title: "Formules d'assurance", icon: Layers, allowed: manageFormulas },
      ],
    },
  ] as const;
}
