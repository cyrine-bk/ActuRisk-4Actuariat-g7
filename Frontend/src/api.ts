import axios from 'axios';
import { auth, permissions } from './access';
import { QueryClient, useQuery } from '@tanstack/react-query';

export const cache = new QueryClient({
  defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false } },
});

export const api = axios.create({ baseURL: '/api', timeout: 12000 });
export const currentPage = () => window.location.origin + window.location.pathname;

async function refresh() {
  try {
    await auth.updateToken(40);
  } catch {
    await auth.clearToken();
  }
}

auth.onTokenExpired = refresh;

api.interceptors.request.use(async (config) => {
  await refresh();
  if (!auth.token) throw new Error('Session expirée. Veuillez vous reconnecter.');
  config.headers.Authorization = 'Bearer ' + auth.token;
  return config;
});
api.interceptors.response.use(
  (response) => {
    // Le circuit breaker de la Gateway renvoie sa réponse de repli avec un statut 200.
    if (response.data?.degraded) throw new Error(response.data.message || 'Service indisponible.');
    return response;
  },
  (error) => {
    if (error.response?.status === 401) auth.clearToken();
    return Promise.reject(error);
  }
);

export function message(error: unknown): string {
  if (!axios.isAxiosError(error))
    return error instanceof Error ? error.message : 'Erreur inattendue.';
  const { status, data } = error.response ?? {};
  switch (status) {
    case 401:
      return 'Session expirée. Reconnectez-vous.';
    case 403:
      return 'Votre compte ne permet pas cette opération.';
    case 503:
      if (error.config?.url?.endsWith('/score'))
        return 'Predictive Scoring est temporairement indisponible. Réessayez dans quelques instants.';
      return (
        data?.detail || 'Service temporairement indisponible. Réessayez dans quelques instants.'
      );
    case 402:
      return 'Paiement refusé. Essayez un autre moyen de paiement.';
    case 502:
      return data?.detail || 'Réponse du service invalide.';
    case 400:
    case 404:
    case 409:
    case 422:
      if (error.config?.url?.startsWith(formulas)) {
        if (status === 409 && error.config.method === 'delete')
          return 'Impossible de supprimer une formule utilisée par un contrat.';
        if (status === 409) return 'Une formule porte déjà ce nom.';
        return 'Vérifiez le nom, la prime et les garanties de la formule.';
      }
      if (error.config?.url?.startsWith(contracts))
        return 'Vérifiez les données et le statut du contrat, puis réessayez.';
      if (data?.errors) return Object.values(data.errors).join(' · ');
      return (
        data?.erreurs
          ?.map((e: { champ: string; message: string }) => e.champ + ' — ' + e.message)
          .join(' · ') ||
        data?.detail ||
        data?.message ||
        'Vérifiez les données saisies ou actualisez la liste.'
      );
    default:
      return 'Le service ne répond pas. Vérifiez la connexion à la passerelle et réessayez.';
  }
}

export type Profile = {
  id: number;
  idAssure: string;
  dateNaissance: string;
  tailleCm: number;
  poidsKg: number;
  fumeur: boolean;
  niveauActivite: 'FAIBLE' | 'MOYEN' | 'ELEVE';
  nombreSinistres: number;
  dernierSinistreDate: string | null;
  dateMiseAJour: string;
};
export type Parameter = {
  id: number;
  facteur: string;
  poids: number;
  seuil: number;
  actif: boolean;
};
export type Score = {
  riskScore: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  adjustedPremium: number;
  claimsLastYear: number;
  age: number;
  bmi: number;
};
export type Formula = {
  id: number;
  nom: string;
  primeDeBase: number;
  description: string | null;
  garanties: { typeSoin: string; tauxCouverture: number; plafondAnnuel: number }[];
};
export type Contract = {
  id: number;
  idAssure: string;
  numeroContrat: string;
  primeMensuelle: number;
  statut: string;
  formuleId: number;
  formuleNom: string;
  dateDebut: string;
};
export type Claim = {
  id: number;
  claimNumber: string;
  idAssure: string;
  policyId: number;
  typeSoin: string | null;
  description: string;
  incidentDate: string;
  claimedAmount: number;
  approvedAmount: number | null;
  status: 'DECLARED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'PAID';
};
export type Premium = {
  id: number;
  idContrat: number;
  idAssure: string;
  periode: string;
  montant: number;
  dateEcheance: string;
  statut: 'EN_ATTENTE' | 'PAYEE' | 'IMPAYEE' | 'ANNULEE';
};
export type Payment = {
  id: number;
  idCotisation: number | null;
  idSinistre: number | null;
  idAssure: string;
  montant: number;
  sens: 'ENCAISSEMENT' | 'REMBOURSEMENT';
  moyen: 'CARTE' | 'VIREMENT' | 'PRELEVEMENT';
  datePaiement: string;
  statut: 'REUSSI' | 'ECHOUE';
};

export const formulas = '/formules';
export const contracts = '/contrats';
export const claims = '/claims';
export const premiums = '/cotisations';
export const payments = '/paiements';
export const profiles = '/risk-profiles';
export const parameters = '/risk-parameters';
export const profileUrl = (id: string) => profiles + '/' + encodeURIComponent(id);
export async function get<T>(path: string) {
  return (await api.get<T>(path)).data;
}
export function useList<T>(path: string, enabled = true) {
  return useQuery({ queryKey: [path], queryFn: () => get<T[]>(path), enabled });
}
export function useRecords<T extends { idAssure: string }>(path: string, enabled = true) {
  const { personal, subject } = permissions();
  return useQuery({
    queryKey: [path, subject, personal],
    enabled,
    queryFn: async () => {
      const items = await get<T[]>(path);
      return personal ? items.filter((item) => item.idAssure === subject) : items;
    },
  });
}

export function reload(...paths: string[]) {
  return Promise.all(paths.map((path) => cache.invalidateQueries({ queryKey: [path] })));
}
