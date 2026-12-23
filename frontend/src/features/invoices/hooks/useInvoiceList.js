import { useState, useCallback, useEffect } from "react";

import {
  DEFAULT_INVOICE_FILTERS,
  DEFAULT_INVOICE_PAGE,
  DEFAULT_INVOICE_PAGE_SIZE,
} from "../constants/invoiceConstants";

const getErrorMessage = (err) =>
  err.response?.data?.detail ||
  err.response?.data?.message ||
  err.message ||
  "Unable to load invoices.";

const useInvoiceList = (loadInvoices) => {
  const [invoices, setInvoices] = useState([]);
  const [summary, setSummary] = useState(null);
  const [filters, setFilters] = useState(DEFAULT_INVOICE_FILTERS);
  const [page, setPage] = useState(DEFAULT_INVOICE_PAGE);
  const [pageSize, setPageSize] = useState(DEFAULT_INVOICE_PAGE_SIZE);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const updateFilter = useCallback((field, value) => {
    setFilters((previous) => ({
      ...previous,
      [field]: value,
    }));

    setPage(DEFAULT_INVOICE_PAGE);
  }, []);

  const clearFilters = useCallback(() => {
    setFilters({ ...DEFAULT_INVOICE_FILTERS });
    setPage(DEFAULT_INVOICE_PAGE);
  }, []);

  const fetchInvoices = useCallback(async () => {
    if (typeof loadInvoices !== "function") {
      setError("Invoice list API is not configured.");
      setInvoices([]);
      setTotalElements(0);
      return null;
    }

    setLoading(true);
    setError(null);

    try {
      const response = await loadInvoices({
        ...filters,
        page,
        size: pageSize,
      });

      const content = response?.content ?? response?.invoices ?? [];

      setInvoices(Array.isArray(content) ? content : []);
      setSummary(response?.summary ?? null);
      setTotalElements(response?.totalElements ?? response?.totalItems ?? 0);

      return response;
    } catch (err) {
      setError(getErrorMessage(err));
      setInvoices([]);
      setSummary(null);
      setTotalElements(0);
      throw err;
    } finally {
      setLoading(false);
    }
  }, [loadInvoices, filters, page, pageSize]);

  useEffect(() => {
    let active = true;

    const load = async () => {
      if (typeof loadInvoices !== "function") {
        setError("Invoice list API is not configured.");
        setInvoices([]);
        setTotalElements(0);
        return;
      }

      setLoading(true);
      setError(null);

      try {
        const response = await loadInvoices({
          ...filters,
          page,
          size: pageSize,
        });

        if (!active) return;

        const content = response?.content ?? response?.invoices ?? [];

        setInvoices(Array.isArray(content) ? content : []);
        setSummary(response?.summary ?? null);
        setTotalElements(response?.totalElements ?? response?.totalItems ?? 0);
      } catch (err) {
        if (!active) return;

        setError(getErrorMessage(err));
        setInvoices([]);
        setSummary(null);
        setTotalElements(0);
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
  }, [loadInvoices, filters, page, pageSize]);

  return {
    invoices,
    summary,
    filters,
    page,
    pageSize,
    totalElements,
    loading,
    error,
    setPage,
    setPageSize,
    updateFilter,
    clearFilters,
    fetchInvoices,
  };
};

export default useInvoiceList;
