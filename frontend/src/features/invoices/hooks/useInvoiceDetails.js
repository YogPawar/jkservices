import { useState, useCallback, useEffect } from "react";

const useInvoiceDetails = (loadInvoice, invoiceId) => {
  const [invoice, setInvoice] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const fetchInvoice = useCallback(async () => {
    if (!invoiceId || typeof loadInvoice !== "function") {
      setInvoice(null);
      return null;
    }

    setLoading(true);
    setError(null);

    try {
      const response = await loadInvoice(invoiceId);
      setInvoice(response);
      return response;
    } catch (err) {
      const message =
        err.response?.data?.detail ||
        err.response?.data?.message ||
        err.message ||
        "Unable to load invoice details.";

      setError(message);
      setInvoice(null);
      throw err;
    } finally {
      setLoading(false);
    }
  }, [loadInvoice, invoiceId]);

  useEffect(() => {
    let active = true;

    const load = async () => {
      if (!invoiceId || typeof loadInvoice !== "function") {
        setInvoice(null);
        setError(null);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);

      try {
        const response = await loadInvoice(invoiceId);

        if (active) {
          setInvoice(response);
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.detail ||
              err.response?.data?.message ||
              err.message ||
              "Unable to load invoice details.",
          );
          setInvoice(null);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    load();

    return () => {
      active = false;
    };
  }, [loadInvoice, invoiceId]);

  return {
    invoice,
    setInvoice,
    loading,
    error,
    fetchInvoice,
  };
};

export default useInvoiceDetails;
