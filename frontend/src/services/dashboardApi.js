import api from './api';

export const dashboardApi = {
  getStudentDashboard: () =>
    api.get('/dashboard/student').then((r) => r.data.data),

  getCompanyDashboard: () =>
    api.get('/dashboard/company').then((r) => r.data.data),

  getAdminDashboard: () =>
    api.get('/dashboard/admin').then((r) => r.data.data),
};
