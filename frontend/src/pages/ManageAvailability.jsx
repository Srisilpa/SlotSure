import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
    ArrowLeft,
    CalendarDays,
    Clock,
    Trash2,
    PlusCircle
} from 'lucide-react';
import api from '../api/axiosConfig';
import './ManageAvailability.css';

function ManageAvailability() {
    const [availabilities, setAvailabilities] = useState([]);
    const [availableDate, setAvailableDate] = useState('');
    const [startTime, setStartTime] = useState('09:00');
    const [endTime, setEndTime] = useState('13:00');
    const [slotDurationMinutes, setSlotDurationMinutes] = useState(30);

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [deletingId, setDeletingId] = useState(null);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const today = new Date().toLocaleDateString('en-CA');

    const authHeaders = {
        headers: {
            Authorization: `Bearer ${localStorage.getItem('token')}`
        }
    };

    const fetchAvailabilities = async () => {
        try {
            setLoading(true);
            const response = await api.get(
                '/doctor/availability',
                authHeaders
            );
            setAvailabilities(response.data || []);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to load your availability.'
            );
        } finally {
            setLoading(false);
        }
    };

	useEffect(() => {
	    const loadAvailabilities = async () => {
	        try {
	            setLoading(true);

	            const response = await api.get(
	                '/doctor/availability',
	                authHeaders
	            );

	            setAvailabilities(response.data || []);
	        } catch (err) {
	            setError(
	                err.response?.data?.message ||
	                'Unable to load your availability.'
	            );
	        } finally {
	            setLoading(false);
	        }
	    };

	    loadAvailabilities();
	}, []);

    const handleSubmit = async (event) => {
        event.preventDefault();

        setError('');
        setSuccess('');

        if (!availableDate || !startTime || !endTime) {
            setError('Please fill in all required fields.');
            return;
        }

        if (startTime >= endTime) {
            setError('End time must be later than start time.');
            return;
        }

        try {
            setSaving(true);

            const response = await api.post(
                '/doctor/availability',
                {
                    availableDate,
                    startTime,
                    endTime,
                    slotDurationMinutes: Number(slotDurationMinutes)
                },
                authHeaders
            );

            setSuccess(
                `Availability added successfully for ${response.data.availableDate}.`
            );

            setAvailableDate('');
            await fetchAvailabilities();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to save availability. Please try again.'
            );
        } finally {
            setSaving(false);
        }
    };

    const handleDelete = async (id) => {
        const confirmed = window.confirm(
            'Are you sure you want to delete this availability?'
        );

        if (!confirmed) return;

        setError('');
        setSuccess('');

        try {
            setDeletingId(id);

            await api.delete(
                `/doctor/availability/${id}`,
                authHeaders
            );

            setSuccess('Availability deleted successfully.');
            await fetchAvailabilities();
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to delete availability.'
            );
        } finally {
            setDeletingId(null);
        }
    };

    return (
        <div className="manage-availability-page">
            <Link to="/doctor" className="availability-back-link">
                <ArrowLeft size={18} />
                Back to Dashboard
            </Link>

            <div className="availability-header">
                <div>
                    <h1>Manage Availability</h1>
                    <p>
                        Set your working dates and consultation hours
                        for patient bookings.
                    </p>
                </div>
                <CalendarDays size={42} />
            </div>

            {error && (
                <div className="availability-error">{error}</div>
            )}

            {success && (
                <div className="availability-success">{success}</div>
            )}

            <section className="availability-form-card">
                <h2>
                    <PlusCircle size={21} />
                    Add New Availability
                </h2>

                <form onSubmit={handleSubmit}>
                    <div className="availability-form-group">
                        <label htmlFor="availableDate">
                            Available Date
                        </label>
                        <input
                            id="availableDate"
                            type="date"
                            min={today}
                            value={availableDate}
                            onChange={(e) => setAvailableDate(e.target.value)}
                            required
                        />
                    </div>

                    <div className="availability-form-row">
                        <div className="availability-form-group">
                            <label htmlFor="startTime">
                                Start Time
                            </label>
                            <input
                                id="startTime"
                                type="time"
                                value={startTime}
                                onChange={(e) => setStartTime(e.target.value)}
                                required
                            />
                        </div>

                        <div className="availability-form-group">
                            <label htmlFor="endTime">
                                End Time
                            </label>
                            <input
                                id="endTime"
                                type="time"
                                value={endTime}
                                onChange={(e) => setEndTime(e.target.value)}
                                required
                            />
                        </div>
                    </div>

                    <div className="availability-form-group">
                        <label htmlFor="slotDuration">
                            Appointment Slot Duration
                        </label>
                        <select
                            id="slotDuration"
                            value={slotDurationMinutes}
                            onChange={(e) =>
                                setSlotDurationMinutes(e.target.value)
                            }
                        >
                            <option value={15}>15 minutes</option>
                            <option value={30}>30 minutes</option>
                            <option value={60}>60 minutes</option>
                        </select>
                    </div>

                    <button
                        type="submit"
                        className="availability-save-button"
                        disabled={saving}
                    >
                        {saving ? 'Saving...' : 'Save Availability'}
                    </button>
                </form>
            </section>

            <section className="availability-list-card">
                <h2>
                    <Clock size={21} />
                    Your Existing Availability
                </h2>

                {loading ? (
                    <p className="availability-info">Loading availability...</p>
                ) : availabilities.length === 0 ? (
                    <p className="availability-info">
                        You haven't added any availability yet.
                    </p>
                ) : (
                    <div className="availability-table-wrapper">
                        <table className="availability-table">
                            <thead>
                                <tr>
                                    <th>Date</th>
                                    <th>Start Time</th>
                                    <th>End Time</th>
                                    <th>Slot Duration</th>
                                    <th>Action</th>
                                </tr>
                            </thead>

                            <tbody>
                                {availabilities.map((item) => (
                                    <tr key={item.id}>
                                        <td>{item.availableDate}</td>
                                        <td>{item.startTime?.slice(0, 5)}</td>
                                        <td>{item.endTime?.slice(0, 5)}</td>
                                        <td>
                                            {item.slotDurationMinutes} min
                                        </td>
                                        <td>
                                            <button
                                                type="button"
                                                className="availability-delete-button"
                                                onClick={() =>
                                                    handleDelete(item.id)
                                                }
                                                disabled={deletingId === item.id}
                                                title="Delete availability"
                                            >
                                                <Trash2 size={17} />
                                                {deletingId === item.id
                                                    ? 'Deleting...'
                                                    : 'Delete'}
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </div>
    );
}

export default ManageAvailability;
