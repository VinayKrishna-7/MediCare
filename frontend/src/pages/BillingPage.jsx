import { useEffect, useState } from 'react';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import PaginationBar from '../components/PaginationBar';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

export default function BillingPage() {
  const { user } = useAuth();
  const [bills, setBills] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const [billForm, setBillForm] = useState({
    appointmentId: '',
    medicineCharges: 0,
    labCharges: 0,
    discountAmount: 0,
    taxPercent: 5
  });

  const [payTarget, setPayTarget] = useState(null);
  const [payForm, setPayForm] = useState({ amount: '', paymentMethod: 'UPI', notes: '' });

  const canGenerate = user?.role === 'ADMIN' || user?.role === 'RECEPTIONIST' || user?.role === 'DOCTOR';
  const canPay = user?.role === 'ADMIN' || user?.role === 'RECEPTIONIST' || user?.role === 'PATIENT';

  const loadData = () => {
    api.get(`/bills?page=${page}&size=6`).then((res) => {
      setBills(res.data.content || []);
      setTotalPages(res.data.totalPages || 0);
    });
    if (canGenerate) {
      api.get('/appointments?size=50').then((res) => {
        const unbilled = (res.data.content || []).filter((a) => !a.hasBill && a.status !== 'CANCELLED');
        setAppointments(unbilled);
        if (unbilled.length > 0 && !billForm.appointmentId) {
          setBillForm((prev) => ({ ...prev, appointmentId: String(unbilled[0].id) }));
        }
      });
    }
  };

  useEffect(() => {
    loadData();
  }, [page]);

  const handleGenerateBill = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await api.post('/bills', {
        appointmentId: Number(billForm.appointmentId),
        medicineCharges: Number(billForm.medicineCharges),
        labCharges: Number(billForm.labCharges),
        discountAmount: Number(billForm.discountAmount),
        taxPercent: Number(billForm.taxPercent)
      });
      setFeedback('Bill generated successfully.');
      setBillForm({ appointmentId: '', medicineCharges: 0, labCharges: 0, discountAmount: 0, taxPercent: 5 });
      loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to generate bill');
    }
  };

  const handleRecordPayment = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post(`/bills/${payTarget.id}/payments`, {
        amount: Number(payForm.amount),
        paymentMethod: payForm.paymentMethod,
        notes: payForm.notes
      });
      setPayTarget(null);
      setFeedback('Payment recorded successfully.');
      loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Payment failed');
    }
  };

  return (
    <DashboardLayout
      title="Billing & Payments"
      subtitle="Consultation invoices, tax calculation, and payment tracking"
    >
      {feedback && <div className="alert alert-success py-2 small">{feedback}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {canGenerate && (
        <div className="mc-card p-4 mb-4">
          <h5 className="fw-bold mb-3">Generate Consultation Bill</h5>
          {appointments.length === 0 ? (
            <p className="text-muted small mb-0">All active appointments already have bills generated.</p>
          ) : (
            <form onSubmit={handleGenerateBill} className="row g-2 align-items-end">
              <div className="col-md-4">
                <label className="form-label small fw-medium">Appointment *</label>
                <select className="form-select form-select-sm" required value={billForm.appointmentId} onChange={(e) => setBillForm({ ...billForm, appointmentId: e.target.value })}>
                  {appointments.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.appointmentCode} — {a.patientName} (Fee: ₹{a.consultationFee})
                    </option>
                  ))}
                </select>
              </div>
              <div className="col-md-2">
                <label className="form-label small fw-medium">Medicine (₹)</label>
                <input type="number" min="0" step="0.01" className="form-control form-control-sm" value={billForm.medicineCharges} onChange={(e) => setBillForm({ ...billForm, medicineCharges: e.target.value })} />
              </div>
              <div className="col-md-2">
                <label className="form-label small fw-medium">Lab (₹)</label>
                <input type="number" min="0" step="0.01" className="form-control form-control-sm" value={billForm.labCharges} onChange={(e) => setBillForm({ ...billForm, labCharges: e.target.value })} />
              </div>
              <div className="col-md-1">
                <label className="form-label small fw-medium">Disc (₹)</label>
                <input type="number" min="0" step="0.01" className="form-control form-control-sm" value={billForm.discountAmount} onChange={(e) => setBillForm({ ...billForm, discountAmount: e.target.value })} />
              </div>
              <div className="col-md-1">
                <label className="form-label small fw-medium">Tax %</label>
                <input type="number" min="0" step="0.1" className="form-control form-control-sm" value={billForm.taxPercent} onChange={(e) => setBillForm({ ...billForm, taxPercent: e.target.value })} />
              </div>
              <div className="col-md-2">
                <button type="submit" className="btn mc-btn-primary btn-sm w-100">Generate Bill</button>
              </div>
            </form>
          )}
        </div>
      )}

      <div className="row g-4">
        {bills.map((bill) => (
          <div className="col-lg-6" key={bill.id}>
            <div className="mc-card p-4 h-100">
              <div className="d-flex justify-content-between align-items-start mb-3">
                <div>
                  <h5 className="fw-bold mb-0">{bill.billNumber}</h5>
                  <small className="text-muted">
                    {bill.appointmentCode} • {bill.patientName} with {bill.doctorName}
                  </small>
                </div>
                <StatusBadge status={bill.status} />
              </div>

              <div className="small border-top border-bottom py-2 mb-3">
                <div className="d-flex justify-content-between"><span>Consultation Fee</span><span>₹{bill.consultationFee}</span></div>
                <div className="d-flex justify-content-between"><span>Medicine Charges</span><span>₹{bill.medicineCharges}</span></div>
                <div className="d-flex justify-content-between"><span>Lab Charges</span><span>₹{bill.labCharges}</span></div>
                <div className="d-flex justify-content-between"><span>Discount</span><span>- ₹{bill.discountAmount}</span></div>
                <div className="d-flex justify-content-between"><span>Tax</span><span>₹{bill.taxAmount}</span></div>
                <div className="d-flex justify-content-between fw-bold mt-2 pt-2 border-top">
                  <span>Total Amount</span><span>₹{bill.totalAmount}</span>
                </div>
                <div className="d-flex justify-content-between text-success">
                  <span>Paid Amount</span><span>₹{bill.paidAmount}</span>
                </div>
                <div className="d-flex justify-content-between fw-bold text-danger">
                  <span>Balance Due</span><span>₹{bill.balanceAmount}</span>
                </div>
              </div>

              {bill.payments?.length > 0 && (
                <div className="mb-3">
                  <div className="small fw-bold mb-1">Payment History</div>
                  {bill.payments.map((p) => (
                    <div key={p.id} className="small text-muted d-flex justify-content-between">
                      <span>{p.transactionReference} ({p.paymentMethod})</span>
                      <span>₹{p.amount}</span>
                    </div>
                  ))}
                </div>
              )}

              {canPay && bill.status !== 'PAID' && (
                <button
                  className="btn mc-btn-primary btn-sm"
                  onClick={() => {
                    setPayTarget(bill);
                    setPayForm({ amount: String(bill.balanceAmount), paymentMethod: 'UPI', notes: '' });
                  }}
                >
                  Pay / Record Payment
                </button>
              )}
            </div>
          </div>
        ))}
        {bills.length === 0 && (
          <div className="col-12"><div className="mc-card p-4 text-center text-muted">No bills found.</div></div>
        )}
      </div>

      <PaginationBar page={page} totalPages={totalPages} onPageChange={setPage} />

      {payTarget && (
        <div className="modal show d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content p-3">
              <div className="modal-header border-0">
                <h5 className="modal-title fw-bold">Pay {payTarget.billNumber}</h5>
                <button type="button" className="btn-close" onClick={() => setPayTarget(null)} />
              </div>
              <form onSubmit={handleRecordPayment}>
                <div className="modal-body">
                  <div className="mb-3">
                    <label className="form-label small fw-medium">Amount (Max ₹{payTarget.balanceAmount})</label>
                    <input
                      type="number"
                      step="0.01"
                      min="0.01"
                      max={payTarget.balanceAmount}
                      className="form-control"
                      required
                      value={payForm.amount}
                      onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })}
                    />
                  </div>
                  <div className="mb-3">
                    <label className="form-label small fw-medium">Payment Method</label>
                    <select className="form-select" value={payForm.paymentMethod} onChange={(e) => setPayForm({ ...payForm, paymentMethod: e.target.value })}>
                      <option value="UPI">UPI</option>
                      <option value="CARD">CARD</option>
                      <option value="CASH">CASH</option>
                      <option value="INSURANCE">INSURANCE</option>
                    </select>
                  </div>
                  <div>
                    <label className="form-label small fw-medium">Notes</label>
                    <input className="form-control" value={payForm.notes} onChange={(e) => setPayForm({ ...payForm, notes: e.target.value })} placeholder="Optional receipt reference" />
                  </div>
                </div>
                <div className="modal-footer border-0">
                  <button type="button" className="btn btn-light" onClick={() => setPayTarget(null)}>Cancel</button>
                  <button type="submit" className="btn mc-btn-primary">Confirm Payment</button>
                </div>
              </form>
            </div>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
