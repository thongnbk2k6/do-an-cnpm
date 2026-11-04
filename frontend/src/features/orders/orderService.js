import { apiRequest } from '../../shared/api/httpClient';

export const orderService = {
  placeOrder: (orderData) => 
    apiRequest('/orders', { method: 'POST', body: JSON.stringify(orderData) }),
  
  getCustomerOrders: () => 
    apiRequest('/orders'),
  
  getOrderDetail: (orderId) => 
    apiRequest(`/orders/${orderId}`),
  
  getAdminOrders: () => 
    apiRequest('/admin/orders'),
  
  updateOrderStatus: (orderId, status) => 
    apiRequest(`/admin/orders/${orderId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
};