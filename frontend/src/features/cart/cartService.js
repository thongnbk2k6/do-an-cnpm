import { apiRequest } from '../../shared/api/httpClient';

export const cartService = {
  getCart: () => 
    apiRequest('/cart'),
  
  updateQuantity: (itemId, quantity) => 
    apiRequest(`/cart/items/${itemId}`, { method: 'PATCH', body: JSON.stringify({ quantity }) }),
  
  removeItem: (itemId) => 
    apiRequest(`/cart/items/${itemId}`, { method: 'DELETE' }),
  
  addBuildToCart: (buildId) => 
    apiRequest('/cart/builds', { method: 'POST', body: JSON.stringify({ buildId }) })
};