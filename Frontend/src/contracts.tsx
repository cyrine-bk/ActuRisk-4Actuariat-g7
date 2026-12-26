import { permissions } from './access';
import { useState } from 'react';
import {
  Alert,
  Autocomplete,
  createFilterOptions,
  Box,
  Button,
  Chip,
  MenuItem,
  TextField,
  Typography,
} from '@mui/material';
import { RefreshCw } from 'lucide-react';
import {
  api,
  contracts,
  formulas,
  profiles,
  reload,
  useList,
  useRecords,
  type Contract,
  type Formula,
  type Profile,
} from './api';
import { amount, date, FormDialog, Panel, row, State, today } from './ui';
import { CustomerSelect, useCustomers } from './customers';

const statuses: Record<string, string> = {
  ACTIF: 'Actif',
  BROUILLON: 'Brouillon',
  SUSPENDU: 'Suspendu',
  RESILIE: 'Résilié',
};
type Dialog = 'contract' | 'activate';

export function Contracts() {
  const { activateContracts: manager, personal, subject } = permissions();
  const { label, searchText } = useCustomers();
  const plans = useList<Formula>(formulas);
  const policies = useRecords<Contract>(contracts);
  const people = useRecords<Profile>(profiles, manager);
  const [dialog, setDialog] = useState<Dialog>();
  const [planId, setPlanId] = useState<number>();
  const [policyId, setPolicyId] = useState<number>();
  const [person, setPerson] = useState('');
  const [notice, setNotice] = useState('');
  const close = () => setDialog(undefined);
  const items = people.data ?? [];
  const allContracts = [...(policies.data ?? [])].sort((a, b) => b.id - a.id);
  const policy = allContracts.find((c) => c.id === policyId) ?? allContracts[0];
  const profileIds = new Map(items.map((p) => [p.idAssure, p.id]));
  const policyName = policy && label(policy.idAssure, profileIds.get(policy.idAssure));
  const contractLabel = (c: Contract) =>
    [
      c.numeroContrat,
      c.formuleNom,
      statuses[c.statut],
      ...(manager ? [label(c.idAssure, profileIds.get(c.idAssure))] : []),
    ].join(' · ');
  const plan = plans.data?.find((f) => f.id === (planId ?? policy?.formuleId)) ?? plans.data?.[0];
  const insured = manager ? person : subject;
  return (
    <>
      {notice && (
        <Alert severity="success" onClose={() => setNotice('')}>
          {notice}
        </Alert>
      )}
      <Panel
        title={personal ? 'Mes garanties et contrats' : 'Contrats des assurés'}
        action={
          <Box sx={row}>
            <Button
              startIcon={<RefreshCw size={16} />}
              onClick={() => reload(formulas, contracts, profiles)}
            >
              Actualiser
            </Button>
          </Box>
        }
      >
        <State query={plans} />
        {plan ? (
          <Box sx={row}>
            <TextField
              select
              size="small"
              sx={{ flex: 1, minWidth: 190 }}
              label={personal ? 'Formule souhaitée' : 'Formule du nouveau contrat'}
              value={plan.id}
              onChange={(e) => setPlanId(Number(e.target.value))}
            >
              {plans.data?.map((f) => (
                <MenuItem key={f.id} value={f.id}>
                  {f.nom} · {amount(f.primeDeBase)} / mois
                </MenuItem>
              ))}
            </TextField>
            <Button
              disabled={manager && !items.length}
              variant="outlined"
              onClick={() => {
                setPerson('');
                setDialog('contract');
              }}
            >
              {personal ? 'Souscrire un contrat' : 'Créer un contrat'}
            </Button>
          </Box>
        ) : (
          plans.isSuccess && (
            <Alert severity="info">Aucune formule disponible pour le moment.</Alert>
          )
        )}

        <State query={policies} />
        <State query={people} />
        {manager && people.isSuccess && !items.length && (
          <Alert severity="info">Créez un profil d’assuré avant de créer un contrat.</Alert>
        )}
        {policy ? (
          <Box sx={row}>
            <Autocomplete
              disableClearable
              size="small"
              sx={{ flex: 1, minWidth: 190 }}
              options={allContracts}
              value={policy}
              onChange={(_, c) => {
                setPolicyId(c.id);
                setPlanId(undefined);
              }}
              getOptionKey={(c) => c.id}
              getOptionLabel={contractLabel}
              isOptionEqualToValue={(a, b) => a.id === b.id}
              filterOptions={createFilterOptions<Contract>({
                stringify: (c) =>
                  contractLabel(c) + (manager ? ' ' + searchText({ idAssure: c.idAssure }) : ''),
              })}
              noOptionsText="Aucun contrat trouvé"
              openText="Afficher les contrats"
              closeText="Fermer"
              renderInput={(params) => <TextField {...params} label="Contrat existant" />}
            />
            <Chip
              label={statuses[policy.statut]}
              color={policy.statut === 'ACTIF' ? 'primary' : 'default'}
            />
            {manager && ['BROUILLON', 'SUSPENDU'].includes(policy.statut) && (
              <Button variant="contained" onClick={() => setDialog('activate')}>
                Activer le contrat
              </Button>
            )}
          </Box>
        ) : (
          policies.isSuccess && <Typography>Aucun contrat disponible.</Typography>
        )}
        {policy && (
          <Typography variant="body2" sx={{ overflowWrap: 'anywhere' }} color="text.secondary">
            {manager && 'Assuré · ' + policyName + ' · '}Début le {date(policy.dateDebut)} ·{' '}
            {amount(policy.primeMensuelle)} / mois
            {policy.statut === 'BROUILLON' &&
              !manager &&
              ' · Activation par un gestionnaire requise.'}
          </Typography>
        )}
      </Panel>
      {dialog === 'contract' && plan && (
        <FormDialog
          title={personal ? 'Souscrire un contrat' : 'Créer un contrat'}
          action={personal ? 'Souscrire' : 'Enregistrer'}
          close={close}
          submit={async (form) => {
            if (!insured) throw new Error('Choisissez un assuré disposant d’un profil.');
            const { data } = await api.post<Contract>(contracts, {
              idAssure: insured,
              formuleId: plan.id,
              dateDebut: form.get('debut'),
            });
            setPolicyId(data.id);
            setNotice('Contrat créé en brouillon · ' + data.numeroContrat);
            await reload(contracts);
          }}
        >
          <Typography>
            {plan.nom} · {amount(plan.primeDeBase)} / mois
          </Typography>
          {personal && (
            <Typography variant="body2">
              Votre contrat sera activé après validation par un gestionnaire.
            </Typography>
          )}
          {manager && <CustomerSelect items={items} value={person} change={setPerson} />}
          <TextField
            type="date"
            name="debut"
            required
            label="Date de début"
            defaultValue={today()}
          />
        </FormDialog>
      )}
      {dialog === 'activate' && policy && (
        <FormDialog
          title="Activer le contrat ?"
          close={close}
          action="Activer"
          submit={async () => {
            await api.patch(contracts + '/' + policy.id + '/statut', { statut: 'ACTIF' });
            setNotice('Contrat activé · ' + policy.numeroContrat);
            await reload(contracts);
          }}
        >
          Contrat {policy.numeroContrat} · {policy.formuleNom} · {policyName}
        </FormDialog>
      )}
    </>
  );
}
