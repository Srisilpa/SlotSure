import { useCallback, useEffect, useState } from 'react';
import {
    CalendarDays,
    Clock,
    UserRound,
    Mail,
    Phone,
    CheckCircle,
    XCircle,
    Check,
    RefreshCw
} from 'lucide-react';
import api from '../api/axiosConfig';
import './DoctorAppointments.css';

function DoctorAppointments() {
    const [appointments, setAppointments] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [selectedStatus, setSelectedStatus] = useState('ALL');
    const [selectedDate, setSelectedDate] = useState('');

    const fetchAppointments = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const params = {};

            if (selectedStatus !== 'ALL') {
                params.status = selectedStatus;
            }

            if (selectedDate) {
                params.date = selectedDate;
            }

            const response = await api.get('/doctor/appointments', {
                params
            });

            setAppointments(response.data);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to load appointments. Please try again.'
            );
        } finally {
            setLoading(false);
        }
    }, [selectedStatus, selectedDate]);

    useEffect(() => {
        let ignore = false;

        const loadAppointments = async () => {
            try {
                setLoading(true);
                setError('');

                const params = {};

                if (selectedStatus !== 'ALL') {
                    params.status = selectedStatus;
                }

                if (selectedDate) {
                    params.date = selectedDate;
                }

                const response = await api.get('/doctor/appointments', {
                    params
                });

                if (!ignore) {
                    setAppointments(response.data);
                }
            } catch (err) {
                if (!ignore) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load appointments. Please try again.'
                    );
                }
            } finally {
                if (!ignore) {
                    setLoading(false);
                }
            }
        };

        loadAppointments();

        return () => {
            ignore = true;
        };
    }, [selectedStatus, selectedDate]);

    const handleAction = async (appointmentId, action) => {
        try {
            setError('');

            await api.patch(
                `/doctor/appointments/${appointmentId}/${action}`
            );

            await fetchAppointments();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to update appointment.'
            );
        }
    };

    const formatDate = (date) => {
        return new Date(`${date}T00:00:00`).toLocaleDateString('en-IN', {
            day: 'numeric',
            month: 'short',
            year: 'numeric'
        });
    };

    const formatTime = (time) => {
        return new Date(`2000-01-01T${time}`).toLocaleTimeString('en-IN', {
            hour: 'numeric',
            minute: '2-digit',
            hour12: true
        });
    };

    return (
        <div className="doctor-appointments-page">
            <div className="appointments-header">
                <div>
                    <span className="appointments-eyebrow">
                        DOCTOR PORTAL
                    </span>
                    <h1>My Appointments</h1>
                    <p>View and manage your patient appointments.</p>
                </div>

                <button
                    className="appointments-refresh"
                    onClick={fetchAppointments}
                    disabled={loading}
                >
                    <RefreshCw size={17} />
                    Refresh
                </button>
            </div>

            <div className="appointments-filters">
                <div className="filter-group">
                    <label htmlFor="appointment-status">Status</label>
                    <select
                        id="appointment-status"
                        value={selectedStatus}
                        onChange={(e) => setSelectedStatus(e.target.value)}
                    >
                        <option value="ALL">All Appointments</option>
                        <option value="BOOKED">Booked</option>
                        <option value="ACCEPTED">Accepted</option>
                        <option value="REJECTED">Rejected</option>
                        <option value="COMPLETED">Completed</option>
                        <option value="CANCELLED">Cancelled</option>
                    </select>
                </div>

                <div className="filter-group">
                    <label htmlFor="appointment-date">Appointment Date</label>
                    <input
                        id="appointment-date"
                        type="date"
                        value={selectedDate}
                        onChange={(e) => setSelectedDate(e.target.value)}
                    />
                </div>

                <button
                    className="clear-filters"
                    onClick={() => {
                        setSelectedStatus('ALL');
                        setSelectedDate('');
                    }}
                >
                    Clear Filters
                </button>
            </div>

            {error && (
                <div className="appointments-error">
                    {error}
                </div>
            )}

            {loading ? (
                <div className="appointments-message">
                    Loading appointments...
                </div>
            ) : appointments.length === 0 ? (
                <div className="appointments-empty">
                    <CalendarDays size={45} />
                    <h3>No appointments found</h3>
                    <p>Appointments matching your filters will appear here.</p>
                </div>
            ) : (
                <div className="doctor-appointment-list">
                    {appointments.map((appointment) => (
                        <article
                            className="doctor-appointment-card"
                            key={appointment.appointmentId}
                        >
                            <div className="appointment-card-header">
                                <div>
                                    <span className="appointment-id">
                                        Appointment #{appointment.appointmentId}
                                    </span>
                                    <h3>{appointment.patientName}</h3>
                                </div>

                                <span
                                    className={`appointment-status ${appointment.status.toLowerCase()}`}
                                >
                                    {appointment.status}
                                </span>
                            </div>

                            <div className="patient-details">
                                <span>
                                    <UserRound size={16} />
                                    Patient ID: {appointment.patientId}
                                </span>
                                <span>
                                    <Mail size={16} />
                                    {appointment.patientEmail}
                                </span>
                                <span>
                                    <Phone size={16} />
                                    {appointment.patientPhoneNumber || 'Not provided'}
                                </span>
                            </div>

                            <div className="appointment-info">
                                <span>
                                    <CalendarDays size={17} />
                                    {formatDate(appointment.appointmentDate)}
                                </span>
                                <span>
                                    <Clock size={17} />
                                    {formatTime(appointment.startTime)} -{' '}
                                    {formatTime(appointment.endTime)}
                                </span>
                                <strong>
                                    ₹{appointment.consultationFee}
                                </strong>
                            </div>

                            {appointment.status === 'BOOKED' && (
                                <div className="appointment-actions">
                                    <button
                                        className="accept-appointment"
                                        onClick={() =>
                                            handleAction(
                                                appointment.appointmentId,
                                                'accept'
                                            )
                                        }
                                    >
                                        <Check size={17} />
                                        Accept
                                    </button>

                                    <button
                                        className="reject-appointment"
                                        onClick={() =>
                                            handleAction(
                                                appointment.appointmentId,
                                                'reject'
                                            )
                                        }
                                    >
                                        <XCircle size={17} />
                                        Reject
                                    </button>
                                </div>
                            )}

                            {appointment.status === 'ACCEPTED' && (
                                <div className="appointment-actions">
                                    <button
                                        className="complete-appointment"
                                        onClick={() =>
                                            handleAction(
                                                appointment.appointmentId,
                                                'complete'
                                            )
                                        }
                                    >
                                        <CheckCircle size={17} />
                                        Mark as Completed
                                    </button>
                                </div>
                            )}
                        </article>
                    ))}
                </div>
            )}
        </div>
    );
}

export default DoctorAppointments;