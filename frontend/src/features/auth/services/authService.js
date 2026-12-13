import api from "../../../api/client";

const login = async (credentials) => {
  const response = await api.post("/auth/login", credentials);
  return response.data;
};

const registerOrganization = async (registration) => {
  const response = await api.post(
    "/registration/register-organization",
    registration,
  );
  return response.data;
};

const getCurrentUser = async () => {
  const response = await api.get("/auth/me");
  return response.data;
};

const authService = {
  login,
  registerOrganization,
  getCurrentUser,
};

export default authService;
