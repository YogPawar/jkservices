import { Box, Button, Grid, MenuItem, TextField } from "@mui/material";

import {
  INVOICE_STATUS_OPTIONS,
  INVOICE_SORT_OPTIONS,
} from "../constants/invoiceConstants";

const InvoiceFilters = ({ filters, onFilterChange, onClear }) => {
  const handleChange = (field) => (event) => {
    onFilterChange(field, event.target.value);
  };

  return (
    <Box>
      <Grid container spacing={2}>
        <Grid item xs={12} sm={6} md={4}>
          <TextField
            fullWidth
            size="small"
            label="Search Invoice / Farmer"
            placeholder="Enter invoice number or farmer name"
            value={filters.search ?? ""}
            onChange={handleChange("search")}
          />
        </Grid>

        <Grid item xs={12} sm={6} md={4}>
          <TextField
            select
            fullWidth
            size="small"
            label="Invoice Status"
            value={filters.status ?? ""}
            onChange={handleChange("status")}
          >
            <MenuItem value="">All Statuses</MenuItem>

            {INVOICE_STATUS_OPTIONS.map((option) => (
              <MenuItem key={option.value} value={option.value}>
                {option.label}
              </MenuItem>
            ))}
          </TextField>
        </Grid>

        <Grid item xs={12} sm={6} md={4}>
          <TextField
            select
            fullWidth
            size="small"
            label="Sort By"
            value={filters.sortBy ?? "DATE_DESC"}
            onChange={handleChange("sortBy")}
          >
            {INVOICE_SORT_OPTIONS.map((option) => (
              <MenuItem key={option.value} value={option.value}>
                {option.label}
              </MenuItem>
            ))}
          </TextField>
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <TextField
            fullWidth
            type="date"
            size="small"
            label="From Date"
            value={filters.fromDate ?? ""}
            onChange={handleChange("fromDate")}
            slotProps={{
              inputLabel: { shrink: true },
            }}
          />
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <TextField
            fullWidth
            type="date"
            size="small"
            label="To Date"
            value={filters.toDate ?? ""}
            onChange={handleChange("toDate")}
            slotProps={{
              inputLabel: { shrink: true },
            }}
          />
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <TextField
            fullWidth
            type="number"
            size="small"
            label="Minimum Amount"
            value={filters.minAmount ?? ""}
            onChange={handleChange("minAmount")}
            inputProps={{ min: 0, step: "0.01" }}
          />
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <TextField
            fullWidth
            type="number"
            size="small"
            label="Maximum Amount"
            value={filters.maxAmount ?? ""}
            onChange={handleChange("maxAmount")}
            inputProps={{ min: 0, step: "0.01" }}
          />
        </Grid>

        <Grid item xs={12} display="flex" justifyContent="flex-end">
          <Button variant="outlined" color="inherit" onClick={onClear}>
            Clear Filters
          </Button>
        </Grid>
      </Grid>
    </Box>
  );
};

export default InvoiceFilters;
