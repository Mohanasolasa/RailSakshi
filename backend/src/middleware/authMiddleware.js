import { env } from '../config/env.js';
import { getSupabaseAdmin } from '../config/supabase.js';
import { fail } from '../utils/apiResponse.js';

/**
 * Verifies either a Supabase Bearer JWT or configured API client key when REQUIRE_AUTH=true.
 * In local development (REQUIRE_AUTH=false), allows unauthenticated local testing while
 * still validating Bearer tokens if provided.
 */
export async function authenticateRequest(req, res, next) {
  const authHeader = req.headers.authorization || '';
  const apiKeyHeader = req.headers['x-api-key'] || '';

  if (authHeader.startsWith('Bearer ')) {
    const token = authHeader.slice(7).trim();
    const supabase = getSupabaseAdmin();
    if (supabase) {
      const { data, error } = await supabase.auth.getUser(token);
      if (!error && data?.user) {
        req.user = data.user;
        return next();
      }
      return fail(res, 401, 'INVALID_TOKEN', 'Authentication token is invalid or expired.');
    }
  }

  if (env.apiClientKey && apiKeyHeader === env.apiClientKey) {
    req.user = { id: null, clientAuthenticated: true };
    return next();
  }

  if (env.requireAuth) {
    return fail(res, 401, 'UNAUTHORIZED', 'Authentication credentials are required.');
  }

  req.user = null;
  return next();
}
