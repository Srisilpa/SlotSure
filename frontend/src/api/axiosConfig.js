import axios from 'axios';

const api = axios.create({
    baseURL: '/api',
    headers: {
        'Content-Type': 'application/json',
    },
});

const publicAuthEndpoints = [
    '/auth/register',
    '/auth/login',
    '/auth/verify-email',
    '/auth/resend-email-otp',
    '/auth/forgot-password',
    '/auth/reset-password',
];

api.interceptors.request.use(
    (config) => {
        const requestUrl = config.url || '';

        const isPublicAuthRequest = publicAuthEndpoints.some(
            (endpoint) => requestUrl.includes(endpoint)
        );

        if (isPublicAuthRequest) {
            config.headers.delete('Authorization');
            return config;
        }

        const token = localStorage.getItem('token');

        if (token) {
            config.headers.set('Authorization', `Bearer ${token}`);
        }

        return config;
    },
    (error) => Promise.reject(error)
);

export default api;
