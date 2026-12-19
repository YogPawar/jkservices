import { useState } from "react";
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

        {/* Work Entry Details */}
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

        {/* Work Items */}
        <Box>
          <Stack
            direction="row"
            alignItems="center"
            justifyContent="space-between"
            mb={2}
          >
            <Typography variant="subtitle1" fontWeight={700}>
              Work Items
            </Typography>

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

          <Stack spacing={2}>
            {items.map((item, index) => (
              <Paper
                key={index}
                variant="outlined"
                sx={{ p: 2, borderRadius: 2 }}
              >
                <Stack spacing={2}>
                  <Stack
                    direction="row"
                    justifyContent="space-between"
                    alignItems="center"
                  >
                    <Typography fontWeight={700}>
                      Work Item {index + 1}
                    </Typography>

                    {items.length > 1 && (
                      <IconButton
                        color="error"
                        size="small"
                        onClick={() => removeItem(index)}
                        disabled={saving}
                        aria-label={`Remove work item ${index + 1}`}
                      >
                        <DeleteOutlineIcon />
                      </IconButton>
                    )}
                  </Stack>

                  <Grid container spacing={2}>
                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        fullWidth
                        required
                        label="Work Type"
                        placeholder="e.g. Nangarin"
                        value={item.workType}
                        onChange={(event) =>
                          updateItem(index, "workType", event.target.value)
                        }
                        disabled={saving}
                      />
                    </Grid>

                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        fullWidth
                        label="Work Subtype"
                        placeholder="e.g. Tractor Work"
                        value={item.workSubtype}
                        onChange={(event) =>
                          updateItem(index, "workSubtype", event.target.value)
                        }
                        disabled={saving}
                      />
                    </Grid>

                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        fullWidth
                        required
                        type="number"
                        label="Total Work"
                        placeholder="Enter quantity"
                        value={item.totalWork}
                        onChange={(event) =>
                          updateItem(index, "totalWork", event.target.value)
                        }
                        slotProps={{
                          htmlInput: { min: "0.001", step: "0.001" },
                        }}
                        disabled={saving}
                      />
                    </Grid>

                    <Grid size={{ xs: 12, sm: 6 }}>
                      <TextField
                        fullWidth
                        required
                        type="number"
                        label="Amount"
                        placeholder="Enter amount"
                        value={item.amount}
                        onChange={(event) =>
                          updateItem(index, "amount", event.target.value)
                        }
                        slotProps={{
                          htmlInput: { min: "0", step: "0.01" },
                        }}
                        disabled={saving}
                      />
                    </Grid>
                  </Grid>
                </Stack>
              </Paper>
            ))}
          </Stack>
        </Box>

        <Divider />

        {/* Notes */}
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

        {/* Actions */}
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
            disabled={saving}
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
