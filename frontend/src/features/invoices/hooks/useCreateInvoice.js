import { useState, useCallback } from "react";

import invoiceApi from "../api/invoiceApi";

const useCreateInvoice = (businessId) => {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const createInvoice = useCallback(
    async (request) => {
      if (!businessId || Number(businessId) <= 0) {
        const message = "Please select a valid business.";
        setError(message);
        throw new Error(message);
      }

      setLoading(true);
      setError(null);

      try {
        const response = await invoiceApi.createInvoice(businessId, request);

        return response;
      } catch (err) {
        const message =
          err.response?.data?.detail ||
          err.response?.data?.message ||
          err.message ||
          "Unable to create invoice.";

        setError(message);
        throw err;
      } finally {
        setLoading(false);
      }
    },
    [businessId],
  );

  return {
    createInvoice,
    loading,
    error,
    clearError: () => setError(null),
  };
};

export default useCreateInvoice;
