import {
  Box,
  Button,
  IconButton,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
} from "@mui/material";

import { Add, DeleteOutline } from "@mui/icons-material";

const createEmptyItem = () => ({
  description: "",
  quantity: "1",
  amount: "",
  workDate: "",
  location: "",
});

const ManualInvoiceItemsTable = ({
  items = [],
  onChange,
  errors = {},
  disabled = false,
}) => {
  const handleAdd = () => {
    onChange?.([...items, createEmptyItem()]);
  };

  const handleRemove = (index) => {
    onChange?.(items.filter((_, itemIndex) => itemIndex !== index));
  };

  const handleFieldChange = (index, field, value) => {
    const updatedItems = items.map((item, itemIndex) =>
      itemIndex === index ? { ...item, [field]: value } : item,
    );

    onChange?.(updatedItems);
  };

  return (
    <Box>
      <TableContainer
        component={Paper}
        variant="outlined"
        sx={{ borderRadius: 2 }}
      >
        <Table size="small">
          <TableHead>
            <TableRow sx={{ backgroundColor: "action.hover" }}>
              <TableCell width="25%">Description</TableCell>
              <TableCell width="15%">Work Date</TableCell>
              <TableCell width="20%">Location</TableCell>
              <TableCell width="12%">Quantity</TableCell>
              <TableCell width="15%">Amount</TableCell>
              <TableCell align="center">Action</TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {items.length === 0 ? (
              <TableRow>
                <TableCell
                  colSpan={6}
                  align="center"
                  sx={{ py: 3, color: "text.secondary" }}
                >
                  No manual items added.
                </TableCell>
              </TableRow>
            ) : (
              items.map((item, index) => (
                <TableRow key={index}>
                  <TableCell>
                    <TextField
                      fullWidth
                      size="small"
                      placeholder="Description"
                      value={item.description}
                      onChange={(event) =>
                        handleFieldChange(
                          index,
                          "description",
                          event.target.value,
                        )
                      }
                      error={Boolean(
                        errors[`manualItems.${index}.description`],
                      )}
                      helperText={
                        errors[`manualItems.${index}.description`] || ""
                      }
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell>
                    <TextField
                      fullWidth
                      size="small"
                      type="date"
                      value={item.workDate || ""}
                      onChange={(event) =>
                        handleFieldChange(index, "workDate", event.target.value)
                      }
                      slotProps={{
                        inputLabel: { shrink: true },
                      }}
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell>
                    <TextField
                      fullWidth
                      size="small"
                      placeholder="Location"
                      value={item.location || ""}
                      onChange={(event) =>
                        handleFieldChange(index, "location", event.target.value)
                      }
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell>
                    <TextField
                      fullWidth
                      size="small"
                      type="number"
                      value={item.quantity}
                      onChange={(event) =>
                        handleFieldChange(index, "quantity", event.target.value)
                      }
                      error={Boolean(errors[`manualItems.${index}.quantity`])}
                      helperText={errors[`manualItems.${index}.quantity`] || ""}
                      inputProps={{
                        min: 0.001,
                        step: "any",
                      }}
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell>
                    <TextField
                      fullWidth
                      size="small"
                      type="number"
                      value={item.amount}
                      onChange={(event) =>
                        handleFieldChange(index, "amount", event.target.value)
                      }
                      error={Boolean(errors[`manualItems.${index}.amount`])}
                      helperText={errors[`manualItems.${index}.amount`] || ""}
                      inputProps={{
                        min: 0,
                        step: "0.01",
                      }}
                      disabled={disabled}
                    />
                  </TableCell>

                  <TableCell align="center">
                    <Tooltip title="Remove item">
                      <span>
                        <IconButton
                          color="error"
                          size="small"
                          onClick={() => handleRemove(index)}
                          disabled={disabled}
                        >
                          <DeleteOutline />
                        </IconButton>
                      </span>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </TableContainer>

      <Button
        variant="outlined"
        startIcon={<Add />}
        onClick={handleAdd}
        disabled={disabled}
        sx={{ mt: 2 }}
      >
        Add Manual Item
      </Button>
    </Box>
  );
};

export default ManualInvoiceItemsTable;
