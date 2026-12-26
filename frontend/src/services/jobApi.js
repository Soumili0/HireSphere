import api from './api';

export const jobApi = {
  browseJobs: (params) =>
    api.get('/jobs', { params }).then((r) => r.data.data),

  getJob: (id) =>
    api.get(`/jobs/${id}`).then((r) => r.data.data),

  createJob: (data) =>
    api.post('/jobs', data).then((r) => r.data.data),

  updateJob: (id, data) =>
    api.put(`/jobs/${id}`, data).then((r) => r.data.data),

  closeJob: (id) =>
    api.post(`/jobs/${id}/close`).then((r) => r.data.data),

  getMyJobs: () =>
    api.get('/jobs/my').then((r) => r.data.data),

  reportJob: (id, data) =>
    api.post(`/jobs/${id}/report`, data).then((r) => r.data.data),

  // Admin
  getPendingJobs: () =>
    api.get('/jobs/admin/pending').then((r) => r.data.data),
  approveJob: (id) =>
    api.post(`/jobs/admin/${id}/approve`).then((r) => r.data.data),
  removeJob: (id) =>
    api.post(`/jobs/admin/${id}/remove`).then((r) => r.data.data),
};

export const applicationApi = {
  apply: (jobId) =>
    api.post(`/applications/jobs/${jobId}`).then((r) => r.data.data),

  withdraw: (id) =>
    api.post(`/applications/${id}/withdraw`).then((r) => r.data.data),

  getMyApplications: () =>
    api.get('/applications/my').then((r) => r.data.data),

  getApplicants: (jobId) =>
    api.get(`/applications/jobs/${jobId}`).then((r) => r.data.data),

  updateStatus: (id, data) =>
    api.patch(`/applications/${id}/status`, data).then((r) => r.data.data),
};

export const notificationApi = {
  getAll: () =>
    api.get('/notifications').then((r) => r.data.data),

  getUnreadCount: () =>
    api.get('/notifications/unread').then((r) => r.data.data),

  markRead: (id) =>
    api.patch(`/notifications/${id}/read`).then((r) => r.data),

  markAllRead: () =>
    api.patch('/notifications/read-all').then((r) => r.data),
};

export const adminApi = {
  getPendingCompanies: () =>
    api.get('/admin/companies/pending').then((r) => r.data.data),

  getAllCompanies: () =>
    api.get('/admin/companies').then((r) => r.data.data),

  approveCompany: (id, reason) =>
    api.post(`/admin/companies/${id}/approve`, { reason }).then((r) => r.data.data),

  rejectCompany: (id, reason) =>
    api.post(`/admin/companies/${id}/reject`, { reason }).then((r) => r.data.data),

  suspendCompany: (id, reason) =>
    api.post(`/admin/companies/${id}/suspend`, { reason }).then((r) => r.data.data),

  activateUser: (id) =>
    api.post(`/admin/users/${id}/activate`).then((r) => r.data),

  deactivateUser: (id) =>
    api.post(`/admin/users/${id}/deactivate`).then((r) => r.data),

  getAuditLog: () =>
    api.get('/admin/audit-log').then((r) => r.data.data),

  getOpenReports: () =>
    api.get('/admin/reports').then((r) => r.data.data),

  upholdReport: (id) =>
    api.post(`/admin/reports/${id}/uphold`).then((r) => r.data.data),

  dismissReport: (id) =>
    api.post(`/admin/reports/${id}/dismiss`).then((r) => r.data.data),
};
