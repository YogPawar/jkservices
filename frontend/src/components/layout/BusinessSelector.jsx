import {
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Typography,
} from "@mui/material";

import BusinessOutlinedIcon from "@mui/icons-material/BusinessOutlined";

import { useAuth } from "../../features/auth/context/AuthContext";

export default function BusinessSelector() {
  const { businesses, activeBusiness, activeBusinessId, selectActiveBusiness } =
    useAuth();

  if (!activeBusiness || businesses.length === 0) {
    return null;
  }

  const getBusinessName = (business) =>
    business.businessName ??
    business.name ??
    `Business ${business.businessId ?? business.id}`;

  const getBusinessId = (business) => business.businessId ?? business.id;

  const handleChange = (event) => {
    selectActiveBusiness(event.target.value);
  };

  return (
    <FormControl
      size="small"
      sx={{
        minWidth: { xs: 150, sm: 220 },
        maxWidth: { xs: 190, sm: 280 },
      }}
    >
      <InputLabel id="active-business-label">Active Business</InputLabel>

      <Select
        labelId="active-business-label"
        id="active-business-selector"
        value={String(activeBusinessId)}
        label="Active Business"
        onChange={handleChange}
        startAdornment={
          <BusinessOutlinedIcon
            fontSize="small"
            sx={{ mr: 1, color: "text.secondary" }}
          />
        }
        sx={{
          borderRadius: 2,
          backgroundColor: "background.paper",
        }}
        renderValue={(selectedId) => {
          const selectedBusiness = businesses.find(
            (business) =>
              String(getBusinessId(business)) === String(selectedId),
          );

          return (
            <Typography variant="body2" fontWeight={600} noWrap>
              {selectedBusiness
                ? getBusinessName(selectedBusiness)
                : "Select business"}
            </Typography>
          );
        }}
      >
        {businesses.map((business) => {
          const businessId = getBusinessId(business);

          return (
            <MenuItem key={businessId} value={String(businessId)}>
              <Stack spacing={0.25}>
                <Typography variant="body2" fontWeight={600}>
                  {getBusinessName(business)}
                </Typography>

                {business.businessCode && (
                  <Typography variant="caption" color="text.secondary">
                    {business.businessCode}
                  </Typography>
                )}
              </Stack>
            </MenuItem>
          );
        })}
      </Select>
    </FormControl>
  );
}
