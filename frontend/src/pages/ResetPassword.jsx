
import { useState } from 'react';
import { Link, useSearchParams, useNavigate } from 'react-router-dom';
import { HeartPulse } from 'lucide-react';
import api from '../api/axiosConfig';
import './ResetPassword.css';

function ResetPassword() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const token = searchParams.get('token') || '';

  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    if (!token) {
      setError('Invalid or missing password reset token.');
      return;
    }

    setLoading(true);

    try {
      const response = await api.post('/auth/reset-password', {
        token,
        newPassword,
      });

      setMessage(
        response.data.message || 'Password reset successfully!'
      );

      setTimeout(() => navigate('/login'), 1800);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Password reset failed. Please try again.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="reset-page">
      <div className="reset-card">
        <Link to="/" className="reset-logo">
          <HeartPulse size={32} />
          <span>SlotSure</span>
        </Link>

        <h2>Reset Password</h2>
        <p className="reset-subtitle">
          Create a new password for your SlotSure account.
        </p>

        <form onSubmit={handleSubmit}>
          <label>New Password</label>
          <input
            type="password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            placeholder="Enter new password"
            minLength={6}
            maxLength={100}
            required
          />

          <label>Confirm Password</label>
          <input
            type="password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="Confirm new password"
            minLength={6}
            maxLength={100}
            required
          />

          {error && <p className="reset-error">{error}</p>}
          {message && <p className="reset-success">{message}</p>}

          <button type="submit" disabled={loading}>
            {loading ? 'Resetting...' : 'Reset Password'}
          </button>
        </form>

        <Link to="/login" className="reset-back">
          Back to Login
        </Link>
      </div>
    </div>
  );
}

export default ResetPassword;
