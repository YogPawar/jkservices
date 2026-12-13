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
  useMediaQuery,
} from "@mui/material";
import { useTheme } from "@mui/material/styles";
import Visibility from "@mui/icons-material/Visibility";
import VisibilityOff from "@mui/icons-material/VisibilityOff";
import AgricultureOutlined from "@mui/icons-material/AgricultureOutlined";
import ArrowForward from "@mui/icons-material/ArrowForward";

const GREEN = "#286044";
const GOLD = "#d99a28";

export default function LoginPage({
  onLogin,
  onForgotPassword,
  onSignup,
  loading = false,
  error = "",
}) {
  const theme = useTheme();
  const isMobile = useMediaQuery(theme.breakpoints.down("md"));

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [validationError, setValidationError] = useState("");

  const handleSubmit = (event) => {
    event.preventDefault();
    setValidationError("");

    if (!email.trim() || !password) {
      setValidationError("Please enter your email and password.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setValidationError("Please enter a valid email address.");
      return;
    }

    onLogin?.({
      email: email.trim(),
      password,
    });
  };

  return (
    <Box
      sx={{
        minHeight: "100vh",
        display: "flex",
        background: "#f5f7f4",
      }}
    >
      {!isMobile && (
        <Box
          sx={{
            width: "48%",
            minHeight: "100vh",
            background: `linear-gradient(145deg, ${GREEN} 0%, #183f2e 100%)`,
            color: "white",
            px: { md: 6, lg: 10 },
            py: 7,
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            position: "relative",
            overflow: "hidden",
          }}
        >
          <Box
            sx={{
              position: "absolute",
              width: 450,
              height: 450,
              borderRadius: "50%",
              border: "1px solid rgba(255,255,255,0.09)",
              right: -180,
              bottom: -150,
            }}
          />

          <Box sx={{ position: "relative", zIndex: 1 }}>
            <Stack direction="row" alignItems="center" spacing={1.5}>
              <Box
                sx={{
                  width: 46,
                  height: 46,
                  borderRadius: 2,
                  bgcolor: GOLD,
                  display: "grid",
                  placeItems: "center",
                }}
              >
                <AgricultureOutlined sx={{ color: "#fff", fontSize: 29 }} />
              </Box>
              <Typography variant="h5" fontWeight={800} letterSpacing={0.5}>
                JKServices
              </Typography>
            </Stack>
          </Box>

          <Box sx={{ maxWidth: 540, position: "relative", zIndex: 1 }}>
            <Typography
              variant="overline"
              sx={{ color: "#e8bd72", letterSpacing: 3, fontWeight: 700 }}
            >
              BUSINESS MANAGEMENT PLATFORM
            </Typography>

            <Typography
              sx={{
                fontSize: { md: 38, lg: 48 },
                fontWeight: 700,
                lineHeight: 1.2,
                mt: 2,
                mb: 3,
              }}
            >
              Manage your business.
              <Box component="span" sx={{ color: "#e8bd72" }}>
                {" "}
                Grow with confidence.
              </Box>
            </Typography>

            <Typography
              sx={{
                color: "rgba(255,255,255,0.76)",
                fontSize: 17,
                lineHeight: 1.8,
                maxWidth: 440,
              }}
            >
              One platform to organize your businesses, manage teams, and keep
              your operations connected.
            </Typography>

            <Stack direction="row" spacing={1} sx={{ mt: 5 }}>
              {[0, 1, 2].map((item) => (
                <Box
                  key={item}
                  sx={{
                    width: item === 0 ? 36 : 9,
                    height: 5,
                    borderRadius: 5,
                    bgcolor: item === 0 ? GOLD : "rgba(255,255,255,0.3)",
                  }}
                />
              ))}
            </Stack>
          </Box>

          <Typography
            variant="body2"
            sx={{ color: "rgba(255,255,255,0.55)", position: "relative" }}
          >
            © {new Date().getFullYear()} JKServices. All rights reserved.
          </Typography>
        </Box>
      )}

      <Box
        sx={{
          flex: 1,
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          px: 2.5,
          py: 5,
        }}
      >
        <Container maxWidth="xs">
          {isMobile && (
            <Stack
              direction="row"
              alignItems="center"
              justifyContent="center"
              spacing={1.5}
              sx={{ mb: 5 }}
            >
              <AgricultureOutlined sx={{ color: GREEN, fontSize: 35 }} />
              <Typography variant="h5" fontWeight={800} color={GREEN}>
                JKServices
              </Typography>
            </Stack>
          )}

          <Paper
            elevation={0}
            sx={{
              p: { xs: 3, sm: 4.5 },
              borderRadius: 3,
              border: "1px solid #e7ebe6",
              bgcolor: "#fff",
            }}
          >
            <Typography
              variant="overline"
              sx={{ color: GREEN, fontWeight: 700, letterSpacing: 2 }}
            >
              WELCOME BACK
            </Typography>

            <Typography
              variant="h4"
              fontWeight={750}
              sx={{ color: "#1d2b22", mt: 1 }}
            >
              Sign in
            </Typography>

            <Typography color="text.secondary" sx={{ mt: 1, mb: 4 }}>
              Enter your credentials to access your account.
            </Typography>

            <Box component="form" onSubmit={handleSubmit}>
              <Stack spacing={2.5}>
                {(validationError || error) && (
                  <Alert severity="error">{validationError || error}</Alert>
                )}

                <Box>
                  <Typography
                    variant="body2"
                    fontWeight={600}
                    sx={{ mb: 1, color: "#34443a" }}
                  >
                    Email address
                  </Typography>
                  <TextField
                    fullWidth
                    placeholder="name@company.com"
                    type="email"
                    autoComplete="username"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    disabled={loading}
                    size="medium"
                  />
                </Box>

                <Box>
                  <Typography
                    variant="body2"
                    fontWeight={600}
                    sx={{ mb: 1, color: "#34443a" }}
                  >
                    Password
                  </Typography>
                  <TextField
                    fullWidth
                    placeholder="Enter your password"
                    type={showPassword ? "text" : "password"}
                    autoComplete="current-password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    disabled={loading}
                    size="medium"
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
                </Box>

                <Box sx={{ display: "flex", justifyContent: "flex-end" }}>
                  <Button
                    onClick={onForgotPassword}
                    disabled={loading}
                    sx={{
                      textTransform: "none",
                      color: GREEN,
                      fontWeight: 600,
                    }}
                  >
                    Forgot password?
                  </Button>
                </Box>

                <Button
                  type="submit"
                  fullWidth
                  variant="contained"
                  disabled={loading}
                  endIcon={!loading && <ArrowForward />}
                  sx={{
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
                  {loading ? "Signing in..." : "Sign in to your account"}
                </Button>

                <Box sx={{ display: "flex", alignItems: "center", gap: 2 }}>
                  <Box sx={{ flex: 1, height: "1px", bgcolor: "#e7ebe6" }} />
                  <Typography variant="caption" color="text.secondary">
                    OR
                  </Typography>
                  <Box sx={{ flex: 1, height: "1px", bgcolor: "#e7ebe6" }} />
                </Box>

                <Button
                  fullWidth
                  variant="outlined"
                  onClick={onSignup}
                  disabled={loading}
                  sx={{
                    py: 1.4,
                    borderColor: GREEN,
                    color: GREEN,
                    borderRadius: 2,
                    textTransform: "none",
                    fontSize: 15,
                    fontWeight: 700,
                    "&:hover": {
                      borderColor: "#1e4b34",
                      bgcolor: "#f5f7f4",
                    },
                  }}
                >
                  Create a new organization
                </Button>
              </Stack>
            </Box>

            <Typography
              variant="caption"
              color="text.secondary"
              textAlign="center"
              display="block"
              sx={{ mt: 4, lineHeight: 1.7 }}
            >
              Secure access to your JKServices workspace.
            </Typography>
          </Paper>

          {isMobile && (
            <Typography
              variant="caption"
              color="text.secondary"
              textAlign="center"
              display="block"
              sx={{ mt: 4 }}
            >
              © {new Date().getFullYear()} JKServices
            </Typography>
          )}
        </Container>
      </Box>
    </Box>
  );
}
