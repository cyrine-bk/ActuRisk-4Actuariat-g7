import { useCustomers } from './customers';
import { permissions } from './access';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  MenuItem,
  TableCell,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { ArrowRight, RefreshCw } from 'lucide-react';
import {
  api,
  claims,
  contracts,
  formulas,
  get,
  profiles,
  profileUrl,
  reload,
  useList,
  useRecords,
  type Claim,
  type Contract,
  type Formula,
  type Profile,
} from './api';
import { amount, DataTable, date, FormDialog, Panel, row, State, today } from './ui';
import { CalculatorForm } from './evaluation';

const statuses = {
  DECLARED: { label: 'Déclaré', color: 'warning' },
  UNDER_REVIEW: { label: 'En étude', color: 'info' },
  APPROVED: { label: 'Approuvé', color: 'success' },
  REJECTED: { label: 'Rejeté', color: 'error' },
  PAID: { label: 'Payé', color: 'primary' },
} as const;
export const isPending = (claim: Claim) =>
  claim.status === 'DECLARED' || claim.status === 'UNDER_REVIEW';
type ClaimDialog = 'claim' | Claim;
type Approval = { claim: Claim; before: Profile };

function FollowUp({ approval }: { approval: Approval }) {
  const { before, claim } = approval;
  const { label } = useCustomers();
  const query = useQuery({
    queryKey: [profiles, before.idAssure, 'approval', claim.id],
    queryFn: () => get<Profile>(profileUrl(before.idAssure)),
    refetchInterval: ({ state }) =>
      state.error ||
      state.dataUpdateCount >= 15 ||
      (state.data && state.data.nombreSinistres > before.nombreSinistres)
        ? false
        : 1000,
  });
  const after = query.data;
  const changed = after && after.nombreSinistres > before.nombreSinistres;
  return (
    <Panel
      title={'Profil de risque · ' + claim.claimNumber}
      action={
        <Button
          startIcon={<RefreshCw size={16} />}
          disabled={query.isFetching}
          onClick={() => query.refetch()}
        >
          Actualiser le profil
        </Button>
      }
    >
      <Typography sx={{ overflowWrap: 'anywhere' }}>{label(before.idAssure, before.id)}</Typography>
      <Box sx={{ ...row, gap: 3 }}>
        <Typography variant="h5">Avant approbation · {before.nombreSinistres}</Typography>
        <ArrowRight size={20} />
        <Typography variant="h5" color="primary">
          Après approbation · {changed ? after.nombreSinistres : '…'}
        </Typography>
        {changed && <Typography>Dernier sinistre le {date(after.dernierSinistreDate)}</Typography>}
      </Box>
      {query.isError ? (
        <State query={query} />
      ) : changed ? (
        <Alert severity="success">Le profil de risque tient compte du nouveau sinistre.</Alert>
      ) : (
        <Alert severity="info">Sinistre approuvé. La mise à jour du profil est en cours.</Alert>
      )}
      {changed && <CalculatorForm id={before.idAssure} recalculate />}
    </Panel>
  );
}

export function Claims() {
  const { declareClaims: customer, approveClaims: manager, subject } = permissions();
  const { label } = useCustomers();
  const records = useRecords<Claim>(claims);
  const policies = useRecords<Contract>(contracts);
  const plans = useList<Formula>(formulas, customer);
  const people = useRecords<Profile>(profiles);
  const customerName = (claim: Claim) =>
    label(claim.idAssure, people.data?.find((p) => p.idAssure === claim.idAssure)?.id);
  const [dialog, setDialog] = useState<ClaimDialog>();
  const [review, setReview] = useState<Claim>();
  const [policyId, setPolicyId] = useState<number>();
  const [approval, setApproval] = useState<Approval>();
  const [notice, setNotice] = useState('');
  const close = () => setDialog(undefined);
  const active = (policies.data ?? [])
    .filter((c) => c.idAssure === subject && c.statut === 'ACTIF')
    .sort((a, b) => b.id - a.id);
  const policy = active.find((c) => c.id === policyId) ?? active[0];
  const coverage = plans.data?.find((f) => f.id === policy?.formuleId);
  const sorted = [...(records.data ?? [])].sort((a, b) => b.id - a.id);

  const pendingClaims = sorted.filter(isPending);
  const history = sorted.filter((c) => !isPending(c));
  function claimTable(items: Claim[], pending: boolean) {
    const canApprove = manager && pending;
    return (
      <DataTable
        headers={[
          'Sinistre',
          'Contrat',
          ...(manager ? ['Assuré'] : []),
          'Soin',
          'Montant réclamé',
          ...(!pending ? ['Montant approuvé'] : []),
          'État',
          ...(canApprove ? ['Action'] : []),
        ]}
      >
        {items.map((c) => (
          <TableRow key={c.id}>
            <TableCell>
              {manager ? (
                <Button sx={{ p: 0 }} title="Examiner le sinistre" onClick={() => setReview(c)}>
                  {c.claimNumber}
                </Button>
              ) : (
                c.claimNumber
              )}
              <Typography variant="body2" color="text.secondary">
                {date(c.incidentDate)}
              </Typography>
            </TableCell>
            <TableCell>
              {policies.data?.find((p) => p.id === c.policyId)?.numeroContrat ?? c.policyId}
            </TableCell>
            {manager && (
              <TableCell sx={{ minWidth: 140, overflowWrap: 'anywhere' }}>
                {customerName(c)}
              </TableCell>
            )}
            <TableCell>{c.typeSoin ?? '—'}</TableCell>
            <TableCell>{amount(c.claimedAmount)}</TableCell>
            {!pending && (
              <TableCell>{c.approvedAmount == null ? '—' : amount(c.approvedAmount)}</TableCell>
            )}
            <TableCell>
              <Chip size="small" variant="outlined" {...statuses[c.status]} />
            </TableCell>
            {canApprove && (
              <TableCell>
                {people.data &&
                  (people.data.some((p) => p.idAssure === c.idAssure) ? (
                    <Button onClick={() => setDialog(c)}>Approuver</Button>
                  ) : (
                    <Button component={Link} to="/profils">
                      Profil requis
                    </Button>
                  ))}
              </TableCell>
            )}
          </TableRow>
        ))}
      </DataTable>
    );
  }
  return (
    <>
      {notice && (
        <Alert severity="success" onClose={() => setNotice('')}>
          {notice}
        </Alert>
      )}
      <Panel
        title={
          pendingClaims.length
            ? 'Sinistres en attente'
            : history.length
              ? 'Historique des sinistres'
              : customer
                ? 'Mes déclarations'
                : 'Suivi des sinistres'
        }
        action={
          <Box sx={row}>
            <Button
              startIcon={<RefreshCw size={16} />}
              onClick={() => reload(claims, contracts, formulas, profiles)}
            >
              Actualiser
            </Button>
            {customer && (
              <Button
                variant="contained"
                disabled={!policy || !coverage}
                onClick={() => setDialog('claim')}
              >
                Déclarer un sinistre
              </Button>
            )}
          </Box>
        }
      >
        <State query={policies} />
        {customer && <State query={plans} />}
        <State query={people} />
        {customer && people.data && !people.data.some((p) => p.idAssure === subject) && (
          <Alert
            severity="info"
            action={
              <Button component={Link} to="/profils">
                Mon profil
              </Button>
            }
          >
            Créez votre profil de risque pour permettre l’approbation de vos sinistres.
          </Alert>
        )}
        {customer && policies.isSuccess && !policy && (
          <Alert
            severity="info"
            action={
              <Button component={Link} to="/contrats">
                Mes contrats
              </Button>
            }
          >
            Un contrat actif est nécessaire pour déclarer un sinistre.
          </Alert>
        )}
        {customer && policy && plans.isSuccess && !coverage && (
          <Alert severity="warning">La formule du contrat est indisponible.</Alert>
        )}
        <State query={records} />
        {records.data &&
          (pendingClaims.length ? (
            claimTable(pendingClaims, true)
          ) : history.length ? (
            claimTable(history, false)
          ) : (
            <Typography>
              {customer
                ? 'Vous n’avez pas encore déclaré de sinistre.'
                : 'Aucun sinistre enregistré.'}
            </Typography>
          ))}
      </Panel>
      {approval && <FollowUp key={approval.claim.id} approval={approval} />}
      {pendingClaims.length > 0 && history.length > 0 && (
        <Panel title="Historique des sinistres">{claimTable(history, false)}</Panel>
      )}
      {manager && review && (
        <Dialog open fullWidth onClose={() => setReview(undefined)}>
          <DialogTitle>Sinistre {review.claimNumber}</DialogTitle>
          <DialogContent sx={{ overflowWrap: 'anywhere' }}>
            <Typography variant="subtitle2">Assuré · {customerName(review)}</Typography>
            <Typography>
              {review.typeSoin ?? 'Soin non renseigné'} · {date(review.incidentDate)} ·{' '}
              {amount(review.claimedAmount)}
            </Typography>
            <Typography sx={{ mt: 2 }}>{review.description}</Typography>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setReview(undefined)}>Fermer</Button>
          </DialogActions>
        </Dialog>
      )}
      {dialog === 'claim' && policy && coverage && (
        <FormDialog
          title="Déclarer un sinistre"
          close={close}
          action="Déclarer"
          submit={async (form) => {
            const { data } = await api.post<Claim>(claims, {
              policyId: policy.id,
              incidentDate: form.get('date'),
              typeSoin: form.get('soin'),
              description: String(form.get('description')).trim(),
              claimedAmount: Number(form.get('montant')),
            });
            setNotice(
              'Sinistre déclaré · ' +
                data.claimNumber +
                ' · Approbation par un gestionnaire requise.'
            );
            await reload(claims);
          }}
        >
          <TextField
            select
            label="Contrat actif"
            value={policy.id}
            onChange={(e) => setPolicyId(Number(e.target.value))}
          >
            {active.map((c) => (
              <MenuItem key={c.id} value={c.id}>
                {c.numeroContrat} · {c.formuleNom}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            required
            type="date"
            name="date"
            label="Date du sinistre"
            defaultValue={today()}
            slotProps={{ htmlInput: { max: today() } }}
          />
          <TextField
            key={policy.id}
            required
            select
            name="soin"
            label="Soin couvert"
            defaultValue=""
          >
            {coverage.garanties.map((g) => (
              <MenuItem key={g.typeSoin} value={g.typeSoin}>
                {g.typeSoin} · {g.tauxCouverture} %
              </MenuItem>
            ))}
          </TextField>
          <TextField
            required
            type="number"
            name="montant"
            label="Montant réclamé"
            slotProps={{ htmlInput: { min: 0.01, step: 0.01 } }}
          />
          <TextField
            required
            name="description"
            label="Description"
            multiline
            slotProps={{ htmlInput: { maxLength: 1000 } }}
          />
        </FormDialog>
      )}
      {typeof dialog === 'object' && (
        <FormDialog
          title="Approuver le sinistre ?"
          close={close}
          action="Approuver"
          submit={async () => {
            const current = await get<Claim>(claims + '/' + dialog.id);
            if (!isPending(current)) {
              await reload(claims);
              throw new Error('Ce sinistre a déjà été traité.');
            }
            const before = await get<Profile>(profileUrl(current.idAssure));
            await api.patch(claims + '/' + dialog.id + '/status', null, {
              params: { status: 'APPROVED' },
            });
            setNotice('');
            setApproval({ claim: current, before });
            await reload(claims);
          }}
        >
          <Typography sx={{ overflowWrap: 'anywhere' }}>
            {dialog.claimNumber} · {customerName(dialog)}
          </Typography>
          <Typography sx={{ overflowWrap: 'anywhere' }}>{dialog.description}</Typography>
          <Typography>
            {dialog.typeSoin} · {date(dialog.incidentDate)} · {amount(dialog.claimedAmount)}
          </Typography>
          <Typography>Le remboursement sera calculé selon la garantie du contrat.</Typography>
        </FormDialog>
      )}
    </>
  );
}
