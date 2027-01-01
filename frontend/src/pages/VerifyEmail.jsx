import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { HeartPulse, Mail, Smartphone } from 'lucide-react';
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
    const [verified, setVerified] = useState(false);

    const handleVerify = async (e) => {
        e.preventDefault();
        setError('');
        setMessage('');

        if (otp.length !== 6) {
            setError('Please enter a valid 6-digit OTP.');
            return;
        }

        setLoading(true);

        try {
            const response = await api.post('/auth/verify-email', {
                email: email.trim(),
                otp,
            });

            setVerified(true);
            setMessage(
                response.data.message || 'Email verified successfully!'
            );
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Invalid or expired OTP. Please try again.'
            );
        } finally {
            setLoading(false);
        }
    };

    const handleResend = async () => {
        setError('');
        setMessage('');

        if (!email.trim()) {
            setError('Please enter your registered email address.');
            return;
        }

        setResending(true);

        try {
            const response = await api.post('/auth/resend-email-otp', {
                email: email.trim(),
            });

            setOtp('');
            setMessage(
                response.data.message ||
                'A new OTP has been sent to your email.'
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

                <div className="verify-icon">
                    <Mail size={30} />
                </div>

                <h2>Verify Your Email</h2>

                <p className="verify-subtitle">
                    We've sent a 6-digit verification code to your email.
                    Enter it below to activate your account.
                </p>

                {!verified && (
                    <>
                        <form onSubmit={handleVerify}>
                            <label>Email Address</label>
                            <input
                                type="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                placeholder="Enter your registered email"
                                required
                                disabled={loading}
                            />

                            <label>6-Digit OTP</label>
                            <input
                                type="text"
                                value={otp}
                                onChange={(e) =>
                                    setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))
                                }
                                placeholder="Enter 6-digit OTP"
                                inputMode="numeric"
                                autoComplete="one-time-code"
                                maxLength={6}
                                pattern="[0-9]{6}"
                                required
                                disabled={loading}
                            />

                            {error && (
                                <p className="verify-error">{error}</p>
                            )}

                            <button
                                type="submit"
                                disabled={loading || otp.length !== 6}
                            >
                                {loading ? 'Verifying...' : 'Verify Email'}
                            </button>
                        </form>

                        <button
                            type="button"
                            className="resend-btn"
                            onClick={handleResend}
                            disabled={resending || loading || !email.trim()}
                        >
                            {resending ? 'Sending...' : 'Resend OTP'}
                        </button>
                    </>
                )}

                {verified && (
                    <div className="phone-verification-notice">
                        <p className="verify-success">
                            {message}
                        </p>

                        <div className="verify-icon">
                            <Smartphone size={30} />
                        </div>

                        <h3>One More Step!</h3>

                        <p>
                            Your email is verified successfully.
                            Please verify your mobile number after logging in
                            to complete your account verification.
                        </p>

                        <p>
                            <strong>
                                Appointment booking will remain unavailable
                                until your mobile number is verified.
                            </strong>
                        </p>

                        <button
                            type="button"
                            onClick={() => navigate('/login')}
                        >
                            Continue to Login
                        </button>
                    </div>
                )}

                {!verified && (
                    <>
                        {message && (
                            <p className="verify-success">{message}</p>
                        )}

                        <p className="verify-login">
                            Already verified? <Link to="/login">Login</Link>
                        </p>

                        <Link to="/register" className="verify-register">
                            Back to Registration
                        </Link>
                    </>
                )}
            </div>
        </div>
    );
}

export default VerifyEmail;
