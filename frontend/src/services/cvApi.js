import api from './api';

export const cvApi = {
  upload: (file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post('/cv/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then((r) => r.data.data);
  },

  getResumes: () =>
    api.get('/cv/resumes').then((r) => r.data.data),

  analyzeVsJob: ({ resumeId, jobId, pastedJd }) => {
    const params = { resumeId };
    if (jobId) params.jobId = jobId;
    if (pastedJd) params.pastedJd = pastedJd;
    return api.post('/cv/analyze/job', null, { params }).then((r) => r.data.data);
  },

  analyzeVsAllJobs: (resumeId) =>
    api.post('/cv/analyze/all-jobs', null, { params: { resumeId } }).then((r) => r.data.data),

  getHistory: () =>
    api.get('/cv/history').then((r) => r.data.data),

  // AI
  checkConsent: () =>
    api.get('/ai/consent').then((r) => r.data.data),

  grantConsent: () =>
    api.post('/ai/consent').then((r) => r.data),

  startCvSuggestions: (matchResultId) =>
    api.post('/ai/cv-suggestions', null, { params: { matchResultId } }).then((r) => r.data.data),

  pollTask: (taskId) =>
    api.get(`/tasks/${taskId}`).then((r) => r.data.data),
};
