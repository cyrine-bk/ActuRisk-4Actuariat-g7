import { useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Autocomplete, createFilterOptions, TextField } from '@mui/material';
import { auth, permissions } from './access';
import { get, profiles } from './api';

type Identity = {
  idAssure: string;
  prenom: string | null;
  nom: string | null;
  username: string | null;
};
type Customer = { idAssure: string; id?: number };

const uuid = /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i;

function displayName(first?: string | null, last?: string | null, username?: string | null) {
  return [first?.trim(), last?.trim()].filter(Boolean).join(' ') || username?.trim() || '';
}

export function accountName() {
  const token = auth.tokenParsed;
  return (
    displayName(token?.given_name, token?.family_name, token?.preferred_username) || 'Mon compte'
  );
}

export function useCustomers() {
  const { subject, personal, risk } = permissions();
  const directory = useQuery({
    queryKey: [profiles, 'identities', subject],
    queryFn: () => get<Identity[]>(profiles + '/identities/insured'),
    enabled: risk && !personal,
    staleTime: 30000,
  });
  const labels = useMemo(() => {
    const people = (directory.data ?? []).map((person) => ({
      ...person,
      name: displayName(person.prenom, person.nom, person.username),
    }));
    const counts = new Map<string, number>();
    for (const { name } of people) counts.set(name, (counts.get(name) ?? 0) + 1);
    return new Map(
      people.map(({ idAssure, name, username }) => [
        idAssure,
        {
          label: (counts.get(name) ?? 0) > 1 && username ? name + ' · ' + username : name,
          username,
        },
      ])
    );
  }, [directory.data]);

  function label(id: string | null, profileId?: number) {
    if (!id) return 'Non renseigné';
    if (personal && id === subject) return accountName();
    const name = labels.get(id)?.label;
    if (name) return name;
    if (!uuid.test(id)) return 'Référence · ' + id;
    return profileId ? 'Profil n° ' + profileId : 'Identité indisponible';
  }

  function searchText(item: Customer) {
    return label(item.idAssure, item.id) + ' ' + (labels.get(item.idAssure)?.username ?? '');
  }
  return { directory, label, searchText };
}

export function CustomerSelect({
  items,
  value,
  change,
}: {
  items: Customer[];
  value: string;
  change: (id: string) => void;
}) {
  const { directory, label, searchText } = useCustomers();
  return (
    <Autocomplete
      fullWidth
      options={items}
      value={items.find((item) => item.idAssure === value) ?? null}
      onChange={(_, item) => change(item?.idAssure ?? '')}
      getOptionKey={(item) => item.idAssure}
      getOptionLabel={(item) => label(item.idAssure, item.id)}
      isOptionEqualToValue={(a, b) => a.idAssure === b.idAssure}
      filterOptions={createFilterOptions({ stringify: searchText })}
      loading={directory.isLoading}
      loadingText="Chargement des assurés…"
      noOptionsText="Aucun assuré trouvé"
      openText="Afficher les assurés"
      closeText="Fermer"
      clearText="Effacer"
      renderInput={(params) => (
        <TextField
          {...params}
          label="Assuré"
          placeholder="Nom, nom d’utilisateur ou référence"
          helperText={
            directory.isError
              ? 'Noms indisponibles. Les références des dossiers restent utilisables.'
              : undefined
          }
        />
      )}
    />
  );
}
