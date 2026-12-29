import { useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  MenuItem,
  TableCell,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { RefreshCw } from 'lucide-react';
import { permissions } from './access';
import {
  api,
  contracts,
  payments,
  premiums,
  profiles,
  reload,
  useRecords,
  type Contract,
  type Payment,
  type Premium,
  type Profile,
} from './api';
import { useCustomers } from './customers';
import { amount, DataTable, date, FormDialog, Panel, row, State } from './ui';

const statuses = {
  EN_ATTENTE: { label: 'En attente', color: 'warning' },
  PAYEE: { label: 'Payée', color: 'success' },
  IMPAYEE: { label: 'Impayée', color: 'error' },
  ANNULEE: { label: 'Annulée', color: 'default' },
} as const;
const methods = { CARTE: 'Carte', VIREMENT: 'Virement', PRELEVEMENT: 'Prélèvement' };
const isPayable = (p: Premium) => p.statut === 'EN_ATTENTE' || p.statut === 'IMPAYEE';
const month = (period: string) => period.split('-').reverse().join('/');

export function Billing() {
  const { payPremiums: customer, detectOverdue: manager } = permissions();
  const { label } = useCustomers();
  const dues = useRecords<Premium>(premiums);
  const movements = useRecords<Payment>(payments);
  const policies = useRecords<Contract>(contracts);
  const people = useRecords<Profile>(profiles, manager);
  const [status, setStatus] = useState('');
  const [policyId, setPolicyId] = useState('');
  const [dialog, setDialog] = useState<Premium | 'overdue'>();
  const [notice, setNotice] = useState('');
  const close = () => setDialog(undefined);
  const refresh = () => reload(premiums, payments, contracts);

  const contractName = (id: number) =>
    policies.data?.find((c) => c.id === id)?.numeroContrat ?? 'Contrat n° ' + id;
  const customerName = (id: string) => label(id, people.data?.find((p) => p.idAssure === id)?.id);
  const all = dues.data ?? [];
  const policyIds = [...new Set(all.map((p) => p.idContrat))].sort((a, b) => b - a);
  const visible = all
    .filter((p) => (!status || p.statut === status) && (!policyId || p.idContrat === +policyId))
    .sort((a, b) => a.periode.localeCompare(b.periode) || a.id - b.id);
  const history = [...(movements.data ?? [])].sort((a, b) => b.id - a.id);

  return (
    <>
      {notice && (
        <Alert severity="success" onClose={() => setNotice('')}>
          {notice}
        </Alert>
      )}
      <Panel
        title={customer ? 'Mes échéances' : 'Échéances des assurés'}
        action={
          <Box sx={row}>
            <Button startIcon={<RefreshCw size={16} />} onClick={refresh}>
              Actualiser
            </Button>
            {manager && (
              <Button variant="contained" onClick={() => setDialog('overdue')}>
                Détecter les impayés
              </Button>
            )}
          </Box>
        }
      >
        <Box sx={row}>
          <TextField
            select
            size="small"
            label="Contrat"
            value={policyId}
            onChange={(e) => setPolicyId(e.target.value)}
            sx={{ minWidth: 220 }}
          >
            <MenuItem value="">Tous</MenuItem>
            {policyIds.map((id) => (
              <MenuItem key={id} value={String(id)}>
                {contractName(id)}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            select
            size="small"
            label="Statut"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
            sx={{ minWidth: 160 }}
          >
            <MenuItem value="">Tous</MenuItem>
            {Object.entries(statuses).map(([value, s]) => (
              <MenuItem key={value} value={value}>
                {s.label}
              </MenuItem>
            ))}
          </TextField>
          <Typography variant="body2" color="text.secondary">
            {visible.length} cotisation(s)
          </Typography>
        </Box>
        <State query={dues} />
        <State query={policies} />
        {dues.data && (
          <DataTable
            headers={[
              'Période',
              'Contrat',
              ...(manager ? ['Assuré'] : []),
              'Montant',
              'Échéance',
              'État',
              ...(customer ? ['Action'] : []),
            ]}
            empty={
              !all.length
                ? 'Aucune cotisation. Elles sont créées à l’activation d’un contrat.'
                : !visible.length
                  ? 'Aucune cotisation ne correspond aux filtres.'
                  : undefined
            }
          >
            {visible.map((p) => (
              <TableRow key={p.id}>
                <TableCell>{month(p.periode)}</TableCell>
                <TableCell>{contractName(p.idContrat)}</TableCell>
                {manager && (
                  <TableCell sx={{ minWidth: 140, overflowWrap: 'anywhere' }}>
                    {customerName(p.idAssure)}
                  </TableCell>
                )}
                <TableCell>{amount(p.montant)}</TableCell>
                <TableCell>{date(p.dateEcheance)}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" {...statuses[p.statut]} />
                </TableCell>
                {customer && (
                  <TableCell>
                    {isPayable(p) && <Button onClick={() => setDialog(p)}>Payer</Button>}
                  </TableCell>
                )}
              </TableRow>
            ))}
          </DataTable>
        )}
      </Panel>
      <Panel title="Paiements et remboursements">
        <State query={movements} />
        {movements.data && (
          <DataTable
            headers={[
              'Date',
              'Opération',
              ...(manager ? ['Assuré'] : []),
              'Montant',
              'Moyen',
              'État',
            ]}
            empty={!history.length ? 'Aucun paiement enregistré.' : undefined}
          >
            {history.map((p) => (
              <TableRow key={p.id}>
                <TableCell>{date(p.datePaiement.slice(0, 10))}</TableCell>
                <TableCell>
                  {p.sens === 'REMBOURSEMENT'
                    ? 'Remboursement du sinistre n° ' + p.idSinistre
                    : 'Paiement de la cotisation n° ' + p.idCotisation}
                </TableCell>
                {manager && (
                  <TableCell sx={{ minWidth: 140, overflowWrap: 'anywhere' }}>
                    {customerName(p.idAssure)}
                  </TableCell>
                )}
                <TableCell>{amount(p.montant)}</TableCell>
                <TableCell>{methods[p.moyen]}</TableCell>
                <TableCell>
                  <Chip
                    size="small"
                    variant="outlined"
                    label={p.statut === 'REUSSI' ? 'Réussi' : 'Échoué'}
                    color={p.statut === 'REUSSI' ? 'success' : 'error'}
                  />
                </TableCell>
              </TableRow>
            ))}
          </DataTable>
        )}
      </Panel>
      {dialog === 'overdue' && (
        <FormDialog
          title="Détecter les impayés ?"
          action="Détecter"
          close={close}
          submit={async () => {
            const { data } = await api.post<{ impayes: number }>(premiums + '/detecter-impayes');
            setNotice(
              data.impayes
                ? data.impayes + ' cotisation(s) impayée(s) détectée(s). Contrats actifs suspendus.'
                : 'Aucune nouvelle cotisation impayée.'
            );
            await refresh();
          }}
        >
          <Typography>
            Les cotisations dont l’échéance est dépassée deviennent impayées et leur contrat actif
            est suspendu.
          </Typography>
        </FormDialog>
      )}
      {typeof dialog === 'object' && (
        <FormDialog
          title="Payer la cotisation"
          action="Payer"
          close={close}
          submit={async (form) => {
            await api.post(premiums + '/' + dialog.id + '/paiement', { moyen: form.get('moyen') });
            setNotice(
              'Cotisation ' +
                month(dialog.periode) +
                ' payée.' +
                (dialog.statut === 'IMPAYEE'
                  ? ' Un contrat suspendu doit être réactivé par un gestionnaire.'
                  : '')
            );
            await refresh();
          }}
        >
          <Typography>
            {contractName(dialog.idContrat)} · {month(dialog.periode)} · {amount(dialog.montant)}
          </Typography>
          <TextField select required name="moyen" label="Moyen de paiement" defaultValue="CARTE">
            {Object.entries(methods).map(([value, name]) => (
              <MenuItem key={value} value={value}>
                {name}
              </MenuItem>
            ))}
          </TextField>
        </FormDialog>
      )}
    </>
  );
}
