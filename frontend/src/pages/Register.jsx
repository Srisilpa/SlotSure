
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { HeartPulse } from 'lucide-react';
import api from '../api/axiosConfig';
import './Register.css';

function Register() {
  const navigate = useNavigate();

  const [role, setRole] = useState('PATIENT');
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phoneNumber: '',
    specialization: '',
    qualification: '',
    experience: '',
    consultationFee: '',
  });

  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    const payload = {
      fullName: form.fullName,
      email: form.email,
      password: form.password,
      role,
    };

    if (role === 'PATIENT') {
      payload.phoneNumber = form.phoneNumber;
    } else {
      payload.specialization = form.specialization;
      payload.qualification = form.qualification;
      payload.experience = Number(form.experience);
      payload.consultationFee = Number(form.consultationFee);
    }

    try {
      await api.post('/auth/register', payload);

      navigate('/verify-email', {
        state: { email: form.email },
      });
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Registration failed. Please check your details.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="register-page">
      <div className="register-card">
        <Link to="/" className="register-logo">
          <HeartPulse size={32} />
          <span>SlotSure</span>
        </Link>

        <h2>Create Your Account</h2>
        <p className="register-subtitle">
          Join SlotSure and get started
        </p>

        <div className="role-selector">
          <button
            type="button"
            className={role === 'PATIENT' ? 'active' : ''}
            onClick={() => setRole('PATIENT')}
          >
            Patient
          </button>

          <button
            type="button"
            className={role === 'DOCTOR' ? 'active' : ''}
            onClick={() => setRole('DOCTOR')}
          >
            Doctor
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <label>Full Name</label>
          <input
            name="fullName"
            placeholder="Enter your full name"
            value={form.fullName}
            onChange={handleChange}
            minLength={2}
            maxLength={100}
            required
          />

          <label>Email Address</label>
          <input
            type="email"
            name="email"
            placeholder="Enter your email"
            value={form.email}
            onChange={handleChange}
            required
          />

          <label>Password</label>
          <input
            type="password"
            name="password"
            placeholder="Create a password (minimum 6 characters)"
            value={form.password}
            onChange={handleChange}
            minLength={6}
            maxLength={100}
            required
          />

          {role === 'PATIENT' && (
            <>
              <label>Phone Number</label>
              <input
                type="tel"
                name="phoneNumber"
                placeholder="Enter your phone number"
                value={form.phoneNumber}
                onChange={handleChange}
                maxLength={20}
              />
            </>
          )}

          {role === 'DOCTOR' && (
            <>
              <label>Specialization</label>
              <input
                name="specialization"
                placeholder="e.g. Cardiology"
                value={form.specialization}
                onChange={handleChange}
                maxLength={100}
                required
              />

              <label>Qualification</label>
              <input
                name="qualification"
                placeholder="e.g. MBBS, MD"
                value={form.qualification}
                onChange={handleChange}
                maxLength={150}
                required
              />

              <label>Years of Experience</label>
              <input
                type="number"
                name="experience"
                placeholder="Enter experience"
                value={form.experience}
                onChange={handleChange}
                min="0"
                required
              />

              <label>Consultation Fee (₹)</label>
              <input
                type="number"
                name="consultationFee"
                placeholder="Enter consultation fee"
                value={form.consultationFee}
                onChange={handleChange}
                min="0"
                step="0.01"
                required
              />
            </>
          )}

          {error && <p className="register-error">{error}</p>}

          <button type="submit" disabled={loading}>
            {loading ? 'Creating Account...' : 'Create Account'}
          </button>
        </form>

        <p className="register-login">
          Already have an account? <Link to="/login">Login</Link>
        </p>

        <Link to="/" className="register-back">
          Back to Home
        </Link>
      </div>
    </div>
  );
}

export default Register;
