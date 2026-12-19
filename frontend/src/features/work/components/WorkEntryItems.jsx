import {
  Button,
  Grid,
  IconButton,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";

import AddIcon from "@mui/icons-material/Add";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";

export default function WorkEntryItems({ items, onChange, onAdd, onRemove }) {
  return (
    <Stack spacing={2}>
      <Stack direction="row" justifyContent="space-between" alignItems="center">
        <Typography variant="h6" fontWeight={700}>
          Work Items
        </Typography>

        <Button startIcon={<AddIcon />} onClick={onAdd}>
          Add Item
        </Button>
      </Stack>

      {items.map((item, index) => (
        <Paper key={item.key} variant="outlined" sx={{ p: 2 }}>
          <Stack spacing={2}>
            <Stack direction="row" justifyContent="space-between">
              <Typography fontWeight={700}>Work Item {index + 1}</Typography>

              <IconButton
                color="error"
                disabled={items.length === 1}
                onClick={() => onRemove(item.key)}
                aria-label={`Remove work item ${index + 1}`}
              >
                <DeleteOutlineIcon />
              </IconButton>
            </Stack>

            <Grid container spacing={2}>
              <Grid size={{ xs: 12, md: 6 }}>
                <TextField
                  fullWidth
                  required
                  label="Work Type"
                  placeholder="e.g. Nangarin"
                  value={item.workType}
                  onChange={(event) =>
                    onChange(item.key, "workType", event.target.value)
                  }
                />
              </Grid>

              <Grid size={{ xs: 12, md: 6 }}>
                <TextField
                  fullWidth
                  label="Work Subtype"
                  placeholder="e.g. Tractor Work"
                  value={item.workSubtype}
                  onChange={(event) =>
                    onChange(item.key, "workSubtype", event.target.value)
                  }
                />
              </Grid>

              <Grid size={{ xs: 12, md: 6 }}>
                <TextField
                  fullWidth
                  required
                  type="number"
                  label="Total Work"
                  value={item.totalWork}
                  onChange={(event) =>
                    onChange(item.key, "totalWork", event.target.value)
                  }
                  slotProps={{
                    htmlInput: { min: "0.001", step: "0.001" },
                  }}
                  helperText="Enter the quantity of work performed"
                />
              </Grid>

              <Grid size={{ xs: 12, md: 6 }}>
                <TextField
                  fullWidth
                  required
                  type="number"
                  label="Amount (₹)"
                  value={item.amount}
                  onChange={(event) =>
                    onChange(item.key, "amount", event.target.value)
                  }
                  slotProps={{
                    htmlInput: { min: "0.01", step: "0.01" },
                  }}
                />
              </Grid>
            </Grid>
          </Stack>
        </Paper>
      ))}
    </Stack>
  );
}
