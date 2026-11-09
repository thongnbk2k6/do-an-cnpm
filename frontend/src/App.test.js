import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import App from './App';

test('loads the catalog from the backend and opens product details', async () => {
  const product = { id: 'p1', name: 'Ryzen 5 7600', price: 5290000, brand: 'AMD', category: 'CPU', availableQuantity: 3, specifications: { socket: 'AM5' } };
  global.fetch = jest.fn(url => Promise.resolve({ ok: true, json: async () => url.startsWith('/api/v1/categories') ? [{ id: 'c1', code: 'CPU', name: 'Bộ vi xử lý' }] : { items: [product], size: 12, totalItems: 1 } }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><App /></QueryClientProvider>);
  expect(await screen.findByText('Ryzen 5 7600')).toBeInTheDocument();
  fireEvent.click(screen.getByRole('button', { name: /xem chi tiết/i }));
  await waitFor(() => expect(screen.getByText('AM5')).toBeInTheDocument());
  expect(global.fetch).toHaveBeenCalledWith(expect.stringContaining('/api/v1/products?'));
});
