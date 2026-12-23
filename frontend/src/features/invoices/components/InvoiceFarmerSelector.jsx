import { Autocomplete, CircularProgress, TextField } from "@mui/material";

const getFarmerId = (farmer) => farmer?.farmerId ?? farmer?.id ?? null;

const getFarmerLabel = (farmer) => {
  if (!farmer) return "";

  const name =
    farmer.fullName || farmer.name || farmer.farmerName || "Unnamed Farmer";

  const code = farmer.farmerCode || farmer.code;

  return code ? `${name} (${code})` : name;
};

const InvoiceFarmerSelector = ({
  farmers = [],
  value,
  onChange,
  loading = false,
  disabled = false,
  error = false,
  helperText = "",
}) => {
  const selectedFarmer =
    farmers.find((farmer) => String(getFarmerId(farmer)) === String(value)) ??
    null;

  return (
    <Autocomplete
      fullWidth
      options={farmers}
      value={selectedFarmer}
      loading={loading}
      disabled={disabled || loading}
      getOptionLabel={getFarmerLabel}
      isOptionEqualToValue={(option, selected) =>
        String(getFarmerId(option)) === String(getFarmerId(selected))
      }
      onChange={(_, selected) => {
        onChange?.(selected ? getFarmerId(selected) : "");
      }}
      noOptionsText="No farmers found"
      loadingText="Loading farmers..."
      renderInput={(params) => (
        <TextField
          {...params}
          required
          label="Farmer"
          placeholder="Search farmer by name or code"
          error={error}
          helperText={helperText || "Select the customer for this invoice"}
          InputProps={{
            ...params.InputProps,
            endAdornment: (
              <>
                {loading && <CircularProgress color="inherit" size={18} />}
                {params.InputProps.endAdornment}
              </>
            ),
          }}
        />
      )}
    />
  );
};

export default InvoiceFarmerSelector;
