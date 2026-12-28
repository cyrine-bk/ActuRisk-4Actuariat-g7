import { CustomerSelect } from './customers';
import { permissions } from './access';
import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { Alert, Box, Button, Chip, Stack, TextField, Typography } from '@mui/material';
import { Calculator } from 'lucide-react';
import { api, message, profiles, profileUrl, useRecords, type Profile, type Score } from './api';
import { ProfileInfo } from './profiles';
import { amount, Panel, row, State } from './ui';

const levels = { LOW: 'Faible', MEDIUM: 'Modéré', HIGH: 'Élevé' };

export function CalculatorForm({ id, recalculate = false }: { id: string; recalculate?: boolean }) {
  const score = useMutation({
    mutationFn: async (params: { basePremium: number; chronicDiseases: number }) =>
      (await api.post<Score>(profileUrl(id) + '/score', null, { params })).data,
  });
  const result = score.data;
  return (
    <Stack spacing={2.5}>
      <Box
        component="form"
        sx={row}
        onChange={() => score.reset()}
        onSubmit={(event) => {
          event.preventDefault();
          const form = new FormData(event.currentTarget);
          score.mutate({
            basePremium: Number(form.get('basePremium')),
            chronicDiseases: Number(form.get('chronicDiseases')),
          });
        }}
      >
        <TextField
          name="basePremium"
          type="number"
          label="Prime annuelle de base"
          required
          defaultValue={500}
          disabled={score.isPending}
          slotProps={{ htmlInput: { min: 0.01, step: 0.01 } }}
        />
        <TextField
          name="chronicDiseases"
          sx={{ width: 210 }}
          type="number"
          label="Maladies chroniques"
          required
          defaultValue={0}
          disabled={score.isPending}
          slotProps={{ htmlInput: { min: 0, max: 10 } }}
        />
        <Button
          type="submit"
          variant="contained"
          size="large"
          startIcon={<Calculator size={19} />}
          loading={score.isPending}
        >
          {recalculate ? 'Recalculer le risque' : 'Calculer le risque'}
        </Button>
      </Box>
      {score.error && <Alert severity="error">{message(score.error)}</Alert>}
      {result && (
        <Box role="status" sx={{ ...row, gap: 3, p: 3, bgcolor: '#edf7f6', borderRadius: 2 }}>
          <Box>
            <Typography variant="body2">Score de risque</Typography>
            <Typography variant="h3" color="primary">
              {result.riskScore} / 100
            </Typography>
          </Box>
          <Chip
            color={
              result.riskLevel === 'LOW'
                ? 'primary'
                : result.riskLevel === 'MEDIUM'
                  ? 'warning'
                  : 'error'
            }
            label={'Risque ' + levels[result.riskLevel].toLowerCase()}
          />
          <Box>
            <Typography variant="body2">Prime ajustée</Typography>
            <Typography variant="h4">{amount(result.adjustedPremium)}</Typography>
          </Box>
          <Box>
            <Typography variant="body2">Sinistres sur 12 mois</Typography>
            <Typography variant="h4">{result.claimsLastYear}</Typography>
          </Box>
          <Typography variant="body2">
            {result.age} ans · IMC {result.bmi.toLocaleString('fr-FR')}
          </Typography>
        </Box>
      )}
    </Stack>
  );
}

export function Evaluation() {
  const query = useRecords<Profile>(profiles);
  const { personal, subject } = permissions();
  const location = useLocation();
  const [id, setId] = useState<string>(location.state?.id ?? '');
  const items = query.data ?? [];
  const p =
    items.find((item) => item.idAssure === (personal ? subject : id)) ??
    (items.length === 1 ? items[0] : undefined);
  return (
    <Panel title={personal ? 'Mon risque et ma prime' : 'Évaluation prédictive'}>
      <State query={query} />
      {query.isSuccess &&
        (!items.length ? (
          <Alert
            severity="info"
            action={
              <Button component={Link} to="/profils">
                {personal ? 'Mon profil' : 'Profils'}
              </Button>
            }
          >
            {personal
              ? 'Créez votre profil pour obtenir votre évaluation.'
              : 'Aucun profil disponible.'}
          </Alert>
        ) : (
          !personal && <CustomerSelect items={items} value={p?.idAssure ?? ''} change={setId} />
        ))}
      {p && (
        <>
          <ProfileInfo profile={p} />
          <CalculatorForm key={p.idAssure + p.dateMiseAJour} id={p.idAssure} />
        </>
      )}
    </Panel>
  );
}
