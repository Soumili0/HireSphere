import axios from 'axios';

/**
 * Axios instance for all HireSphere API calls.
 *
 * The Vite dev server proxies /api to the Spring Boot backend (vite.config.js),
 * so no base URL is needed in development.
 *
 * A request interceptor attaches the JWT from localStorage to every request
 * (FR-AUTH-07). A response interceptor clears the token on 401 so the user
 * is redirected to login.
 */
const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('hiresphere_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Clear token on 401 and redirect to login
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('hiresphere_token');
      localStorage.removeItem('hiresphere_user');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  },
);

export default api;
