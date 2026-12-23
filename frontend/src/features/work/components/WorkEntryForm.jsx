import { useMemo, useState } from "react";
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Divider,
  Grid,
  IconButton,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from "@mui/material";

import AddIcon from "@mui/icons-material/Add";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";

import { createWorkEntry } from "../api/workEntryService";

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, "0");
  const day = String(today.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function createEmptyItem() {
  return {
    workType: "",
    workSubtype: "",
    totalWork: "",
    amount: "",
  };
}

export default function WorkEntryForm({
  businessId,
  farmerId,
  onSuccess,
  onCancel,
}) {
  const [workDate, setWorkDate] = useState(getTodayDate());
  const [location, setLocation] = useState("");
  const [notes, setNotes] = useState("");
  const [items, setItems] = useState([createEmptyItem()]);

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const previewTotal = useMemo(
    () =>
      items.reduce(
        (total, item) =>
          total + (item.amount === "" ? 0 : Number(item.amount) || 0),
        0,
      ),
    [items],
  );

  const updateItem = (index, field, value) => {
    setItems((current) =>
      current.map((item, itemIndex) =>
        itemIndex === index ? { ...item, [field]: value } : item,
      ),
    );
  };

  const addItem = () => {
    setItems((current) => [...current, createEmptyItem()]);
  };

  const removeItem = (index) => {
    setItems((current) =>
      current.filter((_, itemIndex) => itemIndex !== index),
    );
  };

  const validateForm = () => {
    if (!businessId || !farmerId) {
      return "Business and farmer information is required.";
    }

    if (!workDate) {
      return "Please select a work date.";
    }

    if (items.length === 0) {
      return "Please add at least one work item.";
    }

    for (let index = 0; index < items.length; index += 1) {
      const item = items[index];

      if (!item.workType.trim()) {
        return `Please enter work type for item ${index + 1}.`;
      }

      if (item.workType.trim().length > 100) {
        return `Work type for item ${index + 1} cannot exceed 100 characters.`;
      }

      if (item.workSubtype.trim().length > 100) {
        return `Work subtype for item ${index + 1} cannot exceed 100 characters.`;
      }

      if (
        item.totalWork === "" ||
        !Number.isFinite(Number(item.totalWork)) ||
        Number(item.totalWork) <= 0
      ) {
        return `Enter a valid quantity for item ${index + 1}.`;
      }

      if (
        item.amount === "" ||
        !Number.isFinite(Number(item.amount)) ||
        Number(item.amount) < 0
      ) {
        return `Enter a valid amount for item ${index + 1}.`;
      }
    }

    return "";
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");

    const validationError = validateForm();

    if (validationError) {
      setError(validationError);
      return;
    }

    const request = {
      farmerId: Number(farmerId),
      workDate,
      location: location.trim() || null,
      notes: notes.trim() || null,
      items: items.map((item) => ({
        workType: item.workType.trim(),
        workSubtype: item.workSubtype.trim() || null,
        totalWork: Number(item.totalWork),
        amount: Number(item.amount),
      })),
    };

    try {
      setSaving(true);

      const response = await createWorkEntry(businessId, request);

      if (response?.success === false) {
        throw new Error(response.message || "Unable to save work entry.");
      }

      onSuccess?.(response?.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          err.message ||
          "Unable to save work entry.",
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <Box component="form" onSubmit={handleSubmit}>
      <Stack spacing={3}>
        {error && <Alert severity="error">{error}</Alert>}

        <Box>
          <Typography variant="subtitle1" fontWeight={700} mb={2}>
            Work Entry Details
          </Typography>

          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6 }}>
              <TextField
                fullWidth
                required
                type="date"
                label="Work Date"
                value={workDate}
                onChange={(event) => setWorkDate(event.target.value)}
                slotProps={{
                  inputLabel: { shrink: true },
                }}
                disabled={saving}
              />
            </Grid>

            <Grid size={{ xs: 12, sm: 6 }}>
              <TextField
                fullWidth
                label="Location"
                placeholder="Enter work location"
                value={location}
                onChange={(event) => setLocation(event.target.value)}
                disabled={saving}
              />
            </Grid>
          </Grid>
        </Box>

        <Divider />

        <Box>
          <Stack
            direction={{ xs: "column", sm: "row" }}
            alignItems={{ xs: "stretch", sm: "center" }}
            justifyContent="space-between"
            spacing={1}
            mb={2}
          >
            <Box>
              <Typography variant="subtitle1" fontWeight={700}>
                Work Items
              </Typography>
              <Typography variant="body2" color="text.secondary">
                Add items below. They will be saved together when you save the
                work entry.
              </Typography>
            </Box>

            <Button
              size="small"
              variant="outlined"
              startIcon={<AddIcon />}
              onClick={addItem}
              disabled={saving}
            >
              Add Item
            </Button>
          </Stack>

          <TableContainer
            component={Paper}
            variant="outlined"
            sx={{ borderRadius: 2 }}
          >
            <Table size="small" sx={{ minWidth: 850 }}>
              <TableHead>
                <TableRow sx={{ backgroundColor: "action.hover" }}>
                  <TableCell width={55}>#</TableCell>
                  <TableCell sx={{ minWidth: 170 }}>Work Type *</TableCell>
                  <TableCell sx={{ minWidth: 170 }}>Work Subtype</TableCell>
                  <TableCell sx={{ minWidth: 140 }}>Total Work *</TableCell>
                  <TableCell sx={{ minWidth: 140 }}>Amount *</TableCell>
                  <TableCell align="center" width={70}>
                    Action
                  </TableCell>
                </TableRow>
              </TableHead>

              <TableBody>
                {items.map((item, index) => (
                  <TableRow key={index} hover>
                    <TableCell>{index + 1}</TableCell>

                    <TableCell>
                      <TextField
                        fullWidth
                        required
                        size="small"
                        placeholder="e.g. Nangarin"
                        value={item.workType}
                        onChange={(event) =>
                          updateItem(index, "workType", event.target.value)
                        }
                        disabled={saving}
                        slotProps={{
                          htmlInput: { maxLength: 100 },
                        }}
                      />
                    </TableCell>

                    <TableCell>
                      <TextField
                        fullWidth
                        size="small"
                        placeholder="e.g. Tractor Work"
                        value={item.workSubtype}
                        onChange={(event) =>
                          updateItem(index, "workSubtype", event.target.value)
                        }
                        disabled={saving}
                        slotProps={{
                          htmlInput: { maxLength: 100 },
                        }}
                      />
                    </TableCell>

                    <TableCell>
                      <TextField
                        fullWidth
                        required
                        size="small"
                        type="number"
                        placeholder="Quantity"
                        value={item.totalWork}
                        onChange={(event) =>
                          updateItem(index, "totalWork", event.target.value)
                        }
                        disabled={saving}
                        slotProps={{
                          htmlInput: { min: "0.001", step: "0.001" },
                        }}
                      />
                    </TableCell>

                    <TableCell>
                      <TextField
                        fullWidth
                        required
                        size="small"
                        type="number"
                        placeholder="Amount"
                        value={item.amount}
                        onChange={(event) =>
                          updateItem(index, "amount", event.target.value)
                        }
                        disabled={saving}
                        slotProps={{
                          htmlInput: { min: "0", step: "0.01" },
                        }}
                      />
                    </TableCell>

                    <TableCell align="center">
                      <IconButton
                        color="error"
                        size="small"
                        onClick={() => removeItem(index)}
                        disabled={saving || items.length === 1}
                        aria-label={`Remove work item ${index + 1}`}
                      >
                        <DeleteOutlineIcon fontSize="small" />
                      </IconButton>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>

          <Stack
            direction="row"
            justifyContent="flex-end"
            alignItems="center"
            mt={2}
          >
            <Typography variant="body2" color="text.secondary" mr={1}>
              Items amount preview:
            </Typography>
            <Typography variant="subtitle1" fontWeight={700}>
              ₹{previewTotal.toFixed(2)}
            </Typography>
          </Stack>
        </Box>

        <Divider />

        <TextField
          fullWidth
          multiline
          minRows={2}
          label="Notes"
          placeholder="Additional details (optional)"
          value={notes}
          onChange={(event) => setNotes(event.target.value)}
          disabled={saving}
        />

        <Stack
          direction={{ xs: "column-reverse", sm: "row" }}
          justifyContent="flex-end"
          spacing={1.5}
        >
          <Button
            variant="outlined"
            color="inherit"
            onClick={onCancel}
            disabled={saving}
          >
            Cancel
          </Button>

          <Button
            type="submit"
            variant="contained"
            disabled={saving || items.length === 0}
            startIcon={
              saving ? <CircularProgress size={18} color="inherit" /> : null
            }
          >
            {saving ? "Saving..." : "Save Work Entry"}
          </Button>
        </Stack>
      </Stack>
    </Box>
  );
}
