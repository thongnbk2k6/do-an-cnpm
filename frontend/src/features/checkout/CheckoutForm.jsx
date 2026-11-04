import { useState } from 'react';
import { orderService } from '../orders/orderService';
import Input from '../../shared/components/Input';
import Button from '../../shared/components/Button';
import styles from './CheckoutForm.module.css';

export default function CheckoutForm({ totalAmount, onSuccess }) {
  const [address, setAddress] = useState({ recipientName: '', phone: '', street: '', ward: '', province: '' });
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [promotionCode, setPromotionCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const payload = {
        shippingAddress: address,
        paymentMethod,
        promotionCode: promotionCode || null,
        confirmedTotal: totalAmount
      };
      const result = await orderService.placeOrder(payload);
      onSuccess(result);
    } catch (err) {
      setError(err.message || 'Checkout failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleAddressChange = (field, value) => {
    setAddress(prev => ({ ...prev, [field]: value }));
  };

  return (
    <form className={styles.checkoutWindow} onSubmit={handleSubmit}>
      
      <h3 className={styles.sectionTitle}>Shipping Information</h3>
      <div className={styles.addressGrid}>
        <Input label="Recipient Name" value={address.recipientName} onChange={e => handleAddressChange('recipientName', e.target.value)} required />
        <Input label="Phone Number" value={address.phone} onChange={e => handleAddressChange('phone', e.target.value)} required />
        <Input label="Province / City" value={address.province} onChange={e => handleAddressChange('province', e.target.value)} required />
        <Input label="Ward" value={address.ward} onChange={e => handleAddressChange('ward', e.target.value)} required />
        <div className={styles.fullWidth}>
          <Input label="Street Address" value={address.street} onChange={e => handleAddressChange('street', e.target.value)} required />
        </div>
      </div>
      
      <h3 className={styles.sectionTitle}>Payment Method</h3>
      <div className={styles.selectWrapper}>
        <label className={styles.selectLabel}>Select Payment</label>
        <select className={styles.selectBox} value={paymentMethod} onChange={e => setPaymentMethod(e.target.value)}>
          <option value="COD">Cash on Delivery (COD)</option>
          <option value="ONLINE">Online Payment (VNPAY)</option>
        </select>
      </div>

      <h3 className={styles.sectionTitle}>Order Summary</h3>
      <div className={styles.summarySection}>
        <Input label="Promotion Code (Optional)" value={promotionCode} onChange={e => setPromotionCode(e.target.value)} />
        
        <div className={styles.totalRow}>
          <span>TOTAL AMOUNT:</span>
          <span className={styles.totalPrice}>
            {new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(totalAmount)}
          </span>
        </div>
      </div>

      {error && <div className={styles.errorMessage}>{error}</div>}
      
      <div className={styles.actionRow}>
        <Button type="submit" variant="primary" block disabled={loading} className={styles.submitBtn}>
          {loading ? 'Processing...' : 'Place Order'}
        </Button>
      </div>
      
    </form>
  );
}