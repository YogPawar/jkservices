import { useCallback, useEffect, useState } from "react";
import { getFarmerWorkHistory, getWorkEntry } from "../api/workEntryService";

export default function useWorkEntries(
  businessId,
  farmerId,
  page = 0,
  size = 20,
) {
  const [entries, setEntries] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadHistory = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const response = await getFarmerWorkHistory(
        businessId,
        farmerId,
        page,
        size,
      );

      if (response?.success === false) {
        throw new Error(response.message || "Unable to load work history");
      }

      const data = response?.data;

      setEntries(data?.content || []);
      setTotalElements(data?.totalElements || 0);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          err.message ||
          "Unable to load work history",
      );
    } finally {
      setLoading(false);
    }
  }, [businessId, farmerId, page, size]);

  useEffect(() => {
    if (businessId && farmerId) loadHistory();
  }, [businessId, farmerId, loadHistory]);

  return {
    entries,
    totalElements,
    loading,
    error,
    reload: loadHistory,
  };
}

export function useWorkEntry(businessId, farmerId, workEntryId) {
  const [entry, setEntry] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadEntry() {
      setLoading(true);
      setError("");

      try {
        const response = await getWorkEntry(businessId, farmerId, workEntryId);

        if (response?.success === false) {
          throw new Error(response.message || "Unable to load work entry");
        }

        if (active) setEntry(response.data);
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              err.message ||
              "Unable to load work entry",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    if (businessId && farmerId && workEntryId) loadEntry();

    return () => {
      active = false;
    };
  }, [businessId, farmerId, workEntryId]);

  return { entry, loading, error };
}
