import { Box, Divider, Paper, Stack, Typography } from "@mui/material";

import { formatCurrency } from "../utils/invoiceFormatters";

const InvoiceTotals = ({
  subtotal = 0,
  discountAmount = 0,
  adjustmentAmount = 0,
  taxLabel = "",
  taxAmount = 0,
  totalAmount = 0,
  currencyCode = "INR",
}) => {
  const rows = [
    {
      label: "Subtotal",
      amount: subtotal,
    },
    {
      label: "Discount",
      amount: -Math.abs(Number(discountAmount) || 0),
    },
    {
      label: "Adjustment",
      amount: Number(adjustmentAmount) || 0,
    },
    {
      label: taxLabel?.trim() || "Tax",
      amount: taxAmount,
    },
  ];

  return (
    <Paper
      variant="outlined"
      sx={{
        p: 2.5,
        borderRadius: 2,
        width: "100%",
        maxWidth: 420,
        ml: "auto",
      }}
    >
      <Stack spacing={1.5}>
        {rows.map((row) => (
          <Box
            key={row.label}
            display="flex"
            justifyContent="space-between"
            alignItems="center"
            gap={2}
          >
            <Typography variant="body2" color="text.secondary">
              {row.label}
            </Typography>

            <Typography
              variant="body2"
              fontWeight={500}
              sx={{ whiteSpace: "nowrap" }}
            >
              {formatCurrency(row.amount, currencyCode)}
            </Typography>
          </Box>
        ))}

        <Divider />

        <Box
          display="flex"
          justifyContent="space-between"
          alignItems="center"
          gap={2}
        >
          <Typography variant="subtitle1" fontWeight={700}>
            Grand Total
          </Typography>

          <Typography
            variant="h6"
            fontWeight={700}
            color="primary.main"
            sx={{ whiteSpace: "nowrap" }}
          >
            {formatCurrency(totalAmount, currencyCode)}
          </Typography>
        </Box>
      </Stack>
    </Paper>
  );
};

export default InvoiceTotals;
