import { useState, type ReactNode } from 'react';
import {
  Alert,
  Button,
  Card,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { message } from './api';

export const date = (value: string | null) =>
  value ? value.split('-').reverse().join('/') : 'Aucun';
export const amount = (value: number) =>
  value.toLocaleString('fr-FR', { minimumFractionDigits: 2 });
export const today = () => new Date().toISOString().slice(0, 10);
export const row = { display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: 1.5 } as const;

export function State({
  query,
}: {
  query: { isFetching: boolean; error: unknown; refetch: () => unknown };
}) {
  if (query.isFetching) return <LinearProgress aria-label="Chargement" />;
  if (query.error)
    return (
      <Alert severity="error" action={<Button onClick={() => query.refetch()}>Réessayer</Button>}>
        {message(query.error)}
      </Alert>
    );
  return null;
}

export function Panel({
  title,
  action,
  children,
}: {
  title: string;
  action?: ReactNode;
  children: ReactNode;
}) {
  return (
    <Card sx={{ p: { xs: 2, sm: 3 } }}>
      <Stack spacing={2.5}>
        <Stack direction="row" sx={{ ...row, justifyContent: 'space-between' }}>
          <Typography variant="h6">{title}</Typography>
          {action}
        </Stack>
        {children}
      </Stack>
    </Card>
  );
}

export function DataTable({
  headers,
  children,
  empty,
}: {
  headers: string[];
  children: ReactNode;
  empty?: string;
}) {
  if (empty)
    return (
      <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
        {empty}
      </Typography>
    );
  return (
    <TableContainer>
      <Table>
        <TableHead>
          <TableRow>
            {headers.map((h) => (
              <TableCell key={h} sx={{ whiteSpace: 'nowrap' }}>
                {h}
              </TableCell>
            ))}
          </TableRow>
        </TableHead>
        <TableBody>{children}</TableBody>
      </Table>
    </TableContainer>
  );
}

export function FormDialog({
  title,
  children,
  submit,
  close,
  action = 'Enregistrer',
  danger = false,
}: {
  title: string;
  children: ReactNode;
  submit: (form: FormData) => Promise<unknown>;
  close: () => void;
  action?: string;
  danger?: boolean;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  return (
    <Dialog open fullWidth maxWidth="sm" onClose={busy ? undefined : close}>
      <form
        onSubmit={async (e) => {
          e.preventDefault();
          if (busy) return;
          setBusy(true);
          try {
            await submit(new FormData(e.currentTarget));
            close();
          } catch (err) {
            setError(message(err));
            setBusy(false);
          }
        }}
      >
        <DialogTitle>{title}</DialogTitle>
        <DialogContent>
          <Stack spacing={2.5} sx={{ pt: 1 }}>
            {children}
            {error && <Alert severity="error">{error}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 3 }}>
          <Button color="inherit" disabled={busy} onClick={close}>
            Annuler
          </Button>
          <Button
            type="submit"
            variant="contained"
            color={danger ? 'error' : 'primary'}
            loading={busy}
          >
            {action}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
