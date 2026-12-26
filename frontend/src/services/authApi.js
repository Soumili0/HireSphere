import api from './api';

/**
 * Authentication API calls (Phase 1).
 *
 * All endpoints map to the Spring Boot AuthController.
 */
export const authApi = {
  /** Register a new student (FR-AUTH-01). */
  registerStudent: (data) =>
    api.post('/auth/register/student', data).then((r) => r.data.data),

  /** Register a new company (FR-AUTH-02). */
  registerCompany: (data) =>
    api.post('/auth/register/company', data).then((r) => r.data.data),

  /** Login with email and password (FR-AUTH-03). */
  login: (data) =>
    api.post('/auth/login', data).then((r) => r.data.data),

  /** Get the current authenticated user's profile. */
  getMe: () =>
    api.get('/auth/me').then((r) => r.data.data),
};
