import { useState } from "react";
import {
  Alert,
  Box,
  Button,
  Container,
  IconButton,
  InputAdornment,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import AgricultureOutlined from "@mui/icons-material/AgricultureOutlined";
import ArrowForward from "@mui/icons-material/ArrowForward";
import Visibility from "@mui/icons-material/Visibility";
import VisibilityOff from "@mui/icons-material/VisibilityOff";

const GREEN = "#286044";
const GOLD = "#d99a28";

export default function SignupPage({
  onSignup,
  onLogin,
  loading = false,
  error = "",
}) {
  const [form, setForm] = useState({
    organizationName: "",
    fullName: "",
    email: "",
    password: "",
    confirmPassword: "",
  });

  const [showPassword, setShowPassword] = useState(false);
  const [validationError, setValidationError] = useState("");

  const updateField = (field) => (event) => {
    setForm((previous) => ({
      ...previous,
      [field]: event.target.value,
    }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    setValidationError("");

    const organizationName = form.organizationName.trim();
    const fullName = form.fullName.trim();
    const email = form.email.trim();

    if (!organizationName || !fullName || !email || !form.password) {
      setValidationError("Please complete all required fields.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setValidationError("Please enter a valid email address.");
      return;
    }

    if (form.password.length < 12 || form.password.length > 72) {
      setValidationError("Password must be between 12 and 72 characters.");
      return;
    }

    if (new TextEncoder().encode(form.password).length > 72) {
      setValidationError("Password must not exceed 72 UTF-8 bytes.");
      return;
    }

    if (form.password !== form.confirmPassword) {
      setValidationError("Passwords do not match.");
      return;
    }

    onSignup?.({
      organizationName,
      fullName,
      email,
      password: form.password,
    });
  };

  return (
    <Box
      sx={{
        minHeight: "100vh",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        bgcolor: "#f5f7f4",
        px: 2,
        py: 5,
      }}
    >
      <Container maxWidth="sm">
        <Stack
          direction="row"
          alignItems="center"
          justifyContent="center"
          spacing={1.5}
          sx={{ mb: 3 }}
        >
          <AgricultureOutlined sx={{ color: GREEN, fontSize: 38 }} />
          <Typography variant="h5" fontWeight={800} color={GREEN}>
            JKServices
          </Typography>
        </Stack>

        <Paper
          elevation={0}
          sx={{
            p: { xs: 3, sm: 4.5 },
            borderRadius: 3,
            border: "1px solid #e7ebe6",
          }}
        >
          <Typography
            variant="overline"
            sx={{ color: GREEN, fontWeight: 700, letterSpacing: 2 }}
          >
            GET STARTED
          </Typography>

          <Typography
            variant="h4"
            fontWeight={750}
            sx={{ color: "#1d2b22", mt: 1 }}
          >
            Create your account
          </Typography>

          <Typography color="text.secondary" sx={{ mt: 1, mb: 3 }}>
            Set up your organization and become its first owner.
          </Typography>

          <Box component="form" onSubmit={handleSubmit}>
            <Stack spacing={2.2}>
              {(validationError || error) && (
                <Alert severity="error">{validationError || error}</Alert>
              )}

              <Typography fontWeight={700} color={GREEN}>
                Organization details
              </Typography>

              <TextField
                label="Organization name"
                placeholder="e.g. Green Valley Group"
                value={form.organizationName}
                onChange={updateField("organizationName")}
                disabled={loading}
                required
                fullWidth
              />

              <Typography fontWeight={700} color={GREEN} sx={{ pt: 1 }}>
                Owner account details
              </Typography>

              <TextField
                label="Full name"
                placeholder="Your full name"
                value={form.fullName}
                onChange={updateField("fullName")}
                disabled={loading}
                required
                fullWidth
              />

              <TextField
                label="Email address"
                placeholder="name@example.com"
                type="email"
                autoComplete="email"
                value={form.email}
                onChange={updateField("email")}
                disabled={loading}
                required
                fullWidth
              />

              <TextField
                label="Password"
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                value={form.password}
                onChange={updateField("password")}
                disabled={loading}
                required
                fullWidth
                helperText="Use 12–72 characters."
                InputProps={{
                  endAdornment: (
                    <InputAdornment position="end">
                      <IconButton
                        onClick={() => setShowPassword((value) => !value)}
                        edge="end"
                        aria-label={
                          showPassword ? "Hide password" : "Show password"
                        }
                      >
                        {showPassword ? <VisibilityOff /> : <Visibility />}
                      </IconButton>
                    </InputAdornment>
                  ),
                }}
              />

              <TextField
                label="Confirm password"
                type="password"
                autoComplete="new-password"
                value={form.confirmPassword}
                onChange={updateField("confirmPassword")}
                disabled={loading}
                required
                fullWidth
              />

              <Button
                type="submit"
                fullWidth
                variant="contained"
                disabled={loading}
                endIcon={!loading && <ArrowForward />}
                sx={{
                  mt: 1,
                  py: 1.5,
                  bgcolor: GREEN,
                  borderRadius: 2,
                  textTransform: "none",
                  fontSize: 16,
                  fontWeight: 700,
                  boxShadow: "none",
                  "&:hover": {
                    bgcolor: "#1e4b34",
                    boxShadow: "none",
                  },
                }}
              >
                {loading
                  ? "Creating account..."
                  : "Create organization account"}
              </Button>
            </Stack>
          </Box>

          <Typography
            variant="body2"
            color="text.secondary"
            textAlign="center"
            sx={{ mt: 3 }}
          >
            Already have an account?{" "}
            <Button
              onClick={onLogin}
              disabled={loading}
              sx={{
                textTransform: "none",
                color: GREEN,
                fontWeight: 700,
                minWidth: 0,
              }}
            >
              Sign in
            </Button>
          </Typography>
        </Paper>
      </Container>
    </Box>
  );
}
