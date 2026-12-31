import { useEffect, useState } from 'react';
import { Search, UserRound, Stethoscope, IndianRupee } from 'lucide-react';
import api from '../api/axiosConfig';
import './FindDoctors.css';
import { Link } from 'react-router-dom';

function FindDoctors() {
  const [doctors, setDoctors] = useState([]);
  const [specialization, setSpecialization] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchDoctors = async (searchValue = '') => {
    try {
      setLoading(true);
      setError('');

      const response = await api.get('/doctors', {
        params: searchValue.trim()
          ? { specialization: searchValue.trim() }
          : {},
      });

      setDoctors(response.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to load doctors. Please try again.'
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const loadDoctors = async () => {
      try {
        setLoading(true);
        setError('');

        const response = await api.get('/doctors');
        setDoctors(response.data);
      } catch (err) {
        setError(
          err.response?.data?.message ||
          'Unable to load doctors. Please try again.'
        );
      } finally {
        setLoading(false);
      }
    };

    loadDoctors();
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    fetchDoctors(specialization);
  };

  const handleClear = () => {
    setSpecialization('');
    fetchDoctors();
  };

  return (
    <div className="find-doctors-page">
      <header className="doctors-header">
        <div>
          <h1>Find Doctors</h1>
          <p>Find the right doctor for your healthcare needs.</p>
        </div>
      </header>

      <section className="doctor-search-section">
        <h2>Search for a Doctor</h2>

        <form className="doctor-search-form" onSubmit={handleSearch}>
          <div className="doctor-search-input">
            <Search size={20} />
            <input
              type="text"
              placeholder="Enter specialization (e.g. Cardiology)"
              value={specialization}
              onChange={(e) => setSpecialization(e.target.value)}
            />
          </div>

          <button type="submit" disabled={loading}>
            Search
          </button>

          <button
            type="button"
            className="clear-search-button"
            onClick={handleClear}
          >
            Clear
          </button>
        </form>
      </section>

      <section className="doctors-list-section">
        <div className="doctors-list-heading">
          <h2>Available Doctors</h2>
          {!loading && (
            <span>{doctors.length} doctor(s) found</span>
          )}
        </div>

        {loading && (
          <p className="doctors-message">Loading doctors...</p>
        )}

        {error && (
          <p className="doctors-error">{error}</p>
        )}

        {!loading && !error && doctors.length === 0 && (
          <div className="no-doctors">
            <Stethoscope size={40} />
            <h3>No doctors found</h3>
            <p>Try searching with another specialization.</p>
          </div>
        )}

        {!loading && !error && doctors.length > 0 && (
          <div className="doctors-grid">
            {doctors.map((doctor) => (
              <article className="doctor-card" key={doctor.id}>
                <div className="doctor-card-top">
                  <div className="doctor-avatar">
                    <UserRound size={30} />
                  </div>

                  <div>
				  <h3>
				    {doctor.fullName?.toLowerCase().startsWith('dr.')
				      ? doctor.fullName
				      : `Dr. ${doctor.fullName}`}
				  </h3>
                    <p className="doctor-specialization">
                      {doctor.specialization}
                    </p>
                  </div>
                </div>

                <div className="doctor-details">
                  <p>
                    <strong>Qualification:</strong>{' '}
                    {doctor.qualification || 'Not specified'}
                  </p>

                  <p>
                    <strong>Experience:</strong>{' '}
                    {doctor.experience ?? 0} years
                  </p>

                  <p className="doctor-fee">
                    <IndianRupee size={16} />
                    <strong>{doctor.consultationFee}</strong>
                    <span> consultation fee</span>
                  </p>
				  <Link
				    to={`/patient/doctors/${doctor.id}`}
				    className="view-doctor-button"
				  >
				    View Profile
				  </Link>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

export default FindDoctors;
