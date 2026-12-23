import { useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Grid,
  IconButton,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from "@mui/material";

import AddIcon from "@mui/icons-material/Add";
import RefreshIcon from "@mui/icons-material/Refresh";
import VisibilityOutlinedIcon from "@mui/icons-material/VisibilityOutlined";
import WorkHistoryIcon from "@mui/icons-material/WorkHistory";
import FilterAltOutlinedIcon from "@mui/icons-material/FilterAltOutlined";
import ClearAllIcon from "@mui/icons-material/ClearAll";
import SearchIcon from "@mui/icons-material/Search";

import { useAuth } from "../../auth/context/AuthContext";
import { useBusinessWorkEntries } from "../hooks/useWorkEntries";

const DEFAULT_FILTERS = {
  search: "",
  fromDate: "",
  toDate: "",
  minAmount: "",
  maxAmount: "",
  sortBy: "DATE_DESC",
};

function formatDate(value) {
  if (!value) return "—";

  if (Array.isArray(value)) {
    const [year, month, day] = value;

    return `${String(day).padStart(2, "0")}/${String(month).padStart(2, "0")}/${year}`;
  }

  const date = new Date(`${value}T00:00:00`);

  if (Number.isNaN(date.getTime())) return value;

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatAmount(value) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value) || 0);
}

export default function WorkListPage() {
  const navigate = useNavigate();

  const { activeBusinessId, isInitializing } = useAuth();

  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);

  const [filters, setFilters] = useState({ ...DEFAULT_FILTERS });
  const [appliedFilters, setAppliedFilters] = useState({
    ...DEFAULT_FILTERS,
  });
  const [validationError, setValidationError] = useState("");

  const {
    entries = [],
    totalElements = 0,
    loading,
    error,
    reload,
  } = useBusinessWorkEntries(
    activeBusinessId,
    page,
    rowsPerPage,
    appliedFilters,
  );

  const handleFilterChange = (event) => {
    const { name, value } = event.target;

    setFilters((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleApplyFilters = (event) => {
    event.preventDefault();
    setValidationError("");

    if (
      filters.fromDate &&
      filters.toDate &&
      filters.fromDate > filters.toDate
    ) {
      setValidationError("From date cannot be later than To date.");
      return;
    }

    if (
      filters.minAmount !== "" &&
      filters.maxAmount !== "" &&
      Number(filters.minAmount) > Number(filters.maxAmount)
    ) {
      setValidationError(
        "Minimum amount cannot be greater than maximum amount.",
      );
      return;
    }

    if (
      (filters.minAmount !== "" && Number(filters.minAmount) < 0) ||
      (filters.maxAmount !== "" && Number(filters.maxAmount) < 0)
    ) {
      setValidationError("Amount cannot be negative.");
      return;
    }

    setAppliedFilters({ ...filters });
    setPage(0);
  };

  const handleClearFilters = () => {
    setFilters({ ...DEFAULT_FILTERS });
    setAppliedFilters({ ...DEFAULT_FILTERS });
    setValidationError("");
    setPage(0);
  };

  const handlePageChange = (_, newPage) => {
    setPage(newPage);
  };

  const handleRowsPerPageChange = (event) => {
    setRowsPerPage(Number(event.target.value));
    setPage(0);
  };

  const handleView = (entry) => {
    navigate(`/farmers/${entry.farmerId}/work-entries/${entry.id}`);
  };

  const hasActiveFilters = Object.entries(appliedFilters).some(
    ([key, value]) =>
      key === "sortBy" ? value !== DEFAULT_FILTERS.sortBy : value !== "",
  );

  if (isInitializing) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (!activeBusinessId) {
    return (
      <Stack spacing={2}>
        <Alert severity="warning">
          No active business selected. Please select a business before viewing
          work entries.
        </Alert>

        <Button
          variant="outlined"
          color="inherit"
          onClick={() => navigate("/")}
          sx={{ alignSelf: "flex-start" }}
        >
          Back to Dashboard
        </Button>
      </Stack>
    );
  }

  return (
    <Stack spacing={3}>
      {/* Header */}
      <Stack
        direction={{ xs: "column", sm: "row" }}
        justifyContent="space-between"
        alignItems={{ xs: "stretch", sm: "center" }}
        spacing={2}
      >
        <Box>
          <Typography variant="h4" fontWeight={800}>
            Work List
          </Typography>

          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Search, filter and manage farmer work entries.
          </Typography>
        </Box>

        <Stack direction="row" spacing={1}>
          <Button
            variant="outlined"
            color="inherit"
            startIcon={<RefreshIcon />}
            onClick={reload}
            disabled={loading}
          >
            Refresh
          </Button>

          <Button
            variant="contained"
            startIcon={<AddIcon />}
            onClick={() => navigate("/work/new")}
          >
            Add Work
          </Button>
        </Stack>
      </Stack>

      {/* Filters */}
      <Card variant="outlined">
        <CardContent>
          <Stack spacing={2}>
            <Stack direction="row" alignItems="center" spacing={1}>
              <FilterAltOutlinedIcon color="action" />

              <Typography variant="h6" fontWeight={700}>
                Search & Filters
              </Typography>
            </Stack>

            <Box component="form" onSubmit={handleApplyFilters}>
              <Grid container spacing={2}>
                <Grid size={{ xs: 12, md: 6 }}>
                  <TextField
                    fullWidth
                    size="small"
                    label="Search Farmer"
                    name="search"
                    value={filters.search}
                    onChange={handleFilterChange}
                    placeholder="Farmer name or farmer code"
                    InputProps={{
                      startAdornment: (
                        <SearchIcon color="action" sx={{ mr: 1 }} />
                      ),
                    }}
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <TextField
                    fullWidth
                    size="small"
                    type="date"
                    label="From Date"
                    name="fromDate"
                    value={filters.fromDate}
                    onChange={handleFilterChange}
                    InputLabelProps={{ shrink: true }}
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <TextField
                    fullWidth
                    size="small"
                    type="date"
                    label="To Date"
                    name="toDate"
                    value={filters.toDate}
                    onChange={handleFilterChange}
                    InputLabelProps={{ shrink: true }}
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <TextField
                    fullWidth
                    size="small"
                    type="number"
                    label="Minimum Amount"
                    name="minAmount"
                    value={filters.minAmount}
                    onChange={handleFilterChange}
                    inputProps={{ min: 0, step: "0.01" }}
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <TextField
                    fullWidth
                    size="small"
                    type="number"
                    label="Maximum Amount"
                    name="maxAmount"
                    value={filters.maxAmount}
                    onChange={handleFilterChange}
                    inputProps={{ min: 0, step: "0.01" }}
                  />
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <TextField
                    fullWidth
                    select
                    size="small"
                    label="Sort By"
                    name="sortBy"
                    value={filters.sortBy}
                    onChange={handleFilterChange}
                  >
                    <MenuItem value="DATE_DESC">Newest First</MenuItem>
                    <MenuItem value="DATE_ASC">Oldest First</MenuItem>
                    <MenuItem value="AMOUNT_DESC">Highest Amount</MenuItem>
                    <MenuItem value="AMOUNT_ASC">Lowest Amount</MenuItem>
                  </TextField>
                </Grid>

                <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                  <Stack direction="row" spacing={1} sx={{ height: "100%" }}>
                    <Button
                      type="submit"
                      variant="contained"
                      fullWidth
                      startIcon={<FilterAltOutlinedIcon />}
                    >
                      Apply
                    </Button>

                    <Tooltip title="Clear all filters">
                      <IconButton
                        color="default"
                        onClick={handleClearFilters}
                        sx={{
                          border: 1,
                          borderColor: "divider",
                          borderRadius: 1,
                        }}
                      >
                        <ClearAllIcon />
                      </IconButton>
                    </Tooltip>
                  </Stack>
                </Grid>
              </Grid>
            </Box>

            {validationError && (
              <Alert severity="warning">{validationError}</Alert>
            )}

            {hasActiveFilters && (
              <Typography variant="body2" color="text.secondary">
                Filters are applied. Use Clear to view all work entries.
              </Typography>
            )}
          </Stack>
        </CardContent>
      </Card>

      {/* API Error */}
      {error && (
        <Alert
          severity="error"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={reload}
              disabled={loading}
            >
              Retry
            </Button>
          }
        >
          {typeof error === "string"
            ? error
            : error.message || "Unable to load work entries."}
        </Alert>
      )}

      {/* Work Entries */}
      <Card variant="outlined">
        <CardContent sx={{ p: 0 }}>
          <Box sx={{ px: 2.5, py: 2 }}>
            <Stack
              direction="row"
              alignItems="center"
              justifyContent="space-between"
            >
              <Stack direction="row" alignItems="center" spacing={1}>
                <WorkHistoryIcon color="action" />

                <Typography variant="h6" fontWeight={700}>
                  Work Entries
                </Typography>
              </Stack>

              <Typography variant="body2" color="text.secondary">
                {totalElements} {totalElements === 1 ? "entry" : "entries"}
              </Typography>
            </Stack>
          </Box>

          <TableContainer>
            <Table sx={{ minWidth: 850 }}>
              <TableHead>
                <TableRow sx={{ backgroundColor: "action.hover" }}>
                  <TableCell>Farmer</TableCell>
                  <TableCell>Work Date</TableCell>
                  <TableCell>Location</TableCell>
                  <TableCell align="center">Items</TableCell>
                  <TableCell align="right">Total Amount</TableCell>
                  <TableCell align="center">Action</TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {loading ? (
                  <TableRow>
                    <TableCell colSpan={6} align="center" sx={{ py: 6 }}>
                      <CircularProgress size={28} />

                      <Typography
                        variant="body2"
                        color="text.secondary"
                        sx={{ mt: 1 }}
                      >
                        Loading work entries...
                      </Typography>
                    </TableCell>
                  </TableRow>
                ) : entries.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6} align="center" sx={{ py: 6 }}>
                      <WorkHistoryIcon
                        sx={{ fontSize: 42, color: "text.disabled" }}
                      />

                      <Typography fontWeight={600} sx={{ mt: 1 }}>
                        No work entries found
                      </Typography>

                      <Typography
                        variant="body2"
                        color="text.secondary"
                        sx={{ mt: 0.5, mb: 2 }}
                      >
                        Try changing your filters or add a new work entry.
                      </Typography>

                      <Button
                        variant="contained"
                        size="small"
                        startIcon={<AddIcon />}
                        onClick={() => navigate("/work/new")}
                      >
                        Add Work Entry
                      </Button>
                    </TableCell>
                  </TableRow>
                ) : (
                  entries.map((entry) => (
                    <TableRow key={entry.id} hover>
                      <TableCell>
                        <Typography fontWeight={600}>
                          {entry.farmerName || "Unnamed Farmer"}
                        </Typography>

                        <Typography variant="caption" color="text.secondary">
                          Entry #{entry.id}
                        </Typography>
                      </TableCell>

                      <TableCell>{formatDate(entry.workDate)}</TableCell>

                      <TableCell>{entry.location || "—"}</TableCell>

                      <TableCell align="center">
                        {entry.itemCount ?? 0}
                      </TableCell>

                      <TableCell align="right">
                        <Typography fontWeight={700}>
                          {formatAmount(entry.totalAmount)}
                        </Typography>
                      </TableCell>

                      <TableCell align="center">
                        <Tooltip title="View work items">
                          <IconButton
                            color="primary"
                            onClick={() => handleView(entry)}
                            aria-label={`View work entry ${entry.id}`}
                          >
                            <VisibilityOutlinedIcon />
                          </IconButton>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </TableContainer>

          <TablePagination
            component="div"
            count={totalElements}
            page={page}
            onPageChange={handlePageChange}
            rowsPerPage={rowsPerPage}
            onRowsPerPageChange={handleRowsPerPageChange}
            rowsPerPageOptions={[5, 10, 20, 50]}
            disabled={loading}
          />
        </CardContent>
      </Card>
    </Stack>
  );
}
