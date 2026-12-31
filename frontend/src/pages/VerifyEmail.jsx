
import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { HeartPulse } from 'lucide-react';
import api from '../api/axiosConfig';
import './VerifyEmail.css';

function VerifyEmail() {
  const location = useLocation();
  const navigate = useNavigate();

  const [email, setEmail] = useState(location.state?.email || '');
  const [otp, setOtp] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);

  const handleVerify = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setLoading(true);

    try {
      const response = await api.post('/auth/verify-email', {
        email,
        otp,
      });

      setMessage(
        response.data.message || 'Email verified successfully!'
      );

      setTimeout(() => navigate('/login'), 1500);
    } catch (err) {
      setError(
        err.response?.data?.message || 'Invalid OTP. Please try again.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setMessage('');
    setResending(true);

    try {
      const response = await api.post('/auth/resend-email-otp', {
        email,
      });

      setMessage(
        response.data.message || 'A new OTP has been sent to your email.'
      );
    } catch (err) {
      setError(
        err.response?.data?.message || 'Could not resend OTP.'
      );
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="verify-page">
      <div className="verify-card">
        <Link to="/" className="verify-logo">
          <HeartPulse size={32} />
          <span>SlotSure</span>
        </Link>

        <h2>Verify Your Email</h2>
        <p className="verify-subtitle">
          Enter the OTP sent to your registered email address.
        </p>

        <form onSubmit={handleVerify}>
          <label>Email Address</label>
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Enter your registered email"
            required
          />

          <label>6-Digit OTP</label>
          <input
            type="text"
            value={otp}
            onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
            placeholder="Enter OTP"
            inputMode="numeric"
            maxLength={6}
            pattern="[0-9]{6}"
            required
          />

          {error && <p className="verify-error">{error}</p>}
          {message && <p className="verify-success">{message}</p>}

          <button type="submit" disabled={loading || otp.length !== 6}>
            {loading ? 'Verifying...' : 'Verify Email'}
          </button>
        </form>

        <button
          type="button"
          className="resend-btn"
          onClick={handleResend}
          disabled={resending || !email}
        >
          {resending ? 'Sending...' : 'Resend OTP'}
        </button>

        <p className="verify-login">
          Already verified? <Link to="/login">Login</Link>
        </p>
      </div>
    </div>
  );
}

export default VerifyEmail;
