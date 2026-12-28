import { CustomerSelect, useCustomers } from './customers';
import { permissions } from './access';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import {
  Box,
  Button,
  Checkbox,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  MenuItem,
  Stack,
  TableCell,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { ArrowUpRight, Plus } from 'lucide-react';
import { api, get, profiles, profileUrl, reload, useRecords, type Profile } from './api';
import { DataTable, date, FormDialog, Panel, row, State, today } from './ui';

const levels = { FAIBLE: 'Faible', MOYEN: 'Moyen', ELEVE: 'Élevé' };

export function ProfileInfo({ profile: p }: { profile: Profile }) {
  return (
    <Box
      sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit,minmax(135px,1fr))', gap: 2 }}
    >
      {[
        ['Naissance', date(p.dateNaissance)],
        ['Taille', p.tailleCm + ' cm'],
        ['Poids', p.poidsKg + ' kg'],
        ['Fumeur', p.fumeur ? 'Oui' : 'Non'],
        ['Activité physique', levels[p.niveauActivite]],
        ['Sinistres approuvés', p.nombreSinistres],
        ['Dernier sinistre', date(p.dernierSinistreDate)],
      ].map(([label, value]) => (
        <Box key={label}>
          <Typography variant="body2" color="text.secondary">
            {label}
          </Typography>
          <Typography variant="subtitle1">{value}</Typography>
        </Box>
      ))}
    </Box>
  );
}

function Details({ id, name, close }: { id: string; name: string; close: () => void }) {
  const query = useQuery({ queryKey: [profiles, id], queryFn: () => get<Profile>(profileUrl(id)) });
  return (
    <Dialog open fullWidth onClose={close}>
      <DialogTitle>Profil de risque</DialogTitle>
      <DialogContent>
        <Stack spacing={2}>
          <Typography sx={{ overflowWrap: 'anywhere' }}>{name}</Typography>
          <State query={query} />
          {query.data && <ProfileInfo profile={query.data} />}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 3 }}>
        <Button onClick={close}>Fermer</Button>
        <Button component={Link} to="/evaluation" state={{ id }} variant="contained">
          Évaluer le risque
        </Button>
      </DialogActions>
    </Dialog>
  );
}

function ProfileForm({
  profile,
  close,
  existing = [],
}: {
  profile?: Profile;
  close: () => void;
  existing?: Profile[];
}) {
  const { manageProfiles: manager, subject, personal } = permissions();
  const { directory, label } = useCustomers();
  const [selected, setSelected] = useState('');
  const [manual, setManual] = useState(false);
  const available =
    directory.data?.filter((person) => !existing.some((p) => p.idAssure === person.idAssure)) ?? [];
  const byReference = manual || (!directory.isLoading && !available.length);

  return (
    <FormDialog
      title={
        personal
          ? profile
            ? 'Modifier mon profil'
            : 'Créer mon profil'
          : profile
            ? 'Modifier le profil'
            : 'Créer un profil'
      }
      close={close}
      submit={async (form) => {
        const data = {
          dateNaissance: form.get('dateNaissance'),
          tailleCm: Number(form.get('tailleCm')),
          poidsKg: Number(form.get('poidsKg')),
          fumeur: form.has('fumeur'),
          niveauActivite: form.get('niveauActivite'),
        };
        if (data.poidsKg <= 0 || String(data.dateNaissance) >= today())
          throw new Error('Vérifiez le poids et la date de naissance.');
        if (profile) await api.put(profileUrl(profile.idAssure), data);
        else {
          const idAssure = personal ? subject : byReference ? form.get('idAssure') : selected;
          if (!idAssure) throw new Error('Choisissez un assuré.');
          await api.post(profiles, { ...data, idAssure });
        }
        await reload(profiles);
      }}
    >
      {manager &&
        (profile ? (
          <Typography>{label(profile.idAssure, profile.id)}</Typography>
        ) : (
          <>
            {byReference ? (
              <TextField
                name="idAssure"
                label="Référence de l’assuré"
                required
                helperText="Utilisez la référence existante du dossier si l’assuré ne figure pas dans la liste."
                slotProps={{ htmlInput: { pattern: '(?!\\.{1,2}$)[^\\/\\s]+', maxLength: 255 } }}
              />
            ) : (
              <CustomerSelect items={available} value={selected} change={setSelected} />
            )}
            {!!available.length && (
              <Button onClick={() => setManual(!manual)}>
                {manual ? 'Choisir un assuré' : 'Saisir une référence existante'}
              </Button>
            )}
          </>
        ))}
      <TextField
        label="Date de naissance"
        name="dateNaissance"
        required
        type="date"
        defaultValue={profile?.dateNaissance}
        slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: today() } }}
      />
      <Stack direction="row" spacing={2}>
        <TextField
          fullWidth
          required
          label="Taille (cm)"
          name="tailleCm"
          type="number"
          defaultValue={profile?.tailleCm}
          slotProps={{ htmlInput: { min: 1 } }}
        />
        <TextField
          fullWidth
          required
          label="Poids (kg)"
          name="poidsKg"
          type="number"
          defaultValue={profile?.poidsKg}
          slotProps={{ htmlInput: { min: 0, step: 'any' } }}
        />
      </Stack>
      <TextField
        select
        required
        label="Activité physique"
        name="niveauActivite"
        defaultValue={profile?.niveauActivite ?? ''}
      >
        {Object.entries(levels).map(([v, label]) => (
          <MenuItem key={v} value={v}>
            {label}
          </MenuItem>
        ))}
      </TextField>
      <FormControlLabel
        label="Fumeur"
        control={<Checkbox name="fumeur" defaultChecked={profile?.fumeur} />}
      />
    </FormDialog>
  );
}

type DialogState = { mode: 'create' } | { mode: 'view' | 'edit' | 'delete'; profile: Profile };

export function Profiles({ recent = false }: { recent?: boolean }) {
  const { manageProfiles: manager, personal, manageParameters: actuary } = permissions();
  const { label, searchText } = useCustomers();
  const query = useRecords<Profile>(profiles);
  const [dialog, setDialog] = useState<DialogState>();
  const [search, setSearch] = useState('');
  const close = () => setDialog(undefined);
  const all = query.data ?? [];
  const visible = recent
    ? [...all].sort((a, b) => b.dateMiseAJour.localeCompare(a.dateMiseAJour)).slice(0, 5)
    : all.filter((p) => searchText(p).toLowerCase().includes(search.trim().toLowerCase()));
  if (personal) {
    const profile = all[0];
    return (
      <Panel
        title={recent ? 'Mon profil de risque' : 'Informations personnelles'}
        action={
          recent ? (
            <Button component={Link} to="/profils" endIcon={<ArrowUpRight size={17} />}>
              Voir mon profil
            </Button>
          ) : (
            query.isSuccess && (
              <Button
                variant="contained"
                onClick={() => setDialog(profile ? { mode: 'edit', profile } : { mode: 'create' })}
              >
                {profile ? 'Modifier mon profil' : 'Créer mon profil'}
              </Button>
            )
          )
        }
      >
        <State query={query} />
        {profile ? (
          <ProfileInfo profile={profile} />
        ) : (
          query.isSuccess && (
            <Typography>
              Complétez votre profil pour calculer votre risque et votre prime ajustée.
            </Typography>
          )
        )}
        {dialog && <ProfileForm profile={profile} close={close} />}
      </Panel>
    );
  }
  return (
    <Panel
      title={
        recent
          ? 'Profils récemment mis à jour'
          : manager
            ? 'Dossiers des assurés'
            : 'Facteurs individuels'
      }
      action={
        recent ? (
          <Button component={Link} to="/profils" endIcon={<ArrowUpRight size={17} />}>
            Voir les profils
          </Button>
        ) : (
          manager && (
            <Button
              variant="contained"
              startIcon={<Plus size={18} />}
              onClick={() => setDialog({ mode: 'create' })}
            >
              Créer un profil
            </Button>
          )
        )
      }
    >
      {!recent && (
        <TextField
          label="Rechercher un assuré par nom, nom d’utilisateur ou référence"
          size="small"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      )}
      <State query={query} />
      {query.data && (
        <DataTable
          headers={[
            'Assuré',
            ...(actuary && !recent ? ['Fumeur'] : []),
            'Activité',
            'Sinistres approuvés',
            'Dernier sinistre',
            'Actions',
          ]}
          empty={!visible.length ? 'Aucun profil trouvé.' : undefined}
        >
          {visible.map((p) => (
            <TableRow key={p.id}>
              <TableCell sx={{ minWidth: 155, overflowWrap: 'anywhere', fontWeight: 600 }}>
                {label(p.idAssure, p.id)}
              </TableCell>
              {actuary && !recent && <TableCell>{p.fumeur ? 'Oui' : 'Non'}</TableCell>}
              <TableCell>{levels[p.niveauActivite]}</TableCell>
              <TableCell>
                <Chip
                  size="small"
                  label={p.nombreSinistres}
                  sx={{ bgcolor: 'primary.lighter', color: 'primary.dark', fontWeight: 700 }}
                />
              </TableCell>
              <TableCell>{date(p.dernierSinistreDate)}</TableCell>
              <TableCell>
                <Box sx={{ ...row, gap: 0 }}>
                  <Button size="small" onClick={() => setDialog({ mode: 'view', profile: p })}>
                    Voir
                  </Button>
                  {!recent && actuary && (
                    <Button
                      size="small"
                      component={Link}
                      to="/evaluation"
                      state={{ id: p.idAssure }}
                    >
                      Évaluer
                    </Button>
                  )}
                  {!recent && manager && (
                    <Button size="small" onClick={() => setDialog({ mode: 'edit', profile: p })}>
                      Modifier
                    </Button>
                  )}
                  {!recent && manager && (
                    <Button
                      size="small"
                      color="error"
                      onClick={() => setDialog({ mode: 'delete', profile: p })}
                    >
                      Supprimer
                    </Button>
                  )}
                </Box>
              </TableCell>
            </TableRow>
          ))}
        </DataTable>
      )}
      {dialog?.mode === 'view' && (
        <Details
          name={label(dialog.profile.idAssure, dialog.profile.id)}
          id={dialog.profile.idAssure}
          close={close}
        />
      )}
      {(dialog?.mode === 'create' || dialog?.mode === 'edit') && (
        <ProfileForm
          existing={all}
          profile={dialog.mode === 'edit' ? dialog.profile : undefined}
          close={close}
        />
      )}
      {dialog?.mode === 'delete' && (
        <FormDialog
          title="Supprimer le profil ?"
          danger
          action="Supprimer"
          close={close}
          submit={async () => {
            await api.delete(profileUrl(dialog.profile.idAssure));
            await reload(profiles);
          }}
        >
          <Typography sx={{ overflowWrap: 'anywhere' }}>
            Le profil de {label(dialog.profile.idAssure, dialog.profile.id)} sera supprimé
            définitivement.
          </Typography>
        </FormDialog>
      )}
    </Panel>
  );
}
