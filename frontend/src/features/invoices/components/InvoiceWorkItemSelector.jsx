import { useMemo } from "react";

import {
  Alert,
  Checkbox,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from "@mui/material";

import {
  formatCurrency,
  formatDate,
  formatQuantity,
} from "../utils/invoiceFormatters";

const InvoiceWorkItemSelector = ({
  farmerId,
  workItems = [],
  selectedItems = [],
  onChange,
  loading = false,
  disabled = false,
  currencyCode = "INR",
}) => {
  const selectedIds = useMemo(
    () =>
      new Set(
        selectedItems
          .filter((item) => item?.id != null)
          .map((item) => String(item.id)),
      ),
    [selectedItems],
  );

  const availableIds = useMemo(
    () =>
      new Set(
        workItems
          .filter((item) => item?.id != null)
          .map((item) => String(item.id)),
      ),
    [workItems],
  );

  // Keep existing invoice items visible even when the API
  // does not return them as available work items.
  const displayItems = useMemo(() => {
    const mergedItems = new Map();

    selectedItems.forEach((item) => {
      if (item?.id != null) {
        mergedItems.set(String(item.id), item);
      }
    });

    workItems.forEach((item) => {
      if (item?.id == null) return;

      const key = String(item.id);
      const existingItem = mergedItems.get(key);

      mergedItems.set(key, existingItem ? { ...existingItem, ...item } : item);
    });

    return Array.from(mergedItems.values());
  }, [selectedItems, workItems]);

  const allSelected =
    availableIds.size > 0 &&
    Array.from(availableIds).every((id) => selectedIds.has(id));

  const someSelected = Array.from(availableIds).some((id) =>
    selectedIds.has(id),
  );

  const handleItemToggle = (item) => {
    const itemId = String(item.id);
    const exists = selectedIds.has(itemId);

    const updatedItems = exists
      ? selectedItems.filter((selected) => String(selected.id) !== itemId)
      : [...selectedItems, item];

    onChange?.(updatedItems);
  };

  const handleSelectAll = () => {
    if (allSelected) {
      // Remove available items only.
      // Preserve existing invoice items not returned by the API.
      const updatedItems = selectedItems.filter(
        (selected) => !availableIds.has(String(selected.id)),
      );

      onChange?.(updatedItems);
      return;
    }

    const mergedItems = new Map(
      selectedItems
        .filter((item) => item?.id != null)
        .map((item) => [String(item.id), item]),
    );

    workItems.forEach((item) => {
      if (item?.id == null) return;

      const key = String(item.id);
      const existingItem = mergedItems.get(key);

      mergedItems.set(key, existingItem ? { ...existingItem, ...item } : item);
    });

    onChange?.(Array.from(mergedItems.values()));
  };

  const selectedAmount = selectedItems.reduce(
    (total, item) => total + Number(item.amount ?? 0),
    0,
  );

  if (!farmerId) {
    return (
      <Alert severity="info">
        Select a farmer first to view available work items.
      </Alert>
    );
  }

  if (loading) {
    return (
      <Typography color="text.secondary">
        Loading available work items...
      </Typography>
    );
  }

  if (displayItems.length === 0) {
    return (
      <Alert severity="info">
        No uninvoiced work items are available for this farmer.
      </Alert>
    );
  }

  return (
    <>
      <TableContainer
        component={Paper}
        variant="outlined"
        sx={{ borderRadius: 2 }}
      >
        <Table size="small">
          <TableHead>
            <TableRow sx={{ backgroundColor: "action.hover" }}>
              <TableCell padding="checkbox">
                <Checkbox
                  checked={allSelected}
                  indeterminate={someSelected && !allSelected}
                  onChange={handleSelectAll}
                  disabled={disabled || availableIds.size === 0}
                />
              </TableCell>

              <TableCell>Work Date</TableCell>
              <TableCell>Work Description</TableCell>
              <TableCell>Location</TableCell>
              <TableCell align="right">Quantity</TableCell>
              <TableCell align="right">Amount</TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {displayItems.map((item) => {
              const itemId = String(item.id);
              const checked = selectedIds.has(itemId);
              const isAvailable = availableIds.has(itemId);

              return (
                <TableRow key={itemId} hover selected={checked}>
                  <TableCell padding="checkbox">
                    <Checkbox
                      checked={checked}
                      onChange={() => handleItemToggle(item)}
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell>{formatDate(item.workDate)}</TableCell>

                  <TableCell>
                    {item.description || "-"}

                    {!isAvailable && checked && (
                      <Typography
                        variant="caption"
                        display="block"
                        color="text.secondary"
                      >
                        Already included in this draft
                      </Typography>
                    )}
                  </TableCell>

                  <TableCell>{item.location || "-"}</TableCell>

                  <TableCell align="right">
                    {formatQuantity(item.quantity)}
                  </TableCell>

                  <TableCell align="right">
                    {formatCurrency(item.amount, currencyCode)}
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </TableContainer>

      <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
        Selected: {selectedItems.length} item(s)
        {" · "}
        Selected amount: {formatCurrency(selectedAmount, currencyCode)}
      </Typography>
    </>
  );
};

export default InvoiceWorkItemSelector;
