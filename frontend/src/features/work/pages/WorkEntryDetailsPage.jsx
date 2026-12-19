import { useNavigate, useParams } from "react-router-dom";
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Divider,
  Grid,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from "@mui/material";
import ArrowBackIcon from "@mui/icons-material/ArrowBack";

import appConfig from "../../../app/appConfig";
import { useWorkEntry } from "../hooks/useWorkEntries";
import { formatCurrency, formatWorkDate } from "../utils/workEntryMapper";

function Detail({ label, value }) {
  return (
    <Box>
      <Typography variant="body2" color="text.secondary">
        {label}
      </Typography>
      <Typography fontWeight={600} sx={{ mt: 0.5 }}>
        {value || "—"}
      </Typography>
    </Box>
  );
}

export default function WorkEntryDetailsPage() {
  const { farmerId, workEntryId } = useParams();
  const navigate = useNavigate();

  const { entry, loading, error } = useWorkEntry(
    appConfig.businessId,
    farmerId,
    workEntryId,
  );

  if (loading) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: "column", sm: "row" }}
        justifyContent="space-between"
        alignItems={{ sm: "center" }}
        spacing={2}
      >
        <Box>
          <Typography variant="h5" fontWeight={800}>
            Work Entry Details
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Complete details of the recorded work.
          </Typography>
        </Box>

        <Button
          variant="outlined"
          color="inherit"
          startIcon={<ArrowBackIcon />}
          onClick={() => navigate(`/farmers/${farmerId}`)}
        >
          Back to Farmer
        </Button>
      </Stack>

      {error && <Alert severity="error">{error}</Alert>}

      {entry && (
        <>
          <Card>
            <CardContent>
              <Stack spacing={3}>
                <Typography variant="h6" fontWeight={800}>
                  Entry Information
                </Typography>

                <Grid container spacing={3}>
                  <Grid size={{ xs: 12, sm: 6, md: 4 }}>
                    <Detail label="Farmer" value={entry.farmerName} />
                  </Grid>
                  <Grid size={{ xs: 12, sm: 6, md: 4 }}>
                    <Detail
                      label="Work Date"
                      value={formatWorkDate(entry.workDate)}
                    />
                  </Grid>
                  <Grid size={{ xs: 12, sm: 6, md: 4 }}>
                    <Detail label="Location" value={entry.location} />
                  </Grid>
                  <Grid size={12}>
                    <Detail label="Notes" value={entry.notes} />
                  </Grid>
                </Grid>
              </Stack>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Stack spacing={2}>
                <Typography variant="h6" fontWeight={800}>
                  Work Items
                </Typography>

                <Table>
                  <TableHead>
                    <TableRow>
                      <TableCell>#</TableCell>
                      <TableCell>Work Type</TableCell>
                      <TableCell>Subtype</TableCell>
                      <TableCell align="right">Total Work</TableCell>
                      <TableCell align="right">Amount</TableCell>
                    </TableRow>
                  </TableHead>

                  <TableBody>
                    {(entry.items || []).map((item, index) => (
                      <TableRow key={item.id || index}>
                        <TableCell>{item.lineNumber || index + 1}</TableCell>
                        <TableCell>{item.workType}</TableCell>
                        <TableCell>{item.workSubtype || "-"}</TableCell>
                        <TableCell align="right">{item.totalWork}</TableCell>
                        <TableCell align="right">
                          {formatCurrency(item.amount)}
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>

                <Divider />

                <Stack
                  direction="row"
                  justifyContent="flex-end"
                  alignItems="center"
                  spacing={3}
                >
                  <Typography color="text.secondary" fontWeight={600}>
                    Total Amount
                  </Typography>
                  <Typography variant="h5" fontWeight={800} color="primary">
                    {formatCurrency(entry.totalAmount)}
                  </Typography>
                </Stack>
              </Stack>
            </CardContent>
          </Card>
        </>
      )}
    </Stack>
  );
}
