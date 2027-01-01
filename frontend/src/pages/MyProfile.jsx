
import { useEffect, useState } from 'react';
import {
    UserRound,
    Mail,
    Phone,
    Save,
    Edit3,
    X,
    ShieldCheck,
} from 'lucide-react';

import api from '../api/axiosConfig';
import './MyProfile.css';

function MyProfile() {
    const [profile, setProfile] = useState(null);

    const [formData, setFormData] = useState({
        fullName: '',
        phoneNumber: '',
    });

    const [editing, setEditing] = useState(false);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');

    useEffect(() => {
        let ignore = false;

        const loadProfile = async () => {
            try {
                const token = localStorage.getItem('token');

                const response = await api.get('/patients/profile', {
                    headers: {
                        Authorization: `Bearer ${token}`,
                    },
                });

                if (!ignore) {
                    setProfile(response.data);
                    setFormData({
                        fullName: response.data.fullName || '',
                        phoneNumber: response.data.phoneNumber || '',
                    });
                }
            } catch (err) {
                if (!ignore) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load your profile.'
                    );
                }
            } finally {
                if (!ignore) {
                    setLoading(false);
                }
            }
        };

        loadProfile();

        return () => {
            ignore = true;
        };
    }, []);

    const handleChange = (event) => {
        const { name, value } = event.target;

        setFormData(previous => ({
            ...previous,
            [name]: name === 'phoneNumber'
                ? value.replace(/\D/g, '').slice(0, 10)
                : value,
        }));
    };

    const startEditing = () => {
        setEditing(true);
        setError('');
        setMessage('');
    };

    const handleSave = async (event) => {
        event.preventDefault();

        if (!formData.fullName.trim()) {
            setError('Full name is required.');
            return;
        }

        if (!/^[0-9]{10}$/.test(formData.phoneNumber)) {
            setError('Phone number must contain exactly 10 digits.');
            return;
        }

        try {
            setSaving(true);
            setError('');
            setMessage('');

            const token = localStorage.getItem('token');

            const response = await api.put(
                '/patients/profile',
                {
                    fullName: formData.fullName.trim(),
                    phoneNumber: formData.phoneNumber,
                },
                {
                    headers: {
                        Authorization: `Bearer ${token}`,
                    },
                }
            );

            setProfile(response.data);

            setFormData({
                fullName: response.data.fullName || '',
                phoneNumber: response.data.phoneNumber || '',
            });

            setEditing(false);
            setMessage('Your profile has been updated successfully.');

        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Unable to update your profile.'
            );
        } finally {
            setSaving(false);
        }
    };

    const handleCancel = () => {
        setFormData({
            fullName: profile.fullName || '',
            phoneNumber: profile.phoneNumber || '',
        });

        setEditing(false);
        setError('');
        setMessage('');
    };

    if (loading) {
        return (
            <div className="profile-loading">
                Loading your profile...
            </div>
        );
    }

    if (!profile) {
        return (
            <div className="profile-error">
                {error || 'Profile not found.'}
            </div>
        );
    }

    const initials = profile.fullName
        .split(' ')
        .filter(Boolean)
        .map(part => part[0])
        .slice(0, 2)
        .join('')
        .toUpperCase();

    return (
        <div className="my-profile">

            <div className="profile-heading">
                <div>
                    <span className="profile-eyebrow">
                        ACCOUNT SETTINGS
                    </span>
                    <h2>My Profile</h2>
                    <p>Manage your personal information and account details.</p>
                </div>

                {!editing && (
                    <button
                        type="button"
                        className="edit-profile-button"
                        onClick={startEditing}
                    >
                        <Edit3 size={18} />
                        <span>Edit Profile</span>
                    </button>
                )}
            </div>

            {message && (
                <div className="profile-success">
                    <ShieldCheck size={19} />
                    {message}
                </div>
            )}

            {error && (
                <div className="profile-error">
                    {error}
                </div>
            )}

            <div className="profile-layout">

                <section className="profile-card">

                    <div className="profile-cover"></div>

                    <div className="profile-main">

                        <div className="profile-avatar-wrapper">
                            <div className="profile-avatar">
                                {initials || <UserRound size={42} />}
                            </div>
                            <span className="profile-online-indicator"></span>
                        </div>

                        <div className="profile-user-heading">
                            <h3>{profile.fullName}</h3>
                            <p>Patient Account</p>
                        </div>

                        <div className="profile-divider"></div>

                        {editing ? (
                            <form onSubmit={handleSave}>

                                <div className="profile-section-heading">
                                    <h4>Personal Information</h4>
                                    <p>Update your contact details below.</p>
                                </div>

                                <div className="profile-form-grid">

                                    <div className="profile-form-group">
                                        <label htmlFor="fullName">
                                            Full Name
                                        </label>
                                        <div className="profile-input-wrapper">
                                            <UserRound size={19} />
                                            <input
                                                id="fullName"
                                                type="text"
                                                name="fullName"
                                                value={formData.fullName}
                                                onChange={handleChange}
                                                maxLength={100}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="profile-form-group">
                                        <label htmlFor="email">
                                            Email Address
                                        </label>
                                        <div className="profile-input-wrapper disabled">
                                            <Mail size={19} />
                                            <input
                                                id="email"
                                                type="email"
                                                value={profile.email}
                                                disabled
                                            />
                                        </div>
                                        <small>
                                            Email address cannot be changed here.
                                        </small>
                                    </div>

                                    <div className="profile-form-group">
                                        <label htmlFor="phoneNumber">
                                            Phone Number
                                        </label>
                                        <div className="profile-input-wrapper">
                                            <Phone size={19} />
                                            <input
                                                id="phoneNumber"
                                                type="tel"
                                                name="phoneNumber"
                                                value={formData.phoneNumber}
                                                onChange={handleChange}
                                                maxLength={10}
                                                required
                                            />
                                        </div>
                                    </div>

                                </div>

                                <div className="profile-actions">
                                    <button
                                        type="submit"
                                        className="save-profile-button"
                                        disabled={saving}
                                    >
                                        <Save size={18} />
                                        {saving ? 'Saving...' : 'Save Changes'}
                                    </button>

                                    <button
                                        type="button"
                                        className="cancel-edit-button"
                                        onClick={handleCancel}
                                        disabled={saving}
                                    >
                                        <X size={18} />
                                        Cancel
                                    </button>
                                </div>

                            </form>
                        ) : (
                            <>
                                <div className="profile-section-heading">
                                    <h4>Personal Information</h4>
                                    <p>Your registered account information.</p>
                                </div>

                                <div className="profile-information">

                                    <div className="profile-info-row">
                                        <div className="profile-info-icon">
                                            <UserRound size={20} />
                                        </div>
                                        <div>
                                            <span>Full Name</span>
                                            <strong>{profile.fullName}</strong>
                                        </div>
                                    </div>

                                    <div className="profile-info-row">
                                        <div className="profile-info-icon">
                                            <Mail size={20} />
                                        </div>
                                        <div>
                                            <span>Email Address</span>
                                            <strong>{profile.email}</strong>
                                        </div>
                                    </div>

                                    <div className="profile-info-row">
                                        <div className="profile-info-icon">
                                            <Phone size={20} />
                                        </div>
                                        <div>
                                            <span>Phone Number</span>
                                            <strong>
                                                {profile.phoneNumber || 'Not provided'}
                                            </strong>
                                        </div>
                                    </div>

                                    <div className="profile-info-row">
                                        <div className="profile-info-icon">
                                            <ShieldCheck size={20} />
                                        </div>
                                        <div>
                                            <span>Patient ID</span>
                                            <strong>#{profile.id}</strong>
                                        </div>
                                    </div>

                                </div>
                            </>
                        )}

                    </div>
                </section>

                <aside className="profile-side-card">
                    <div className="profile-side-icon">
                        <ShieldCheck size={25} />
                    </div>

                    <h4>Your Account</h4>

                    <p>
                        Your personal information is securely managed
                        through your SlotSure patient account.
                    </p>

                    <div className="profile-account-detail">
                        <span>Account Type</span>
                        <strong>Patient</strong>
                    </div>

                    <div className="profile-account-detail">
                        <span>Patient ID</span>
                        <strong>#{profile.id}</strong>
                    </div>
                </aside>

            </div>
        </div>
    );
}

export default MyProfile;
