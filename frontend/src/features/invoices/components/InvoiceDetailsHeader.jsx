import { Box, Chip, Divider, Paper, Stack, Typography } from "@mui/material";

import InvoiceStatusChip from "./InvoiceStatusChip";
import { formatDate, formatDateTime } from "../utils/invoiceFormatters";

const InvoiceDetailsHeader = ({ invoice }) => {
  if (!invoice) {
    return null;
  }

  const details = [
    {
      label: "Invoice Date",
      value: formatDate(invoice.invoiceDate),
    },
    {
      label: "Due Date",
      value: invoice.dueDate ? formatDate(invoice.dueDate) : "Not specified",
    },
    {
      label: "Billing Period",
      value:
        invoice.billingPeriodStart && invoice.billingPeriodEnd
          ? `${formatDate(invoice.billingPeriodStart)} - ${formatDate(invoice.billingPeriodEnd)}`
          : "Not specified",
    },
    {
      label: "Created At",
      value: formatDateTime(invoice.createdAt),
    },
  ];

  return (
    <Paper variant="outlined" sx={{ p: 3, borderRadius: 2 }}>
      <Stack spacing={2.5}>
        <Box
          display="flex"
          justifyContent="space-between"
          alignItems={{ xs: "flex-start", sm: "center" }}
          flexDirection={{ xs: "column", sm: "row" }}
          gap={2}
        >
          <Box>
            <Typography variant="overline" color="text.secondary">
              Invoice
            </Typography>

            <Typography variant="h5" fontWeight={700}>
              {invoice.invoiceNumber || "Invoice"}
            </Typography>

            <Typography variant="body2" color="text.secondary">
              {invoice.businessName || "Business"}
            </Typography>
          </Box>

          <InvoiceStatusChip status={invoice.status} size="medium" />
        </Box>

        <Divider />

        <Box
          display="grid"
          gridTemplateColumns={{
            xs: "1fr",
            sm: "repeat(2, 1fr)",
            lg: "repeat(4, 1fr)",
          }}
          gap={2}
        >
          {details.map((detail) => (
            <Box key={detail.label}>
              <Typography variant="caption" color="text.secondary">
                {detail.label}
              </Typography>

              <Typography variant="body2" fontWeight={600}>
                {detail.value}
              </Typography>
            </Box>
          ))}
        </Box>

        <Divider />

        <Box
          display="grid"
          gridTemplateColumns={{
            xs: "1fr",
            md: "repeat(2, 1fr)",
          }}
          gap={3}
        >
          <Box>
            <Typography variant="subtitle2" color="text.secondary" gutterBottom>
              Bill To
            </Typography>

            <Typography variant="body1" fontWeight={700}>
              {invoice.customerName || "Customer"}
            </Typography>

            {invoice.customerAddress && (
              <Typography variant="body2" color="text.secondary">
                {invoice.customerAddress}
              </Typography>
            )}

            {invoice.customerPhone && (
              <Typography variant="body2" color="text.secondary">
                {invoice.customerPhone}
              </Typography>
            )}
          </Box>

          <Box>
            <Typography variant="subtitle2" color="text.secondary" gutterBottom>
              From
            </Typography>

            <Typography variant="body1" fontWeight={700}>
              {invoice.businessName || "Business"}
            </Typography>

            {invoice.businessAddress && (
              <Typography variant="body2" color="text.secondary">
                {invoice.businessAddress}
              </Typography>
            )}

            {invoice.businessPhone && (
              <Typography variant="body2" color="text.secondary">
                {invoice.businessPhone}
              </Typography>
            )}

            {invoice.businessEmail && (
              <Typography variant="body2" color="text.secondary">
                {invoice.businessEmail}
              </Typography>
            )}
          </Box>
        </Box>

        {invoice.issuedAt && (
          <>
            <Divider />
            <Box>
              <Chip
                size="small"
                variant="outlined"
                label={`Issued: ${formatDateTime(invoice.issuedAt)}`}
              />
            </Box>
          </>
        )}
      </Stack>
    </Paper>
  );
};

export default InvoiceDetailsHeader;
