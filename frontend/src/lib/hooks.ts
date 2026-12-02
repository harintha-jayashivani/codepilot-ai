"use client";

import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "./api";
import type { Capabilities } from "./types";

export interface Resource<T> {
  data: T | null;
  error: string | null;
  loading: boolean;
  reload: () => void;
  setData: (data: T | null) => void;
}

/** Loads a GET endpoint and tracks loading/error state. Pass null to skip loading. */
export function useResource<T>(path: string | null): Resource<T> {
  const [nonce, setNonce] = useState(0);
  const key = path === null ? null : `${path}#${nonce}`;
  const [state, setState] = useState<{ key: string | null; data: T | null; error: string | null }>({ key: null, data: null, error: null });

  useEffect(() => {
    if (path === null || key === null) return;
    let cancelled = false;
    api
      .get<T>(path)
      .then((data) => {
        if (!cancelled) setState({ key, data, error: null });
      })
      .catch((e) => {
        if (!cancelled) setState((s) => ({ key, data: s.data, error: errorMessage(e) }));
      });
    return () => {
      cancelled = true;
    };
  }, [path, key]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  const setData = useCallback((data: T | null) => setState((s) => ({ ...s, data })), []);
  return {
    data: state.data,
    error: state.key === key ? state.error : null,
    loading: key !== null && state.key !== key,
    reload,
    setData,
  };
}

let capabilitiesPromise: Promise<Capabilities> | null = null;

export function useCapabilities(): Capabilities | null {
  const [caps, setCaps] = useState<Capabilities | null>(null);
  useEffect(() => {
    capabilitiesPromise ??= api.get<Capabilities>("/api/meta/capabilities").catch((e) => {
      capabilitiesPromise = null;
      throw e;
    });
    capabilitiesPromise.then(setCaps).catch(() => setCaps(null));
  }, []);
  return caps;
}
