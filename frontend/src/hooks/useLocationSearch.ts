import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import { LocationSearchResult } from '../types';

export interface GpsSelection {
  lat: number;
  lon: number;
  label?: string;
}

/**
 * Manages browser geolocation detection (300m grid privacy) and debounced Indian locality search.
 */
export function useLocationSearch(showToast: (msg: string) => void) {
  const [city, setCity] = useState<string>('DELHI');
  const [gpsCoords, setGpsCoords] = useState<GpsSelection | null>(null);
  const [gpsAttempted, setGpsAttempted] = useState(() => !('geolocation' in navigator));
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<LocationSearchResult[]>([]);
  const [searchOpen, setSearchOpen] = useState(false);

  const requestCurrentGps = useCallback(
    (silent = false) => {
      if (!('geolocation' in navigator)) {
        queueMicrotask(() => setGpsAttempted(true));
        if (!silent) showToast('Browser geolocation not available — using city preset.');
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          setGpsCoords({
            lat: pos.coords.latitude,
            lon: pos.coords.longitude,
            label: 'Current GPS Location (~300m Grid)'
          });
          setGpsAttempted(true);
          if (!silent) showToast('Centered on your current GPS location (300m DPDP grid).');
        },
        () => {
          setGpsAttempted(true);
          if (!silent) showToast('GPS permission unavailable — using default Indian city.');
        },
        { enableHighAccuracy: false, timeout: 4000, maximumAge: 180000 }
      );
    },
    [showToast]
  );

  useEffect(() => {
    if (!('geolocation' in navigator)) {
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setGpsCoords({
          lat: pos.coords.latitude,
          lon: pos.coords.longitude,
          label: 'Current GPS Location (~300m Grid)'
        });
        setGpsAttempted(true);
      },
      () => {
        setGpsAttempted(true);
      },
      { enableHighAccuracy: false, timeout: 4000, maximumAge: 180000 }
    );
  }, []);

  useEffect(() => {
    if (!searchOpen) return;
    const timer = window.setTimeout(async () => {
      try {
        const res = await api.searchLocations(searchQuery);
        setSearchResults(res);
      } catch {
        setSearchResults([]);
      }
    }, 220);
    return () => window.clearTimeout(timer);
  }, [searchQuery, searchOpen]);

  return {
    city,
    setCity,
    gpsCoords,
    setGpsCoords,
    gpsAttempted,
    searchQuery,
    setSearchQuery,
    searchResults,
    searchOpen,
    setSearchOpen,
    requestCurrentGps
  };
}
