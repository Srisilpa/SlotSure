import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Clock, IndianRupee } from 'lucide-react';
import api from '../api/axiosConfig';
import './BookAppointment.css';

function BookAppointment() {
  const { id } = useParams();

  const [doctor, setDoctor] = useState(null);
  const [dates, setDates] = useState([]);
  const [selectedDate, setSelectedDate] = useState('');
  const [slots, setSlots] = useState([]);
  const [selectedSlot, setSelectedSlot] = useState('');
  const [loading, setLoading] = useState(true);
  const [slotsLoading, setSlotsLoading] = useState(false);
  const [booking, setBooking] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    const loadBookingDetails = async () => {
      try {
        setLoading(true);
        setError('');

        const [doctorResponse, datesResponse] = await Promise.all([
          api.get(`/doctors/${id}`),
          api.get(`/doctors/${id}/availability/dates`),
        ]);

        setDoctor(doctorResponse.data);
        setDates(datesResponse.data || []);
      } catch (err) {
        setError(
          err.response?.data?.message ||
          'Unable to load booking details.'
        );
      } finally {
        setLoading(false);
      }
    };

    loadBookingDetails();
  }, [id]);

  const handleDateChange = async (date) => {
    setSelectedDate(date);
    setSelectedSlot('');
    setSlots([]);
    setError('');
    setSuccess('');

    if (!date) return;

    try {
      setSlotsLoading(true);

      const response = await api.get(
        `/doctors/${id}/availability/${date}`
      );

      setSlots(response.data || []);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to load available time slots.'
      );
    } finally {
      setSlotsLoading(false);
    }
  };

  const handleBooking = async () => {
    if (!selectedDate || !selectedSlot) {
      setError('Please select a date and time slot.');
      return;
    }

    try {
      setBooking(true);
      setError('');
      setSuccess('');

      const token = localStorage.getItem('token');

      const response = await api.post(
        '/appointments',
        {
          doctorId: Number(id),
          appointmentDate: selectedDate,
          startTime: selectedSlot,
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      setSuccess(
        `Appointment booked successfully! Your appointment ID is ${response.data.appointmentId}.`
      );

      setSelectedSlot('');
	  } catch (err) {
	    setError(
	      err.response?.data?.message ||
	      'Unable to book appointment. Please try another slot.'
	    );

	    // Refresh slots without clearing the error message.
	    try {
	      const response = await api.get(
	        `/doctors/${id}/availability/${selectedDate}`
	      );
	      setSlots(response.data || []);
	    } catch (refreshError) {
	      console.error('Unable to refresh available slots:', refreshError);
	    }
	  } finally {
	    setBooking(false);
	  }
  };

  if (loading) {
    return (
      <div className="booking-page">
        Loading appointment details...
      </div>
    );
  }

  if (error && !doctor) {
    return (
      <div className="booking-page">
        <p className="booking-error">{error}</p>
        <Link to="/patient/doctors">
          <ArrowLeft size={18} /> Back to Doctors
        </Link>
      </div>
    );
  }

  if (!doctor) return null;

  const doctorName = doctor.fullName?.toLowerCase().startsWith('dr.')
    ? doctor.fullName
    : `Dr. ${doctor.fullName}`;

  return (
    <div className="booking-page">
      <Link
        to={`/patient/doctors/${id}`}
        className="booking-back-link"
      >
        <ArrowLeft size={18} />
        Back to Doctor Profile
      </Link>

      <div className="booking-container">
        <h1>Book an Appointment</h1>
        <p className="booking-subtitle">
          Choose your preferred date and available time slot.
        </p>

        <div className="booking-doctor-card">
          <div>
            <h2>{doctorName}</h2>
            <p>{doctor.specialization}</p>
          </div>

          <div className="booking-fee">
            <IndianRupee size={17} />
            {doctor.consultationFee}
          </div>
        </div>

        <section className="booking-section">
          <h2>
            <CalendarDays size={20} />
            Select Appointment Date
          </h2>

          {dates.length === 0 ? (
            <p className="booking-info">
              No available dates for this doctor currently.
            </p>
          ) : (
            <div className="booking-date-list">
              {dates.map((date) => (
                <button
                  key={date}
                  type="button"
                  className={
                    selectedDate === date
                      ? 'booking-date selected'
                      : 'booking-date'
                  }
                  onClick={() => handleDateChange(date)}
                >
                  {new Date(`${date}T00:00:00`).toLocaleDateString(
                    'en-IN',
                    {
                      day: 'numeric',
                      month: 'short',
                      year: 'numeric',
                    }
                  )}
                </button>
              ))}
            </div>
          )}
        </section>

        {selectedDate && (
          <section className="booking-section">
            <h2>
              <Clock size={20} />
              Available Time Slots
            </h2>

            {slotsLoading && (
              <p className="booking-info">Loading available slots...</p>
            )}

            {!slotsLoading && slots.length === 0 && (
              <p className="booking-info">
                No available slots for this date.
              </p>
            )}

            {!slotsLoading && slots.length > 0 && (
              <div className="booking-slot-list">
                {slots.map((slot) => (
                  <button
                    key={slot.startTime}
                    type="button"
                    className={
                      selectedSlot === slot.startTime
                        ? 'booking-slot selected'
                        : 'booking-slot'
                    }
                    onClick={() => setSelectedSlot(slot.startTime)}
                  >
                    {slot.startTime.slice(0, 5)} - {slot.endTime.slice(0, 5)}
                  </button>
                ))}
              </div>
            )}
          </section>
        )}

        {error && (
          <p className="booking-error">{error}</p>
        )}

        {success && (
          <div className="booking-success">
            {success}
          </div>
        )}

        <button
          type="button"
          className="confirm-booking-button"
          onClick={handleBooking}
          disabled={!selectedDate || !selectedSlot || booking || slotsLoading}
        >
          {booking ? 'Booking...' : 'Confirm Appointment'}
        </button>
      </div>
    </div>
  );
}

export default BookAppointment;
