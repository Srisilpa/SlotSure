import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, UserRound, IndianRupee } from 'lucide-react';
import api from '../api/axiosConfig';
import './DoctorDetails.css';

function DoctorDetails() {
  const { id } = useParams();

  const [doctor, setDoctor] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchDoctor = async () => {
      try {
        setLoading(true);
        setError('');

        const response = await api.get(`/doctors/${id}`);
        setDoctor(response.data);
      } catch (err) {
        setError(
          err.response?.data?.message ||
          'Unable to load doctor profile.'
        );
      } finally {
        setLoading(false);
      }
    };

    fetchDoctor();
  }, [id]);

  if (loading) {
    return <div className="doctor-details-page">Loading doctor profile...</div>;
  }

  if (error || !doctor) {
    return (
      <div className="doctor-details-page">
        <p className="doctor-profile-error">
          {error || 'Doctor not found.'}
        </p>
        <Link to="/patient/doctors" className="back-doctors-link">
          <ArrowLeft size={18} /> Back to Doctors
        </Link>
      </div>
    );
  }

  const doctorName = doctor.fullName?.toLowerCase().startsWith('dr.')
    ? doctor.fullName
    : `Dr. ${doctor.fullName}`;

  return (
    <div className="doctor-details-page">
      <Link to="/patient/doctors" className="back-doctors-link">
        <ArrowLeft size={18} />
        Back to Doctors
      </Link>

      <div className="doctor-profile-card">
        <div className="doctor-profile-header">
          <div className="doctor-profile-avatar">
            <UserRound size={48} />
          </div>

          <div>
            <h1>{doctorName}</h1>
            <p>{doctor.specialization}</p>
          </div>
        </div>

        <div className="doctor-profile-information">
          <div className="profile-info-item">
            <span>Qualification</span>
            <strong>{doctor.qualification || 'Not specified'}</strong>
          </div>

          <div className="profile-info-item">
            <span>Experience</span>
            <strong>{doctor.experience ?? 0} years</strong>
          </div>

          <div className="profile-info-item">
            <span>Consultation Fee</span>
            <strong className="profile-fee">
              <IndianRupee size={17} />
              {doctor.consultationFee}
            </strong>
          </div>
        </div>

        <div className="doctor-profile-actions">
		<Link
		  to={`/patient/doctors/${id}/book`}
		  className="book-appointment-button"
		>
		  Book Appointment
		</Link>
        </div>
      </div>
    </div>
  );
}

export default DoctorDetails;
