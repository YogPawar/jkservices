import { useEffect, useState } from "react";

import {
  Alert,
  Box,
  Button,
  CircularProgress,
  IconButton,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Typography,
} from "@mui/material";

import AddIcon from "@mui/icons-material/Add";
import VisibilityIcon from "@mui/icons-material/Visibility";
import HistoryIcon from "@mui/icons-material/History";

import useWorkEntries from "../hooks/useWorkEntries";
import { formatCurrency, formatWorkDate } from "../utils/workEntryMapper";

export default function WorkHistoryTable({
  businessId,
  farmerId,
  onAdd,
  onView,
  refreshKey = 0,
}) {
  const [pagination, setPagination] = useState({
    page: 0,
    size: 20,
  });

  const { entries, totalElements, loading, error, reload } = useWorkEntries(
    businessId,
    farmerId,
    pagination.page,
    pagination.size,
  );

  // Reload work history whenever a new entry is saved.
  useEffect(() => {
    if (refreshKey > 0) {
      reload();
    }
  }, [refreshKey, reload]);

  const handlePageChange = (_, page) => {
    setPagination((current) => ({
      ...current,
      page,
    }));
  };

  const handleRowsPerPageChange = (event) => {
    setPagination({
      page: 0,
      size: Number(event.target.value),
    });
  };

  return (
    <Paper variant="outlined">
      <Stack spacing={2} sx={{ p: 2 }}>
        {/* Header */}
        <Stack
          direction={{ xs: "column", sm: "row" }}
          justifyContent="space-between"
          alignItems={{ sm: "center" }}
          spacing={2}
        >
          <Box>
            <Stack direction="row" alignItems="center" spacing={1}>
              <HistoryIcon color="primary" />

              <Typography variant="h6" fontWeight={800}>
                Work History
              </Typography>
            </Stack>

            <Typography variant="body2" color="text.secondary">
              {totalElements} recorded{" "}
              {totalElements === 1 ? "entry" : "entries"}
            </Typography>
          </Box>

          <Button variant="contained" startIcon={<AddIcon />} onClick={onAdd}>
            Add Work Entry
          </Button>
        </Stack>

        {/* Error */}
        {error && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={reload}>
                Retry
              </Button>
            }
          >
            {error}
          </Alert>
        )}

        {/* Loading */}
        {loading ? (
          <Box
            sx={{
              display: "flex",
              justifyContent: "center",
              py: 5,
            }}
          >
            <CircularProgress />
          </Box>
        ) : entries.length === 0 ? (
          /* Empty State */
          <Box sx={{ textAlign: "center", py: 5 }}>
            <Typography fontWeight={700}>No work history yet</Typography>

            <Typography color="text.secondary" variant="body2" sx={{ mt: 0.5 }}>
              Add the first work entry for this farmer.
            </Typography>

            <Button
              sx={{ mt: 2 }}
              variant="contained"
              startIcon={<AddIcon />}
              onClick={onAdd}
            >
              Add First Work Entry
            </Button>
          </Box>
        ) : (
          /* Work History Table */
          <>
            <TableContainer>
              <Table size="medium">
                <TableHead>
                  <TableRow>
                    <TableCell>Work Date</TableCell>
                    <TableCell>Location</TableCell>
                    <TableCell align="center">Items</TableCell>
                    <TableCell align="right">Total Amount</TableCell>
                    <TableCell align="center">Action</TableCell>
                  </TableRow>
                </TableHead>

                <TableBody>
                  {entries.map((entry) => (
                    <TableRow hover key={entry.id}>
                      <TableCell>
                        <Typography fontWeight={600}>
                          {formatWorkDate(entry.workDate)}
                        </Typography>
                      </TableCell>

                      <TableCell>{entry.location || "—"}</TableCell>

                      <TableCell align="center">
                        {entry.itemCount ?? 0}
                      </TableCell>

                      <TableCell align="right">
                        <Typography fontWeight={700}>
                          {formatCurrency(entry.totalAmount)}
                        </Typography>
                      </TableCell>

                      <TableCell align="center">
                        <IconButton
                          color="primary"
                          aria-label="View work entry"
                          onClick={() => onView(entry.id)}
                        >
                          <VisibilityIcon />
                        </IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>

            {/* Pagination */}
            <TablePagination
              component="div"
              count={totalElements}
              page={pagination.page}
              rowsPerPage={pagination.size}
              rowsPerPageOptions={[10, 20, 50]}
              onPageChange={handlePageChange}
              onRowsPerPageChange={handleRowsPerPageChange}
            />
          </>
        )}
      </Stack>
    </Paper>
  );
}
