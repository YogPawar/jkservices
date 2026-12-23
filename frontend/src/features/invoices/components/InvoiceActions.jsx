import { Box, Button, Stack, Tooltip } from "@mui/material";

import { ArrowBack, Edit, Print, Cancel } from "@mui/icons-material";

import { INVOICE_STATUS } from "../constants/invoiceConstants";

const InvoiceActions = ({
  invoice,
  onBack,
  onEdit,
  onCancel,
  onPrint,
  loading = false,
}) => {
  if (!invoice) {
    return null;
  }

  const isDraft = invoice.status === INVOICE_STATUS.DRAFT;

  const isCancellable = [
    INVOICE_STATUS.DRAFT,
    INVOICE_STATUS.ISSUED,
    INVOICE_STATUS.PARTIALLY_PAID,
  ].includes(invoice.status);

  const handlePrint = () => {
    if (typeof onPrint === "function") {
      onPrint();
      return;
    }

    window.print();
  };

  return (
    <Box
      display="flex"
      justifyContent="space-between"
      alignItems="center"
      flexWrap="wrap"
      gap={2}
      className="invoice-actions"
      sx={{
        mb: 3,
        "@media print": {
          display: "none",
        },
      }}
    >
      <Button
        variant="outlined"
        startIcon={<ArrowBack />}
        onClick={onBack}
        disabled={loading}
      >
        Back
      </Button>

      <Stack direction="row" spacing={1} flexWrap="wrap">
        {isDraft && (
          <Tooltip title="Edit draft invoice">
            <span>
              <Button
                variant="outlined"
                startIcon={<Edit />}
                onClick={onEdit}
                disabled={loading}
              >
                Edit
              </Button>
            </span>
          </Tooltip>
        )}

        <Button
          variant="contained"
          startIcon={<Print />}
          onClick={handlePrint}
          disabled={loading}
        >
          Print
        </Button>

        {isCancellable && (
          <Button
            variant="outlined"
            color="error"
            startIcon={<Cancel />}
            onClick={onCancel}
            disabled={loading}
          >
            Cancel Invoice
          </Button>
        )}
      </Stack>
    </Box>
  );
};

export default InvoiceActions;
