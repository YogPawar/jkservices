import { Box, Card, CardContent, Grid, Typography } from "@mui/material";

import {
  ReceiptLong,
  AccountBalanceWallet,
  Payments,
  PendingActions,
} from "@mui/icons-material";

import { formatCurrency } from "../utils/invoiceFormatters";

const summaryConfig = [
  {
    key: "totalInvoices",
    title: "Total Invoices",
    icon: ReceiptLong,
    color: "#286044",
    format: (value) => Number(value ?? 0).toLocaleString("en-IN"),
  },
  {
    key: "totalInvoicedAmount",
    title: "Total Invoiced",
    icon: AccountBalanceWallet,
    color: "#1976d2",
    format: (value) => formatCurrency(value),
  },
  {
    key: "totalPaidAmount",
    title: "Total Paid",
    icon: Payments,
    color: "#2e7d32",
    format: (value) => formatCurrency(value),
  },
  {
    key: "totalOutstandingAmount",
    title: "Outstanding",
    icon: PendingActions,
    color: "#ed6c02",
    format: (value) => formatCurrency(value),
  },
];

const InvoiceSummaryCards = ({ summary = {} }) => {
  return (
    <Grid container spacing={2}>
      {summaryConfig.map((item) => {
        const Icon = item.icon;
        const value = summary[item.key] ?? 0;

        return (
          <Grid item xs={12} sm={6} md={3} key={item.key}>
            <Card
              elevation={1}
              sx={{
                height: "100%",
                borderRadius: 2,
              }}
            >
              <CardContent>
                <Box
                  display="flex"
                  alignItems="center"
                  justifyContent="space-between"
                  mb={1}
                >
                  <Typography variant="body2" color="text.secondary">
                    {item.title}
                  </Typography>

                  <Icon
                    sx={{
                      color: item.color,
                      fontSize: 28,
                    }}
                  />
                </Box>

                <Typography variant="h5" fontWeight={700}>
                  {item.format(value)}
                </Typography>
              </CardContent>
            </Card>
          </Grid>
        );
      })}
    </Grid>
  );
};

export default InvoiceSummaryCards;
