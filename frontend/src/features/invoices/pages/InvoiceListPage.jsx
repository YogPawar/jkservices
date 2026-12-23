import { useCallback, useMemo } from "react";
import { useNavigate } from "react-router-dom";

import { Alert, Box, Button, Container, Typography } from "@mui/material";

import AddIcon from "@mui/icons-material/Add";

import { useAuth } from "../../auth/context/AuthContext";

import invoiceApi from "../api/invoiceApi";
import InvoiceSummaryCards from "../components/InvoiceSummaryCards";
import InvoiceFilters from "../components/InvoiceFilters";
import InvoiceTable from "../components/InvoiceTable";
import useInvoiceList from "../hooks/useInvoiceList";

const InvoiceListPage = () => {
  const navigate = useNavigate();
  const { activeBusinessId } = useAuth();

  const loadInvoices = useCallback(
    (filters) => {
      if (!activeBusinessId) {
        throw new Error("Please select a business before viewing invoices.");
      }

      return invoiceApi.getInvoices(activeBusinessId, filters);
    },
    [activeBusinessId],
  );

  const {
    invoices,
    summary,
    filters,
    page,
    pageSize,
    totalElements,
    loading,
    error,
    setPage,
    setPageSize,
    updateFilter,
    clearFilters,
  } = useInvoiceList(loadInvoices);

  const handleView = useCallback(
    (invoice) => {
      navigate(`/invoices/${invoice.id}`);
    },
    [navigate],
  );

  const handleEdit = useCallback(
    (invoice) => {
      navigate(`/invoices/${invoice.id}/edit`);
    },
    [navigate],
  );

  const handleCreate = useCallback(() => {
    navigate("/invoices/new");
  }, [navigate]);

  const hasBusiness = useMemo(
    () => Boolean(activeBusinessId),
    [activeBusinessId],
  );

  return (
    <Container maxWidth="xl" sx={{ py: 3 }}>
      <Box
        display="flex"
        justifyContent="space-between"
        alignItems={{ xs: "flex-start", sm: "center" }}
        flexDirection={{ xs: "column", sm: "row" }}
        gap={2}
        mb={3}
      >
        <Box>
          <Typography variant="h4" fontWeight={700}>
            Invoices
          </Typography>

          <Typography variant="body2" color="text.secondary">
            Manage customer invoices and outstanding payments.
          </Typography>
        </Box>

        <Button
          variant="contained"
          startIcon={<AddIcon />}
          onClick={handleCreate}
          disabled={!hasBusiness}
        >
          Create Invoice
        </Button>
      </Box>

      {!hasBusiness ? (
        <Alert severity="warning">
          No active business selected. Please select a business to view
          invoices.
        </Alert>
      ) : (
        <>
          {summary && (
            <Box mb={3}>
              <InvoiceSummaryCards summary={summary} />
            </Box>
          )}

          <Box mb={3}>
            <InvoiceFilters
              filters={filters}
              onFilterChange={updateFilter}
              onClear={clearFilters}
            />
          </Box>

          {error && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {error}
            </Alert>
          )}

          <InvoiceTable
            invoices={invoices}
            loading={loading}
            onView={handleView}
            onEdit={handleEdit}
            page={page}
            pageSize={pageSize}
            totalElements={totalElements}
            onPageChange={setPage}
            onPageSizeChange={setPageSize}
          />
        </>
      )}
    </Container>
  );
};

export default InvoiceListPage;
