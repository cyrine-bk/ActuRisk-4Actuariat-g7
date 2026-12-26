import { permissions } from './access';
import { useState } from 'react';
import {
  Button,
  Chip,
  FormControlLabel,
  Switch,
  TableCell,
  TableRow,
  TextField,
} from '@mui/material';
import { Plus } from 'lucide-react';
import { api, parameters, reload, useList, type Parameter } from './api';
import { DataTable, FormDialog, Panel, State } from './ui';

export function Parameters() {
  const { manageParameters: actuary } = permissions();
  const query = useList<Parameter>(parameters);
  const [edit, setEdit] = useState<Parameter | 'new'>();
  const [remove, setRemove] = useState<Parameter>();
  const item = edit === 'new' ? undefined : edit;
  return (
    <Panel
      title="Facteurs de risque"
      action={
        actuary && (
          <Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setEdit('new')}>
            Créer un paramètre
          </Button>
        )
      }
    >
      <State query={query} />
      {query.data && (
        <DataTable
          headers={['Facteur', 'Poids', 'Seuil', 'État', ...(actuary ? ['Actions'] : [])]}
          empty={!query.data.length ? 'Aucun paramètre enregistré.' : undefined}
        >
          {query.data.map((p) => (
            <TableRow key={p.id}>
              <TableCell sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>{p.facteur}</TableCell>
              <TableCell>{p.poids}</TableCell>
              <TableCell>{p.seuil}</TableCell>
              <TableCell>
                <Chip
                  label={p.actif ? 'Actif' : 'Inactif'}
                  color={p.actif ? 'primary' : 'default'}
                  size="small"
                />
              </TableCell>
              {actuary && (
                <TableCell>
                  <Button onClick={() => setEdit(p)}>Modifier</Button>
                  {p.actif && (
                    <Button color="error" onClick={() => setRemove(p)}>
                      Désactiver
                    </Button>
                  )}
                </TableCell>
              )}
            </TableRow>
          ))}
        </DataTable>
      )}
      {edit && (
        <FormDialog
          title={item ? 'Modifier le paramètre' : 'Créer un paramètre'}
          close={() => setEdit(undefined)}
          submit={async (form) => {
            const values = {
              poids: Number(form.get('poids')),
              seuil: Number(form.get('seuil')),
              actif: form.has('actif'),
            };
            if (item) await api.put(parameters + '/' + item.id, values);
            else
              await api.post(parameters, {
                ...values,
                facteur: String(form.get('facteur')).trim(),
              });
            await reload(parameters);
          }}
        >
          <TextField
            name="facteur"
            required
            disabled={!!item}
            label="Code du facteur"
            defaultValue={item?.facteur}
            slotProps={{ htmlInput: { maxLength: 255 } }}
          />
          <TextField
            name="poids"
            required
            type="number"
            label="Poids"
            defaultValue={item?.poids}
            slotProps={{ htmlInput: { min: 0, step: 'any' } }}
          />
          <TextField
            name="seuil"
            required
            type="number"
            label="Seuil"
            defaultValue={item?.seuil}
            slotProps={{ htmlInput: { min: 0, step: 'any' } }}
          />
          <FormControlLabel
            label="Actif"
            control={<Switch name="actif" defaultChecked={item?.actif ?? true} />}
          />
        </FormDialog>
      )}
      {remove && (
        <FormDialog
          title="Désactiver le paramètre ?"
          danger
          action="Désactiver"
          close={() => setRemove(undefined)}
          submit={async () => {
            await api.delete(parameters + '/' + remove.id);
            await reload(parameters);
          }}
        >
          Le facteur {remove.facteur} restera dans l’historique et pourra être réactivé.
        </FormDialog>
      )}
    </Panel>
  );
}
