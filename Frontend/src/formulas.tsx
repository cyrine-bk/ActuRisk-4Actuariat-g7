import { useState } from 'react';
import { Box, Button, MenuItem, TableCell, TableRow, TextField, Typography } from '@mui/material';
import { Plus } from 'lucide-react';
import { api, formulas, reload, useList, type Formula } from './api';
import { amount, DataTable, FormDialog, Panel, row, State } from './ui';

const care = ['HOSPITALISATION', 'CONSULTATION', 'OPTIQUE', 'DENTAIRE'];
const money = { htmlInput: { min: 0.01, step: 0.01 } };

function FormulaForm({ item, close }: { item?: Formula; close: () => void }) {
  // Le PUT remplace toutes les garanties. Conserver les lignes non modifiées.
  const [lines, setLines] = useState(item?.garanties.map((_, i) => i) ?? [0]);
  return (
    <FormDialog
      title={item ? 'Modifier la formule' : 'Créer une formule'}
      close={close}
      submit={async (form) => {
        const values = {
          nom: String(form.get('nom')).trim(),
          primeDeBase: Number(form.get('prime')),
          description: String(form.get('description')).trim(),
          garanties: lines.map((i) => ({
            typeSoin: form.get('soin' + i),
            tauxCouverture: Number(form.get('taux' + i)),
            plafondAnnuel: Number(form.get('plafond' + i)),
          })),
        };
        if (!values.nom) throw new Error('Renseignez le nom de la formule.');
        if (item) await api.put(formulas + '/' + item.id, values);
        else await api.post(formulas, values);
        await reload(formulas);
      }}
    >
      <TextField
        name="nom"
        required
        label="Nom de la formule"
        defaultValue={item?.nom}
        slotProps={{ htmlInput: { maxLength: 100 } }}
      />
      <TextField
        name="prime"
        required
        type="number"
        label="Prime mensuelle"
        defaultValue={item?.primeDeBase}
        slotProps={money}
      />
      <TextField
        name="description"
        label="Description"
        multiline
        defaultValue={item?.description ?? ''}
        slotProps={{ htmlInput: { maxLength: 500 } }}
      />
      {lines.map((i) => {
        const g = item?.garanties[i];
        return (
          <Box key={i} sx={row}>
            <TextField
              fullWidth
              required
              select
              name={'soin' + i}
              label="Soin couvert"
              defaultValue={g?.typeSoin ?? ''}
            >
              {care.map((t) => (
                <MenuItem key={t} value={t}>
                  {t}
                </MenuItem>
              ))}
            </TextField>
            <TextField
              required
              name={'taux' + i}
              type="number"
              label="Taux de couverture (%)"
              defaultValue={g?.tauxCouverture}
              sx={{ flex: 1, minWidth: 190 }}
              slotProps={{ htmlInput: { min: 0, max: 100, step: 'any' } }}
            />
            <TextField
              required
              name={'plafond' + i}
              type="number"
              label="Plafond annuel"
              defaultValue={g?.plafondAnnuel}
              sx={{ flex: 1, minWidth: 160 }}
              slotProps={money}
            />
            {lines.length > 1 && (
              <Button color="error" onClick={() => setLines(lines.filter((n) => n !== i))}>
                Retirer la garantie
              </Button>
            )}
          </Box>
        );
      })}
      <Button
        startIcon={<Plus size={16} />}
        onClick={() => setLines([...lines, Math.max(item?.garanties.length ?? 0, ...lines) + 1])}
      >
        Ajouter une garantie
      </Button>
    </FormDialog>
  );
}

export function Formulas() {
  const query = useList<Formula>(formulas);
  const [edit, setEdit] = useState<Formula | 'new'>();
  const [remove, setRemove] = useState<Formula>();
  return (
    <Panel
      title="Formules et garanties"
      action={
        <Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setEdit('new')}>
          Créer une formule
        </Button>
      }
    >
      <State query={query} />
      {query.data && (
        <DataTable
          headers={['Formule', 'Prime mensuelle', 'Garanties et plafonds annuels', 'Actions']}
          empty={!query.data.length ? 'Aucune formule enregistrée.' : undefined}
        >
          {query.data.map((f) => (
            <TableRow key={f.id}>
              <TableCell sx={{ overflowWrap: 'anywhere' }}>
                <Typography variant="subtitle2">{f.nom}</Typography>
                {f.description}
              </TableCell>
              <TableCell>{amount(f.primeDeBase)}</TableCell>
              <TableCell>
                {f.garanties.map((g, i) => (
                  <Typography variant="body2" key={i}>
                    {g.typeSoin} · {g.tauxCouverture} % · {amount(g.plafondAnnuel)}
                  </Typography>
                ))}
              </TableCell>
              <TableCell>
                <Button onClick={() => setEdit(f)}>Modifier</Button>
                <Button color="error" onClick={() => setRemove(f)}>
                  Supprimer
                </Button>
              </TableCell>
            </TableRow>
          ))}
        </DataTable>
      )}
      {edit && (
        <FormulaForm item={edit === 'new' ? undefined : edit} close={() => setEdit(undefined)} />
      )}
      {remove && (
        <FormDialog
          title="Supprimer la formule ?"
          danger
          action="Supprimer"
          close={() => setRemove(undefined)}
          submit={async () => {
            await api.delete(formulas + '/' + remove.id);
            await reload(formulas);
          }}
        >
          La formule « {remove.nom} » sera supprimée si aucun contrat ne l’utilise.
        </FormDialog>
      )}
    </Panel>
  );
}
