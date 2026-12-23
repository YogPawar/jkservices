import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  Alert,
  Autocomplete,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Stack,
  TextField,
  Typography,
} from "@mui/material";

import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import PhoneIcon from "@mui/icons-material/Phone";
import LocationOnIcon from "@mui/icons-material/LocationOn";

import useFarmers from "../../farmers/hooks/useFarmers";
import { useAuth } from "../../auth/context/AuthContext";
import WorkEntryForm from "../components/WorkEntryForm";

export default function AddWorkEntryPage() {
  const navigate = useNavigate();

  const { activeBusinessId, isInitializing } = useAuth();

  const {
    farmers,
    isLoading,
    error: farmerError,
    loadFarmers,
  } = useFarmers(activeBusinessId);

  const [selectedFarmer, setSelectedFarmer] = useState(null);

  const activeFarmers = useMemo(
    () => farmers.filter((farmer) => farmer.active),
    [farmers],
  );

  const getFarmerLabel = (farmer) =>
    `${farmer.name || "Unnamed Farmer"} (${farmer.farmerCode || farmer.id}) - ${farmer.phone || "No phone"}`;

  const filterFarmers = (options, { inputValue }) => {
    const search = inputValue.trim().toLowerCase();

    if (!search) return options;

    return options.filter((farmer) =>
      [
        farmer.name,
        farmer.farmerCode,
        farmer.phone,
        farmer.address,
        farmer.village,
      ].some((value) =>
        String(value || "")
          .toLowerCase()
          .includes(search),
      ),
    );
  };

  const handleFarmerChange = (_, farmer) => {
    setSelectedFarmer(farmer);
  };

  const handleWorkSaved = () => {
    navigate("/work", { replace: true });
  };

  if (isInitializing) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (!activeBusinessId) {
    return (
      <Stack spacing={2}>
        <Alert severity="warning">
          No active business selected. Please select a business before recording
          work.
        </Alert>

        <Button
          variant="outlined"
          color="inherit"
          startIcon={<ArrowBackIcon />}
          onClick={() => navigate("/work")}
          sx={{ alignSelf: "flex-start" }}
        >
          Back to Work List
        </Button>
      </Stack>
    );
  }

  return (
    <Stack spacing={3}>
      {/* Page Header */}
      <Stack
        direction={{ xs: "column", sm: "row" }}
        justifyContent="space-between"
        alignItems={{ sm: "center" }}
        spacing={2}
      >
        <Box>
          <Typography variant="h4" fontWeight={800}>
            Add Work
          </Typography>

          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Select a farmer and record their work details.
          </Typography>
        </Box>

        <Button
          variant="outlined"
          color="inherit"
          startIcon={<ArrowBackIcon />}
          onClick={() => navigate("/work")}
        >
          Back to Work List
        </Button>
      </Stack>

      {/* Farmer Selection */}
      <Card variant="outlined">
        <CardContent>
          <Stack spacing={2}>
            <Typography variant="h6" fontWeight={700}>
              Select Farmer
            </Typography>

            {farmerError && (
              <Alert
                severity="error"
                action={
                  <Button color="inherit" size="small" onClick={loadFarmers}>
                    Retry
                  </Button>
                }
              >
                {typeof farmerError === "string"
                  ? farmerError
                  : farmerError.message || "Unable to load farmers"}
              </Alert>
            )}

            <Autocomplete
              options={activeFarmers}
              value={selectedFarmer}
              loading={isLoading}
              onChange={handleFarmerChange}
              getOptionLabel={getFarmerLabel}
              filterOptions={filterFarmers}
              isOptionEqualToValue={(option, value) =>
                String(option.id) === String(value.id)
              }
              noOptionsText="No active farmers found"
              loadingText="Loading farmers..."
              renderInput={(params) => (
                <TextField
                  {...params}
                  label="Search and select farmer"
                  placeholder="Search by name, code or mobile number"
                  InputProps={{
                    ...params.InputProps,
                    endAdornment: (
                      <>
                        {isLoading && (
                          <CircularProgress color="inherit" size={18} />
                        )}
                        {params.InputProps.endAdornment}
                      </>
                    ),
                  }}
                />
              )}
            />

            {!isLoading && activeFarmers.length === 0 && !farmerError && (
              <Alert
                severity="info"
                action={
                  <Button
                    color="inherit"
                    size="small"
                    onClick={() => navigate("/farmers/new")}
                  >
                    Register Farmer
                  </Button>
                }
              >
                No active farmers are available.
              </Alert>
            )}
          </Stack>
        </CardContent>
      </Card>

      {/* Selected Farmer */}
      {selectedFarmer && (
        <>
          <Card variant="outlined">
            <CardContent>
              <Stack spacing={2}>
                <Stack
                  direction={{ xs: "column", sm: "row" }}
                  justifyContent="space-between"
                  alignItems={{ sm: "center" }}
                  spacing={2}
                >
                  <Box>
                    <Typography variant="body2" color="text.secondary">
                      Selected Farmer
                    </Typography>

                    <Typography variant="h5" fontWeight={800}>
                      {selectedFarmer.name || "Unnamed Farmer"}
                    </Typography>

                    <Typography variant="body2" color="text.secondary">
                      Farmer Code: {selectedFarmer.farmerCode || "—"}
                    </Typography>
                  </Box>

                  <Button
                    variant="outlined"
                    onClick={() => setSelectedFarmer(null)}
                  >
                    Change Farmer
                  </Button>
                </Stack>

                <Stack direction={{ xs: "column", md: "row" }} spacing={3}>
                  <Box flex={1}>
                    <Stack direction="row" alignItems="center" spacing={0.5}>
                      <PhoneIcon fontSize="small" color="action" />
                      <Typography variant="body2" color="text.secondary">
                        Mobile Number
                      </Typography>
                    </Stack>

                    <Typography fontWeight={600}>
                      {selectedFarmer.phone || "—"}
                    </Typography>
                  </Box>

                  <Box flex={2}>
                    <Stack direction="row" alignItems="center" spacing={0.5}>
                      <LocationOnIcon fontSize="small" color="action" />
                      <Typography variant="body2" color="text.secondary">
                        Address
                      </Typography>
                    </Stack>

                    <Typography fontWeight={600}>
                      {selectedFarmer.address || selectedFarmer.village || "—"}
                    </Typography>
                  </Box>
                </Stack>
              </Stack>
            </CardContent>
          </Card>

          {/* Work Entry Form */}
          <Card variant="outlined">
            <CardContent>
              <WorkEntryForm
                key={`${activeBusinessId}-${selectedFarmer.id}`}
                businessId={activeBusinessId}
                farmerId={selectedFarmer.id}
                onSuccess={handleWorkSaved}
                onCancel={() => navigate("/work")}
              />
            </CardContent>
          </Card>
        </>
      )}
    </Stack>
  );
}
