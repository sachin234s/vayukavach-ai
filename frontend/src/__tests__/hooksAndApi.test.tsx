import { act, fireEvent, render, renderHook, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, api, getAuthToken, setAuthToken } from '../api';
import { ErrorBoundary } from '../components/ErrorBoundary';
import { useToast } from '../hooks/useToast';

describe('hooks, typed ApiError, and ErrorBoundary', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    vi.useRealTimers();
    localStorage.clear();
  });

  it('auto-clears toast notification after configured timeout', () => {
    vi.useFakeTimers();
    const { result } = renderHook(() => useToast(1000));

    act(() => result.current.showToast('Saved layout'));
    expect(result.current.toast).toBe('Saved layout');

    act(() => vi.advanceTimersByTime(1000));
    expect(result.current.toast).toBeNull();
  });

  it('throws typed ApiError with HTTP status code on non-ok fetch', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ error: 'Rate limit exceeded' }), {
        status: 429,
        headers: { 'Content-Type': 'application/json' }
      })
    );

    await expect(api.searchLocations('Delhi')).rejects.toMatchObject({
      name: 'ApiError',
      status: 429,
      message: 'Rate limit exceeded'
    });
    expect(new ApiError(400, 'Bad input').status).toBe(400);
  });

  it('stores and clears JWT auth token cleanly', () => {
    setAuthToken('jwt-sample');
    expect(getAuthToken()).toBe('jwt-sample');
    setAuthToken(null);
    expect(getAuthToken()).toBeNull();
  });

  it('catches rendering exceptions inside ErrorBoundary recovery UI', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
    const BrokenChild = () => {
      throw new Error('Chart stream failed');
    };

    render(
      <ErrorBoundary>
        <BrokenChild />
      </ErrorBoundary>
    );

    expect(screen.getByText('VayuKavach Shield Recovery')).toBeInTheDocument();
    expect(screen.getByText('Chart stream failed')).toBeInTheDocument();
    expect(screen.getByText('Reload Portal')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Reload Portal'));
    consoleSpy.mockRestore();
  });
});
