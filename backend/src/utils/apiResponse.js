export function ok(res, data, status = 200) {
  return res.status(status).json({
    success: true,
    data,
    error: null,
    timestamp: new Date().toISOString()
  });
}

export function fail(res, status, code, message) {
  return res.status(status).json({
    success: false,
    data: null,
    error: {
      code,
      message
    },
    timestamp: new Date().toISOString()
  });
}
